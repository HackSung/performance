package com.skplanet.performance.cache.service;

import com.skplanet.performance.entity.Product;
import com.skplanet.performance.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.concurrent.atomic.AtomicLong;

/**
 * DB 직접 UPDATE 방식 (성능 개선 전)
 *
 * 문제점:
 * 1. 조회마다 UPDATE 쿼리 실행 → Row Lock 발생
 * 2. 동일 상품에 조회 집중 시 Lock 경합
 * 3. SELECT도 Lock 대기로 느려짐
 * 4. DB Write IOPS 폭증
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductViewService {

    private final ProductRepository productRepository;

    // 통계용
    private final AtomicLong totalRequests = new AtomicLong(0);
    private final AtomicLong totalResponseTime = new AtomicLong(0);
    private volatile long lastResponseTimeMs = 0; // 마지막 응답 시간

    /**
     * 상품 조회 + 조회수 증가 (DB 직접 방식)
     * 매 요청마다 UPDATE 쿼리 실행 → Row Lock 발생
     */
    @Transactional
    public ViewResult viewProduct(Long productId) {
        long startTime = System.currentTimeMillis();

        // 1. 조회수 증가 (UPDATE - Row Lock 발생)
        // @Modifying(clearAutomatically = true, flushAutomatically = true) 설정으로
        // 자동으로 flush 및 1차 캐시 초기화됨
        int updated = productRepository.incrementViewCount(productId);

        if (updated == 0) {
            throw new RuntimeException("상품을 찾을 수 없습니다. 먼저 '테스트 상품 생성' 버튼을 클릭하세요.");
        }

        // 2. 상품 조회 (갱신된 조회수 반영)
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found: " + productId));

        long elapsed = System.currentTimeMillis() - startTime;
        totalRequests.incrementAndGet();
        totalResponseTime.addAndGet(elapsed);
        lastResponseTimeMs = elapsed; // 마지막 응답 시간 저장

        log.debug("[DB Direct] Product {} viewed, took {}ms, viewCount={}",
                productId, elapsed, product.getViewCount());

        return new ViewResult(product, elapsed);
    }


    /**
     * 상품 조회만 (조회수 증가 없음) - 기준 비교용
     */
    @Transactional(readOnly = true)
    public Product getProduct(Long productId) {
        return productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found: " + productId));
    }

    public ViewStats getStats() {
        long requests = totalRequests.get();
        long avgTime = requests > 0 ? totalResponseTime.get() / requests : 0;
        return new ViewStats("DB_DIRECT", requests, avgTime, lastResponseTimeMs);
    }

    public void resetStats() {
        totalRequests.set(0);
        totalResponseTime.set(0);
        lastResponseTimeMs = 0;
    }

    public record ViewStats(String type, long totalRequests, long avgResponseTimeMs, long lastResponseTimeMs) {}

    public record ViewResult(Product product, long responseTimeMs) {}
}

