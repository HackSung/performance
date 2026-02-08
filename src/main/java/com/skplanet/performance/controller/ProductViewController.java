package com.skplanet.performance.controller;

import com.skplanet.performance.cache.scheduler.ViewCountSyncScheduler;
import com.skplanet.performance.cache.service.ProductViewCacheService;
import com.skplanet.performance.cache.service.ProductViewService;
import com.skplanet.performance.entity.Product;
import com.skplanet.performance.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 상품 조회수 성능 비교 API
 *
 * - /api/product/view/db/{id} : DB 직접 방식 (Before) - Row Lock 발생
 * - /api/product/view/redis/{id} : Redis Write-Back 방식 (After) - Lock 없음
 */
@RestController
@RequestMapping("/api/product")
@RequiredArgsConstructor
@Slf4j
public class ProductViewController {

    private final ProductViewService dbService;
    private final ProductViewCacheService redisService;
    private final ViewCountSyncScheduler syncScheduler;
    private final ProductRepository productRepository;
    private final JdbcTemplate jdbcTemplate;

    // ==================== DB 직접 방식 (Before) ====================

    /**
     * DB 직접 방식으로 상품 조회 + 조회수 증가
     * 매 요청마다 UPDATE 쿼리 실행 → Row Lock 발생
     */
    @GetMapping("/view/db/{productId}")
    public ResponseEntity<ProductViewResponse> viewProductDb(@PathVariable Long productId) {
        var result = dbService.viewProduct(productId);

        return ResponseEntity.ok(new ProductViewResponse(
                result.product().getId(),
                result.product().getName(),
                result.product().getViewCount() != null ? result.product().getViewCount() : 0L,
                "DB_DIRECT",
                result.responseTimeMs()
        ));
    }

    // ==================== Redis Write-Back 방식 (After) ====================

    /**
     * Redis Write-Back 방식으로 상품 조회 + 조회수 증가
     * Redis INCR로 즉시 응답, 스케줄러가 배치로 DB 반영
     */
    @GetMapping("/view/redis/{productId}")
    public ResponseEntity<ProductViewResponse> viewProductRedis(@PathVariable Long productId) {
        var result = redisService.viewProduct(productId);

        return ResponseEntity.ok(new ProductViewResponse(
                result.product().getId(),
                result.product().getName(),
                result.product().getViewCount() != null ? result.product().getViewCount() : 0L,
                "REDIS_WRITE_BACK",
                result.responseTimeMs()
        ));
    }

    // ==================== 통계 및 관리 ====================

    /**
     * 양쪽 방식의 통계 조회
     */
    @GetMapping("/view/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("dbDirect", dbService.getStats());
        stats.put("redisWriteBack", redisService.getStats());
        stats.put("syncScheduler", syncScheduler.getStats());
        return ResponseEntity.ok(stats);
    }

    /**
     * 통계 초기화
     */
    @DeleteMapping("/view/stats")
    public ResponseEntity<Map<String, String>> resetStats() {
        dbService.resetStats();
        redisService.resetStats();
        syncScheduler.resetStats();
        return ResponseEntity.ok(Map.of(
                "status", "SUCCESS",
                "message", "모든 통계가 초기화되었습니다."
        ));
    }

    /**
     * Redis → DB 강제 동기화
     */
    @PostMapping("/view/sync")
    public ResponseEntity<Map<String, String>> forceSync() {
        syncScheduler.forceSync();
        return ResponseEntity.ok(Map.of(
                "status", "SUCCESS",
                "message", "Redis 조회수가 DB에 동기화되었습니다."
        ));
    }

    /**
     * 특정 상품의 Redis 누적 조회수 확인
     */
    @GetMapping("/view/pending/{productId}")
    public ResponseEntity<Map<String, Object>> getPendingViewCount(@PathVariable Long productId) {
        Long pending = redisService.getPendingViewCount(productId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("productId", productId);
        result.put("pendingViewCount", pending);
        result.put("message", "이 조회수는 다음 동기화 주기(1분)에 DB에 반영됩니다.");
        return ResponseEntity.ok(result);
    }


    /**
     * 테스트용 샘플 상품 생성 (ID 1번)
     * 이미 존재하면 기존 상품 반환
     */
    @PostMapping("/view/create-test-product")
    public ResponseEntity<Map<String, Object>> createTestProduct() {
        // 기존 상품 확인
        var existing = productRepository.findById(1L);
        if (existing.isPresent()) {
            Product product = existing.get();
            // 조회수 초기화
            jdbcTemplate.update("UPDATE products SET view_count = 0 WHERE id = 1");
            return ResponseEntity.ok(Map.of(
                    "status", "EXISTS",
                    "productId", 1L,
                    "productName", product.getName(),
                    "message", "테스트 상품이 이미 존재합니다. (조회수 초기화됨)"
            ));
        }

        // ID 1번으로 직접 INSERT (JDBC 사용)
        jdbcTemplate.update(
            "INSERT INTO products (id, name, description, price, stock, category, view_count, created_at, updated_at) " +
            "VALUES (1, ?, ?, ?, ?, ?, 0, NOW(), NOW())",
            "성능 테스트 상품",
            "Redis 캐시 성능 비교를 위한 테스트 상품입니다.",
            10000,
            999,
            "테스트"
        );

        return ResponseEntity.ok(Map.of(
                "status", "CREATED",
                "productId", 1L,
                "productName", "성능 테스트 상품",
                "message", "테스트 상품이 생성되었습니다."
        ));
    }

    // ==================== DTO ====================

    public record ProductViewResponse(
            Long productId,
            String productName,
            Long viewCount,
            String method,
            long responseTimeMs
    ) {}
}

