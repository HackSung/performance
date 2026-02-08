package com.skplanet.performance.batch.service;

import com.skplanet.performance.batch.dto.BatchResultDto;
import com.skplanet.performance.batch.util.MemoryMonitor;
import com.skplanet.performance.entity.Product;
import com.skplanet.performance.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * 성능 개선 전 배치 V3: JPA saveAll() 사용하지만 IDENTITY 전략으로 인해 Batch INSERT 불가
 *
 * 문제점:
 * 1. JPA saveAll()을 사용해도 @GeneratedValue(strategy = IDENTITY) 사용 시 Batch INSERT 불가
 * 2. IDENTITY 전략은 INSERT 후 생성된 ID를 반환받아야 하므로 개별 INSERT 강제
 * 3. 많은 개발자들이 saveAll()을 쓰면 자동으로 Batch 처리된다고 오해함
 *
 * 해결책:
 * - SEQUENCE 또는 TABLE 전략 사용
 * - 또는 JDBC Batch INSERT 직접 사용 (ID 자동 생성 포기)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SlowBatchV3Service {

    private static final String BATCH_NAME = "Slow V3";
    private static final String DESCRIPTION = "JPA saveAll() + IDENTITY 전략 (Batch 불가)";
    private static final int CHUNK_SIZE = 1000;

    private final ProductRepository productRepository;

    @Transactional
    public BatchResultDto execute(String filePath) {
        log.info("=== {} 배치 시작 ===", BATCH_NAME);
        log.info("문제점: saveAll() 사용해도 IDENTITY 전략으로 인해 실제 Batch INSERT 안됨!");
        log.info("※ Hibernate 로그를 보면 INSERT가 개별로 실행되는 것을 확인할 수 있음");

        MemoryMonitor memoryMonitor = new MemoryMonitor();
        memoryMonitor.startMonitoring();

        long startTime = System.currentTimeMillis();
        int processedCount = 0;
        int totalLines;

        try (BufferedReader reader = Files.newBufferedReader(Paths.get(filePath))) {
            // 헤더 스킵
            String header = reader.readLine();
            log.info("CSV 헤더: {}", header);

            // 전체 라인 수 확인
            try (var lines = Files.lines(Paths.get(filePath))) {
                totalLines = (int) lines.count() - 1;
            }
            log.info("총 처리 대상: {} 건", totalLines);

            List<Product> chunk = new ArrayList<>(CHUNK_SIZE);
            String line;

            log.warn("⚠️ saveAll()로 {} 건씩 처리 시도... (하지만 IDENTITY로 인해 개별 INSERT됨)", CHUNK_SIZE);

            while ((line = reader.readLine()) != null) {
                Product product = parseProduct(line);
                if (product != null) {
                    chunk.add(product);
                }

                // 청크 단위로 saveAll 호출
                if (chunk.size() >= CHUNK_SIZE) {
                    // saveAll()을 호출하지만 IDENTITY 전략으로 인해 실제로는 개별 INSERT
                    productRepository.saveAll(chunk);
                    processedCount += chunk.size();
                    chunk.clear();

                    memoryMonitor.updatePeakMemory();
                    log.info("진행: {} / {} ({}%)", processedCount, totalLines,
                            (processedCount * 100 / totalLines));
                }
            }

            // 남은 데이터 처리
            if (!chunk.isEmpty()) {
                productRepository.saveAll(chunk);
                processedCount += chunk.size();
            }

            long endTime = System.currentTimeMillis();
            memoryMonitor.stopMonitoring();

            long executionTime = endTime - startTime;
            log.info("=== {} 배치 완료 ===", BATCH_NAME);
            log.info("처리 건수: {}, 실행 시간: {} ms, TPS: {}",
                    processedCount, executionTime,
                    String.format("%.2f", processedCount * 1000.0 / executionTime));
            log.info(memoryMonitor.getSummary());
            log.warn("💡 힌트: hibernate.show_sql=true로 확인하면 INSERT가 개별 실행됨을 볼 수 있음");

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


