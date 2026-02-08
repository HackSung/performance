package com.skplanet.performance.controller;

import com.skplanet.performance.batch.dto.BatchResultDto;
import com.skplanet.performance.batch.service.FastBatchService;
import com.skplanet.performance.batch.service.SlowBatchV1Service;
import com.skplanet.performance.batch.service.SlowBatchV2Service;
import com.skplanet.performance.batch.service.SlowBatchV3Service;
import com.skplanet.performance.batch.util.ProductDataGenerator;
import com.skplanet.performance.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 배치 성능 비교 테스트 REST API Controller
 */
@RestController
@RequestMapping("/api/batch")
@RequiredArgsConstructor
@Slf4j
public class BatchController {

    private final ProductDataGenerator productDataGenerator;
    private final ProductRepository productRepository;
    private final SlowBatchV1Service slowBatchV1Service;
    private final SlowBatchV2Service slowBatchV2Service;
    private final SlowBatchV3Service slowBatchV3Service;
    private final FastBatchService fastBatchService;

    // 실행 결과 저장 (메모리 저장, 간단한 데모용)
    private final List<BatchResultDto> batchResults = new ArrayList<>();

    /**
     * 샘플 데이터 생성 (기본 1만건)
     */
    @PostMapping("/generate-data")
    public ResponseEntity<Map<String, Object>> generateData(
            @RequestParam(defaultValue = "10000") int count) {
        try {
            log.info("샘플 데이터 생성 요청: {} 건", count);
            Path path = productDataGenerator.generateFile(count);

            return ResponseEntity.ok(Map.of(
                    "status", "SUCCESS",
                    "message", String.format("%d 건의 샘플 데이터가 생성되었습니다.", count),
                    "filePath", path.toString(),
                    "fileExists", true
            ));
        } catch (Exception e) {
            log.error("샘플 데이터 생성 실패", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "status", "FAILED",
                    "message", "샘플 데이터 생성 실패: " + e.getMessage()
            ));
        }
    }

    /**
     * 데이터 파일 존재 여부 확인
     */
    @GetMapping("/data-status")
    public ResponseEntity<Map<String, Object>> getDataStatus() {
        boolean exists = productDataGenerator.isDataFileExists();
        long productCount = productRepository.count();

        return ResponseEntity.ok(Map.of(
                "fileExists", exists,
                "filePath", productDataGenerator.getDefaultFilePath(),
                "productTableCount", productCount
        ));
    }

    /**
     * Products 테이블 데이터 초기화 (Truncate)
     */
    @DeleteMapping("/clear-data")
    public ResponseEntity<Map<String, Object>> clearData() {
        try {
            long beforeCount = productRepository.count();
            productRepository.deleteAllInBatch();

            log.info("Products 테이블 초기화 완료: {} 건 삭제", beforeCount);

            return ResponseEntity.ok(Map.of(
                    "status", "SUCCESS",
                    "message", String.format("Products 테이블 초기화 완료 (%d 건 삭제)", beforeCount),
                    "deletedCount", beforeCount
            ));
        } catch (Exception e) {
            log.error("테이블 초기화 실패", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "status", "FAILED",
                    "message", "테이블 초기화 실패: " + e.getMessage()
            ));
        }
    }

    /**
     * Slow V1 배치 실행: 파일 전체 메모리 로드 + 단일 INSERT
     */
    @PostMapping("/slow-v1")
    public ResponseEntity<BatchResultDto> runSlowV1() {
        if (!productDataGenerator.isDataFileExists()) {
            return ResponseEntity.badRequest().body(
                    BatchResultDto.failed("Slow V1", "파일 전체 메모리 로드 + 단일 INSERT",
                            "데이터 파일이 없습니다. 먼저 /api/batch/generate-data를 호출하세요."));
        }

        // 실행 전 테이블 초기화
        productRepository.deleteAllInBatch();

        BatchResultDto result = slowBatchV1Service.execute(productDataGenerator.getDefaultFilePath());
        batchResults.add(result);

        return ResponseEntity.ok(result);
    }

    /**
     * Slow V2 배치 실행: 건별 트랜잭션
     */
    @PostMapping("/slow-v2")
    public ResponseEntity<BatchResultDto> runSlowV2() {
        if (!productDataGenerator.isDataFileExists()) {
            return ResponseEntity.badRequest().body(
                    BatchResultDto.failed("Slow V2", "건별 트랜잭션",
                            "데이터 파일이 없습니다. 먼저 /api/batch/generate-data를 호출하세요."));
        }

        // 실행 전 테이블 초기화
        productRepository.deleteAllInBatch();

        BatchResultDto result = slowBatchV2Service.execute(productDataGenerator.getDefaultFilePath());
        batchResults.add(result);

        return ResponseEntity.ok(result);
    }

    /**
     * Slow V3 배치 실행: JPA saveAll() + IDENTITY
     */
    @PostMapping("/slow-v3")
    public ResponseEntity<BatchResultDto> runSlowV3() {
        if (!productDataGenerator.isDataFileExists()) {
            return ResponseEntity.badRequest().body(
                    BatchResultDto.failed("Slow V3", "JPA saveAll() + IDENTITY",
                            "데이터 파일이 없습니다. 먼저 /api/batch/generate-data를 호출하세요."));
        }

        // 실행 전 테이블 초기화
        productRepository.deleteAllInBatch();

        BatchResultDto result = slowBatchV3Service.execute(productDataGenerator.getDefaultFilePath());
        batchResults.add(result);

        return ResponseEntity.ok(result);
    }

    /**
     * Fast 배치 실행: 스트리밍 + JDBC Batch INSERT
     */
    @PostMapping("/fast")
    public ResponseEntity<BatchResultDto> runFast() {
        if (!productDataGenerator.isDataFileExists()) {
            return ResponseEntity.badRequest().body(
                    BatchResultDto.failed("Fast", "스트리밍 + JDBC Batch INSERT",
                            "데이터 파일이 없습니다. 먼저 /api/batch/generate-data를 호출하세요."));
        }

        // 실행 전 테이블 초기화
        productRepository.deleteAllInBatch();

        BatchResultDto result = fastBatchService.execute(productDataGenerator.getDefaultFilePath());
        batchResults.add(result);

        return ResponseEntity.ok(result);
    }

    /**
     * 4가지 배치 순차 실행 (성능 비교용)
     */
    @PostMapping("/run-all")
    public ResponseEntity<Map<String, Object>> runAllBatches() {
        if (!productDataGenerator.isDataFileExists()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "status", "FAILED",
                    "message", "데이터 파일이 없습니다. 먼저 /api/batch/generate-data를 호출하세요."
            ));
        }

        log.info("=== 전체 배치 비교 실행 시작 ===");
        List<BatchResultDto> results = new ArrayList<>();
        String filePath = productDataGenerator.getDefaultFilePath();

        // 1. Fast 배치 (가장 빠른 것 먼저)
        productRepository.deleteAllInBatch();
        results.add(fastBatchService.execute(filePath));

        // 2. Slow V3 (JPA saveAll)
        productRepository.deleteAllInBatch();
        results.add(slowBatchV3Service.execute(filePath));

        // 3. Slow V1 (단일 INSERT)
        productRepository.deleteAllInBatch();
        results.add(slowBatchV1Service.execute(filePath));

        // 4. Slow V2 (건별 트랜잭션) - 가장 느림
        productRepository.deleteAllInBatch();
        results.add(slowBatchV2Service.execute(filePath));

        batchResults.addAll(results);

        log.info("=== 전체 배치 비교 실행 완료 ===");

        // 결과 비교 요약
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("status", "SUCCESS");
        summary.put("results", results);

        // 성능 비교 계산
        BatchResultDto fastResult = results.stream()
                .filter(r -> "Fast".equals(r.getBatchName()))
                .findFirst().orElse(null);

        if (fastResult != null && fastResult.getExecutionTimeMs() > 0) {
            Map<String, String> comparison = new LinkedHashMap<>();
            for (BatchResultDto result : results) {
                if (result.getExecutionTimeMs() > 0) {
                    double ratio = (double) result.getExecutionTimeMs() / fastResult.getExecutionTimeMs();
                    comparison.put(result.getBatchName(),
                            String.format("%.1fx (Fast 대비)", ratio));
                }
            }
            summary.put("comparison", comparison);
        }

        return ResponseEntity.ok(summary);
    }

    /**
     * 저장된 배치 실행 결과 조회
     */
    @GetMapping("/results")
    public ResponseEntity<List<BatchResultDto>> getResults() {
        return ResponseEntity.ok(new ArrayList<>(batchResults));
    }

    /**
     * 배치 실행 결과 초기화
     */
    @DeleteMapping("/results")
    public ResponseEntity<Map<String, String>> clearResults() {
        batchResults.clear();
        return ResponseEntity.ok(Map.of("message", "배치 결과가 초기화되었습니다."));
    }
}

