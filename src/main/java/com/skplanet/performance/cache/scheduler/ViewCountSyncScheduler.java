package com.skplanet.performance.cache.scheduler;

import com.skplanet.performance.repository.ProductRepository;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Redis → DB 조회수 동기화 스케줄러
 *
 * - 1분마다 Redis에 누적된 조회수를 DB에 배치 반영
 * - GETSET 원자적 연산으로 누적값 초기화
 * - 실패 시 Redis에 다시 추가하여 다음 주기에 재시도
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ViewCountSyncScheduler {

    private static final String VIEW_COUNT_KEY_PREFIX = "product:view:";
    private static final String VIEW_COUNT_PATTERN = "product:view:*";

    private final StringRedisTemplate stringRedisTemplate;
    private final ProductRepository productRepository;

    // 동기화 통계
    private final AtomicLong totalSyncCount = new AtomicLong(0);
    private final AtomicLong totalSyncedViews = new AtomicLong(0);
    private final AtomicLong lastSyncTimeMs = new AtomicLong(0);

    /**
     * 1분마다 Redis → DB 동기화
     */
    @Scheduled(fixedRate = 60000) // 60초
    @Transactional
    public void syncViewCountsToDatabase() {
        log.info("[ViewCountSync] Starting synchronization...");
        long startTime = System.currentTimeMillis();

        try {
            // 1. 모든 조회수 키 조회
            Set<String> keys = stringRedisTemplate.keys(VIEW_COUNT_PATTERN);
            if (keys == null || keys.isEmpty()) {
                log.info("[ViewCountSync] No pending view counts to sync");
                return;
            }

            // 2. 각 키에서 값 가져오고 0으로 초기화 (GETSET)
            Map<Long, Long> viewCounts = new HashMap<>();
            for (String key : keys) {
                try {
                    String value = stringRedisTemplate.opsForValue().getAndSet(key, "0");
                    if (value != null) {
                        long count = Long.parseLong(value);
                        if (count > 0) {
                            Long productId = extractProductId(key);
                            viewCounts.put(productId, count);
                        }
                    }
                } catch (Exception e) {
                    log.error("[ViewCountSync] Error processing key: {}", key, e);
                }
            }

            if (viewCounts.isEmpty()) {
                log.info("[ViewCountSync] No view counts to update");
                return;
            }

            // 3. DB Batch UPDATE
            int updatedCount = 0;
            long totalViews = 0;
            for (Map.Entry<Long, Long> entry : viewCounts.entrySet()) {
                try {
                    productRepository.incrementViewCountByAmount(entry.getKey(), entry.getValue());
                    updatedCount++;
                    totalViews += entry.getValue();
                    log.debug("[ViewCountSync] Product {} += {} views", entry.getKey(), entry.getValue());
                } catch (Exception e) {
                    log.error("[ViewCountSync] Failed to update product {}: {}", entry.getKey(), e.getMessage());
                    // 실패한 경우 Redis에 다시 추가 (다음 주기에 재시도)
                    String key = VIEW_COUNT_KEY_PREFIX + entry.getKey();
                    stringRedisTemplate.opsForValue().increment(key, entry.getValue());
                }
            }

            long elapsed = System.currentTimeMillis() - startTime;

            // 통계 업데이트
            totalSyncCount.incrementAndGet();
            totalSyncedViews.addAndGet(totalViews);
            lastSyncTimeMs.set(elapsed);

            log.info("[ViewCountSync] Completed: {} products updated, {} total views, {}ms elapsed",
                    updatedCount, totalViews, elapsed);

        } catch (Exception e) {
            log.error("[ViewCountSync] Synchronization failed", e);
        }
    }

    /**
     * 키에서 productId 추출
     * "product:view:123" → 123
     */
    private Long extractProductId(String key) {
        String[] parts = key.split(":");
        return Long.parseLong(parts[parts.length - 1]);
    }

    /**
     * 애플리케이션 종료 시 강제 동기화
     */
    @PreDestroy
    public void onShutdown() {
        log.info("[ViewCountSync] Application shutting down, forcing sync...");
        syncViewCountsToDatabase();
    }

    /**
     * 수동 동기화 트리거 (테스트/관리용)
     */
    public void forceSync() {
        syncViewCountsToDatabase();
    }

    /**
     * 동기화 통계 조회
     */
    public SyncStats getStats() {
        return new SyncStats(
                totalSyncCount.get(),
                totalSyncedViews.get(),
                lastSyncTimeMs.get()
        );
    }

    /**
     * 통계 초기화
     */
    public void resetStats() {
        totalSyncCount.set(0);
        totalSyncedViews.set(0);
        lastSyncTimeMs.set(0);
    }

    public record SyncStats(long totalSyncCount, long totalSyncedViews, long lastSyncTimeMs) {}
}

