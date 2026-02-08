package com.skplanet.performance.async.service;

import com.skplanet.performance.async.dto.SubscriptionRequest;
import com.skplanet.performance.async.dto.SubscriptionResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicLong;

/**
 * 동기 방식 구독 처리 서비스 (성능 개선 전)
 *
 * 문제점:
 * 1. 모든 처리(DB저장, 정산, 알림)가 완료되어야 응답
 * 2. 트래픽 증가 시 응답 지연 → SLA 위반
 * 3. 하나의 처리가 느려지면 전체 응답 지연
 * 4. Thread Pool 고갈 위험
 */
@Slf4j
@Service
public class SyncSubscriptionService {

    // 처리 통계
    private final AtomicLong totalRequests = new AtomicLong(0);
    private final AtomicLong totalProcessingTime = new AtomicLong(0);

    /**
     * 동기 방식으로 구독 요청 처리
     * 모든 단계가 순차적으로 완료된 후 응답
     */
    public SubscriptionResponse processSync(SubscriptionRequest request) {
        long startTime = System.currentTimeMillis();

        log.info("[SYNC] 요청 접수: requestId={}, action={}",
                request.getRequestId(), request.getAction());

        try {
            // Step 1: 요청 검증 (10ms)
            validateRequest(request);

            // Step 2: DB 저장 (100~300ms 시뮬레이션)
            saveToDatabase(request);

            // Step 3: 포인트 정산 (200~500ms 시뮬레이션)
            processPoints(request);

            // Step 4: 알림 발송 (100~200ms 시뮬레이션)
            sendNotification(request);

            long processingTime = System.currentTimeMillis() - startTime;

            // 통계 업데이트
            totalRequests.incrementAndGet();
            totalProcessingTime.addAndGet(processingTime);

            log.info("[SYNC] 처리 완료: requestId={}, 소요시간={}ms",
                    request.getRequestId(), processingTime);

            return SubscriptionResponse.completed(request.getRequestId(), processingTime);

        } catch (Exception e) {
            long processingTime = System.currentTimeMillis() - startTime;
            log.error("[SYNC] 처리 실패: requestId={}, error={}",
                    request.getRequestId(), e.getMessage());
            return SubscriptionResponse.failed(request.getRequestId(), e.getMessage(), processingTime);
        }
    }

    /**
     * 요청 검증 (약 10ms)
     */
    private void validateRequest(SubscriptionRequest request) {
        simulateProcessing(10, 20);

        if (request.getUserId() == null || request.getUserId().isEmpty()) {
            throw new IllegalArgumentException("userId는 필수입니다.");
        }
        if (request.getServiceId() == null || request.getServiceId().isEmpty()) {
            throw new IllegalArgumentException("serviceId는 필수입니다.");
        }
        log.debug("[SYNC] 요청 검증 완료");
    }

    /**
     * DB 저장 (100~300ms 시뮬레이션)
     */
    private void saveToDatabase(SubscriptionRequest request) {
        log.debug("[SYNC] DB 저장 시작...");
        simulateProcessing(100, 300);
        log.debug("[SYNC] DB 저장 완료");
    }

    /**
     * 포인트 정산 - 외부 API 호출 포함 (200~500ms 시뮬레이션)
     */
    private void processPoints(SubscriptionRequest request) {
        log.debug("[SYNC] 포인트 정산 시작...");
        simulateProcessing(200, 500);
        log.debug("[SYNC] 포인트 정산 완료");
    }

    /**
     * 알림 발송 - Push/SMS (100~200ms 시뮬레이션)
     */
    private void sendNotification(SubscriptionRequest request) {
        log.debug("[SYNC] 알림 발송 시작...");
        simulateProcessing(100, 200);
        log.debug("[SYNC] 알림 발송 완료");
    }

    /**
     * 처리 시간 시뮬레이션
     */
    private void simulateProcessing(int minMs, int maxMs) {
        try {
            int delay = minMs + (int) (Math.random() * (maxMs - minMs));
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 처리 통계 조회
     */
    public long getTotalRequests() {
        return totalRequests.get();
    }

    public long getAverageProcessingTime() {
        long requests = totalRequests.get();
        return requests > 0 ? totalProcessingTime.get() / requests : 0;
    }

    public void resetStats() {
        totalRequests.set(0);
        totalProcessingTime.set(0);
    }
}

