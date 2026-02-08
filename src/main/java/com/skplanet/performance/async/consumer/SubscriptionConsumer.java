package com.skplanet.performance.async.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.skplanet.performance.async.dto.SubscriptionRequest;
import com.skplanet.performance.async.service.AsyncSubscriptionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

/**
 * 구독 요청 비동기 처리 Consumer
 *
 * RabbitMQ 큐에서 메시지를 수신하여 실제 처리 수행
 * API 응답과 분리되어 백그라운드에서 처리
 */
@Slf4j
@Component
public class SubscriptionConsumer {

    private final ObjectMapper objectMapper;

    // 처리 통계
    private final AtomicLong processedCount = new AtomicLong(0);
    private final AtomicLong totalProcessingTime = new AtomicLong(0);
    private final AtomicLong failedCount = new AtomicLong(0);

    public SubscriptionConsumer() {
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    /**
     * 구독 요청 메시지 수신 및 처리
     */
    @RabbitListener(queues = AsyncSubscriptionService.SUBSCRIPTION_QUEUE)
    public void handleSubscription(String message) {
        long startTime = System.currentTimeMillis();

        try {
            SubscriptionRequest request = objectMapper.readValue(message, SubscriptionRequest.class);

            log.info("[CONSUMER] 메시지 수신: requestId={}, action={}",
                    request.getRequestId(), request.getAction());

            // 실제 비즈니스 로직 처리 (API 응답과 무관)
            processSubscription(request);

            long processingTime = System.currentTimeMillis() - startTime;
            processedCount.incrementAndGet();
            totalProcessingTime.addAndGet(processingTime);

            log.info("[CONSUMER] 처리 완료: requestId={}, 소요시간={}ms",
                    request.getRequestId(), processingTime);

        } catch (Exception e) {
            failedCount.incrementAndGet();
            log.error("[CONSUMER] 처리 실패: message={}, error={}", message, e.getMessage(), e);
            // 실패 시 DLQ(Dead Letter Queue)로 이동하거나 재시도 로직 추가 가능
        }
    }

    /**
     * 구독 요청 처리 (DB 저장 + 정산 + 알림)
     */
    private void processSubscription(SubscriptionRequest request) {
        // Step 1: DB 저장 (100~300ms)
        saveToDatabase(request);

        // Step 2: 포인트 정산 (200~500ms)
        processPoints(request);

        // Step 3: 알림 발송 (100~200ms)
        sendNotification(request);
    }

    /**
     * DB 저장 (100~300ms 시뮬레이션)
     */
    private void saveToDatabase(SubscriptionRequest request) {
        log.debug("[CONSUMER] DB 저장 시작...");
        simulateProcessing(100, 300);
        log.debug("[CONSUMER] DB 저장 완료");
    }

    /**
     * 포인트 정산 (200~500ms 시뮬레이션)
     */
    private void processPoints(SubscriptionRequest request) {
        log.debug("[CONSUMER] 포인트 정산 시작...");
        simulateProcessing(200, 500);
        log.debug("[CONSUMER] 포인트 정산 완료");
    }

    /**
     * 알림 발송 (100~200ms 시뮬레이션)
     */
    private void sendNotification(SubscriptionRequest request) {
        log.debug("[CONSUMER] 알림 발송 시작...");
        simulateProcessing(100, 200);
        log.debug("[CONSUMER] 알림 발송 완료");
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
     * 처리 통계
     */
    public long getProcessedCount() {
        return processedCount.get();
    }

    public long getFailedCount() {
        return failedCount.get();
    }

    public long getAverageProcessingTime() {
        long count = processedCount.get();
        return count > 0 ? totalProcessingTime.get() / count : 0;
    }

    public void resetStats() {
        processedCount.set(0);
        failedCount.set(0);
        totalProcessingTime.set(0);
    }
}

