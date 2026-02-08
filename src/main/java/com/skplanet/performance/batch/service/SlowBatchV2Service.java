package com.skplanet.performance.batch.service;

import com.skplanet.performance.batch.dto.BatchResultDto;
import com.skplanet.performance.batch.util.MemoryMonitor;
import com.skplanet.performance.entity.Product;
import com.skplanet.performance.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.BufferedReader;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * 성능 개선 전 배치 V2: 건별 트랜잭션 (Auto-commit 시뮬레이션)
 *
 * 문제점:
 * 1. 매 INSERT마다 새로운 트랜잭션 시작/커밋 → 엄청난 트랜잭션 오버헤드
 * 2. 트랜잭션 시작/종료 비용이 INSERT 비용보다 큼
 * 3. 실무에서 @Transactional(propagation = REQUIRES_NEW)를 잘못 사용하는 경우와 유사
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SlowBatchV2Service {

    private static final String BATCH_NAME = "Slow V2";
    private static final String DESCRIPTION = "건별 트랜잭션 (Auto-commit)";

    private final ProductRepository productRepository;
    private final PlatformTransactionManager transactionManager;

    public BatchResultDto execute(String filePath) {
        log.info("=== {} 배치 시작 ===", BATCH_NAME);
        log.info("문제점: 매 INSERT마다 새로운 트랜잭션 시작/커밋 (트랜잭션 오버헤드)");

        MemoryMonitor memoryMonitor = new MemoryMonitor();
        memoryMonitor.startMonitoring();

        TransactionTemplate transactionTemplate = new TransactionTemplate(transactionManager);

        long startTime = System.currentTimeMillis();
        int processedCount = 0;
        int totalLines;

        try (BufferedReader reader = Files.newBufferedReader(Paths.get(filePath))) {
            // 헤더 스킵
            String header = reader.readLine();
            log.info("CSV 헤더: {}", header);

            // 전체 라인 수 확인 (진행률 표시용)
            try (var lines = Files.lines(Paths.get(filePath))) {
                totalLines = (int) lines.count() - 1;
            }
            log.info("총 처리 대상: {} 건", totalLines);

            String line;
            log.warn("⚠️ 건별 트랜잭션으로 INSERT 시작... (매우 느림 예상)");

            while ((line = reader.readLine()) != null) {
                final String currentLine = line;

                // 문제점: 매 건마다 새로운 트랜잭션!
                transactionTemplate.execute(status -> {
                    Product product = parseProduct(currentLine);
                    if (product != null) {
                        productRepository.save(product);
                    }
                    return null;
                });

                processedCount++;

                // 진행 로그 (10% 단위)
                if (totalLines > 0 && processedCount % (totalLines / 10) == 0) {
                    memoryMonitor.updatePeakMemory();
                    log.info("진행: {} / {} ({}%)", processedCount, totalLines,
                            (processedCount * 100 / totalLines));
                }
            }

            long endTime = System.currentTimeMillis();
            memoryMonitor.stopMonitoring();

            long executionTime = endTime - startTime;
            log.info("=== {} 배치 완료 ===", BATCH_NAME);
            log.info("처리 건수: {}, 실행 시간: {} ms, TPS: {}",
                    processedCount, executionTime,
                    String.format("%.2f", processedCount * 1000.0 / executionTime));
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

