package com.skplanet.performance.cache.service;

import com.skplanet.performance.entity.Product;
import com.skplanet.performance.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Redis Write-Back 방식 (성능 개선 후)
 *
 * 핵심 개선점:
 * 1. 조회수 UPDATE를 Redis INCR로 대체 → Row Lock 제거!
 * 2. 상품 조회 SELECT는 동일하게 DB 조회 (Lock 경합 없음)
 * 3. 스케줄러가 주기적으로 Redis → DB 배치 반영
 *
 * 성능 차이의 핵심:
 * - DB 직접: UPDATE(Lock) + SELECT(Lock 대기) → 느림
 * - Redis: INCR(Lock 없음) + SELECT(Lock 없음) → 빠름
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductViewCacheService {

    private static final String VIEW_COUNT_KEY_PREFIX = "product:view:";

    private final StringRedisTemplate stringRedisTemplate;
    private final ProductRepository productRepository;

    // 통계용
    private final AtomicLong totalRequests = new AtomicLong(0);
    private final AtomicLong totalResponseTime = new AtomicLong(0);
    private volatile long lastResponseTimeMs = 0; // 마지막 응답 시간

    /**
     * 상품 조회 + 조회수 증가 (Redis 방식)
     * - 조회수: Redis INCR (Lock 없음)
     * - 상품 조회: DB SELECT (UPDATE Lock 경합 없음!)
     */
    @Transactional(readOnly = true)
    public ViewResult viewProduct(Long productId) {
        long startTime = System.currentTimeMillis();

        // 1. 조회수 증가 (Redis INCR - 원자적, Lock 없음)
        // increment() 반환값 = 증가 후의 값
        String viewCountKey = VIEW_COUNT_KEY_PREFIX + productId;
        Long incrementedCount = stringRedisTemplate.opsForValue().increment(viewCountKey, 1);

        // 2. 상품 조회 (DB에서 직접 조회)
        // UPDATE가 Redis로 우회되었으므로 Row Lock 경합이 없음!
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("상품을 찾을 수 없습니다. 먼저 '테스트 상품 생성' 버튼을 클릭하세요."));

        // 3. 실시간 조회수 반영 (DB 값 + Redis 누적값)
        Long dbViewCount = product.getViewCount() != null ? product.getViewCount() : 0L;
        product.setViewCount(dbViewCount + (incrementedCount != null ? incrementedCount : 0L));

        long elapsed = System.currentTimeMillis() - startTime;
        totalRequests.incrementAndGet();
        totalResponseTime.addAndGet(elapsed);
        lastResponseTimeMs = elapsed;

        log.debug("[Redis Write-Back] Product {} viewed, took {}ms, viewCount={}",
                productId, elapsed, product.getViewCount());

        return new ViewResult(product, elapsed);
    }




    /**
     * 실시간 조회수 계산 (DB 값 + Redis 누적값)
     */
    private Long getRealTimeViewCount(Long productId, Long dbViewCount) {
        String viewCountKey = VIEW_COUNT_KEY_PREFIX + productId;
        String redisCount = stringRedisTemplate.opsForValue().get(viewCountKey);
        long pendingCount = 0;
        if (redisCount != null) {
            pendingCount = Long.parseLong(redisCount);
        }
        return (dbViewCount != null ? dbViewCount : 0L) + pendingCount;
    }

    /**
     * Redis에 누적된 조회수 조회 (동기화용)
     */
    public Long getPendingViewCount(Long productId) {
        String viewCountKey = VIEW_COUNT_KEY_PREFIX + productId;
        String count = stringRedisTemplate.opsForValue().get(viewCountKey);
        return count != null ? Long.parseLong(count) : 0L;
    }

    /**
     * 특정 상품의 누적 조회수를 가져오고 0으로 초기화 (원자적)
     */
    public Long getAndResetViewCount(Long productId) {
        String viewCountKey = VIEW_COUNT_KEY_PREFIX + productId;
        String count = stringRedisTemplate.opsForValue().getAndSet(viewCountKey, "0");
        return count != null ? Long.parseLong(count) : 0L;
    }

    /**
     * 상품 조회만
     */
    @Transactional(readOnly = true)
    public Product getProduct(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found: " + productId));
    }

    public ViewStats getStats() {
        long requests = totalRequests.get();
        long avgTime = requests > 0 ? totalResponseTime.get() / requests : 0;
        return new ViewStats("REDIS_WRITE_BACK", requests, avgTime, lastResponseTimeMs);
    }

    public void resetStats() {
        totalRequests.set(0);
        totalResponseTime.set(0);
        lastResponseTimeMs = 0;
    }


    public record ViewStats(String type, long totalRequests, long avgResponseTimeMs, long lastResponseTimeMs) {}

    public record ViewResult(Product product, long responseTimeMs) {}
}

