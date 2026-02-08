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

    private static final String BATCH_NAME = "Slow V1";
    private static final String DESCRIPTION = "파일 전체 메모리 로드 + 단일 INSERT";

    private final ProductRepository productRepository;

    @Transactional
    public BatchResultDto execute(String filePath) {
        log.info("=== {} 배치 시작 ===", BATCH_NAME);

        MemoryMonitor memoryMonitor = new MemoryMonitor();
        memoryMonitor.startMonitoring();

        long startTime = System.currentTimeMillis();
        int processedCount = 0;

        try {
            List<String> allLines = Files.readAllLines(Paths.get(filePath));
            log.info("로드 완료: {} 라인 (헤더 포함)", allLines.size());

            // 첫 번째 줄은 헤더이므로 스킵
            List<Product> products = new ArrayList<>();
            for (int i = 1; i < allLines.size(); i++) {
                Product product = parseProduct(allLines.get(i));
                if (product != null) {
                    products.add(product);
                }
            }
            log.info("파싱 완료: {} 건의 Product 객체 생성", products.size());

            for (Product product : products) {
                productRepository.save(product);
                processedCount++;

                // 진행 로그 (10% 단위)
                if (processedCount % (products.size() / 10) == 0) {
                    memoryMonitor.updatePeakMemory();
                    log.info("진행: {} / {} ({}%)", processedCount, products.size(),
                            (processedCount * 100 / products.size()));
                }
            }

            long endTime = System.currentTimeMillis();
            memoryMonitor.stopMonitoring();

            long executionTime = endTime - startTime;
            log.info("=== {} 배치 완료 ===", BATCH_NAME);
            log.info("처리 건수: {}, 실행 시간: {} ms, TPS: {}",
                    processedCount, executionTime,
                    processedCount * 1000.0 / executionTime);
            log.info(memoryMonitor.getSummary());

            return BatchResultDto.success(
                    BATCH_NAME,
                    DESCRIPTION,
                    processedCount,
                    executionTime,
                    memoryMonitor.getStartMemoryMb(),
                    memoryMonitor.getCurrentMemoryMb(),
                    memoryMonitor.getPeakMemoryMb()
            );

        } catch (IOException e) {
            memoryMonitor.stopMonitoring();
            log.error("파일 읽기 실패: {}", e.getMessage());
            return BatchResultDto.failed(BATCH_NAME, DESCRIPTION, "파일 읽기 실패: " + e.getMessage());
        } catch (Exception e) {
            memoryMonitor.stopMonitoring();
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

