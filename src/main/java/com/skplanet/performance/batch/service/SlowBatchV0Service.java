package com.skplanet.performance.batch.service;

import com.skplanet.performance.batch.dto.BatchResultDto;
import com.skplanet.performance.batch.util.MemoryMonitor;
import com.skplanet.performance.entity.Product;
import com.skplanet.performance.repository.ProductRepository;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class SlowBatchV0Service {

    private static final String BATCH_NAME = "";
    private static final String DESCRIPTION = "";

    private final ProductRepository productRepository;

    @Transactional
    public BatchResultDto execute(String filePath) {
        log.info("=== {} 배치 시작 ===", BATCH_NAME);

        try {
            List<String> allLines = Files.readAllLines(Paths.get(filePath));

            List<Product> products = new ArrayList<>();
            for (int i = 1; i < allLines.size(); i++) {
                Product product = parseProduct(allLines.get(i));
                if (product != null) {
                    products.add(product);
                }
            }

            for (Product product : products) {
                productRepository.save(product);
            }

            log.info("=== {} 배치 완료 ===", BATCH_NAME);

            return BatchResultDto.success(BATCH_NAME, DESCRIPTION, 0, 0, 0, 0, 0);

        } catch (IOException e) {
            log.error("파일 읽기 실패: {}", e.getMessage());
            return BatchResultDto.failed(BATCH_NAME, DESCRIPTION, "파일 읽기 실패: " + e.getMessage());
        } catch (Exception e) {
            log.error("배치 실행 실패: {}", e.getMessage(), e);
            return BatchResultDto.failed(BATCH_NAME, DESCRIPTION, "배치 실행 실패: " + e.getMessage());
        }
    }

    private Product parseProduct(String line) {
        try {
            // CSV 파싱 (description에 쉼표가 있을 수 있으므로 따옴표 처리)
            String[] parts = parseCsvLine(line);
            if (parts.length < 5) {
                return null;
            }

            return Product.builder()
                    .name(parts[0])
                    .description(parts[1])
                    .price(new BigDecimal(parts[2]))
                    .stock(Integer.parseInt(parts[3]))
                    .category(parts[4])
                    .build();
        } catch (Exception e) {
            log.warn("라인 파싱 실패: {}", line);
            return null;
        }
    }

    private String[] parseCsvLine(String line) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (char c : line.toCharArray()) {
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ',' && !inQuotes) {
                result.add(current.toString());
                current = new StringBuilder();
            } else {
                current.append(c);
            }
        }
        result.add(current.toString());

        return result.toArray(new String[0]);
    }
}

