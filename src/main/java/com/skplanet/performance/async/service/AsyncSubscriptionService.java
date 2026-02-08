package com.skplanet.performance.async.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.skplanet.performance.async.dto.SubscriptionRequest;
import com.skplanet.performance.async.dto.SubscriptionResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicLong;

/**
 * 비동기 방식 구독 처리 서비스 (성능 개선 후)
 *
 * 개선점:
 * 1. 요청 검증 후 즉시 응답 (MQ에 발행만)
 * 2. 실제 처리는 Consumer에서 비동기로 수행
 * 3. 응답 시간 대폭 단축 (500ms → 20ms)
 * 4. SLA 준수 가능
 */
@Slf4j
@Service
public class AsyncSubscriptionService {

    public static final String SUBSCRIPTION_QUEUE = "subscription.queue";
    public static final String SUBSCRIPTION_EXCHANGE = "subscription.exchange";
    public static final String SUBSCRIPTION_ROUTING_KEY = "subscription.routing.key";

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    // 처리 통계
    private final AtomicLong totalRequests = new AtomicLong(0);
    private final AtomicLong totalProcessingTime = new AtomicLong(0);

    public AsyncSubscriptionService(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = new ObjectMapper();
        this.objectMapper.registerModule(new JavaTimeModule());
    }

    /**
     * 비동기 방식으로 구독 요청 처리
     * 검증 후 MQ에 발행하고 즉시 응답
     */
    public SubscriptionResponse processAsync(SubscriptionRequest request) {
        long startTime = System.currentTimeMillis();

        log.info("[ASYNC] 요청 접수: requestId={}, action={}",
                request.getRequestId(), request.getAction());

        try {
            // Step 1: 요청 검증만 수행 (10ms)
            validateRequest(request);

            // Step 2: MQ에 메시지 발행 (5ms 이내)
            publishToQueue(request);

            long processingTime = System.currentTimeMillis() - startTime;

            // 통계 업데이트
            totalRequests.incrementAndGet();
            totalProcessingTime.addAndGet(processingTime);

            log.info("[ASYNC] 요청 접수 완료 (MQ 발행): requestId={}, 소요시간={}ms",
                    request.getRequestId(), processingTime);

            // 즉시 응답 - 실제 처리는 Consumer에서 비동기로 수행
            return SubscriptionResponse.accepted(request.getRequestId(), processingTime);

        } catch (Exception e) {
            long processingTime = System.currentTimeMillis() - startTime;
            log.error("[ASYNC] 요청 접수 실패: requestId={}, error={}",
                    request.getRequestId(), e.getMessage());
            return SubscriptionResponse.failed(request.getRequestId(), e.getMessage(), processingTime);
        }
    }

    /**
     * 요청 검증 (약 10ms)
     */
    private void validateRequest(SubscriptionRequest request) {
        simulateProcessing(5, 15);

        if (request.getUserId() == null || request.getUserId().isEmpty()) {
            throw new IllegalArgumentException("userId는 필수입니다.");
        }
        if (request.getServiceId() == null || request.getServiceId().isEmpty()) {
            throw new IllegalArgumentException("serviceId는 필수입니다.");
        }
        log.debug("[ASYNC] 요청 검증 완료");
    }

    /**
     * RabbitMQ에 메시지 발행
     */
    private void publishToQueue(SubscriptionRequest request) {
        try {
            String message = objectMapper.writeValueAsString(request);
            rabbitTemplate.convertAndSend(SUBSCRIPTION_EXCHANGE, SUBSCRIPTION_ROUTING_KEY, message);
            log.debug("[ASYNC] MQ 발행 완료: queue={}", SUBSCRIPTION_QUEUE);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("메시지 직렬화 실패", e);
        }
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

