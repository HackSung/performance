package com.skplanet.performance.controller;

import com.skplanet.performance.async.consumer.SubscriptionConsumer;
import com.skplanet.performance.async.dto.SubscriptionRequest;
import com.skplanet.performance.async.dto.SubscriptionResponse;
import com.skplanet.performance.async.service.AsyncSubscriptionService;
import com.skplanet.performance.async.service.SyncSubscriptionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 서비스 구독(가입/해지) API Controller
 *
 * 동기 방식과 비동기 방식의 API를 제공하여 성능 비교 테스트 가능
 */
@RestController
@RequestMapping("/api/subscription")
@RequiredArgsConstructor
@Slf4j
public class SubscriptionController {

    private final SyncSubscriptionService syncService;
    private final AsyncSubscriptionService asyncService;
    private final SubscriptionConsumer consumer;

    /**
     * 동기 방식 구독 처리 API (성능 개선 전)
     *
     * 모든 처리(DB저장, 정산, 알림)가 완료된 후 응답
     * 예상 응답시간: 500ms ~ 1,000ms
     */
    @PostMapping("/sync")
    public ResponseEntity<SubscriptionResponse> handleSubscriptionSync(
            @RequestBody SubscriptionRequest request) {

        // requestId가 없으면 생성
        if (request.getRequestId() == null) {
            request.setRequestId(java.util.UUID.randomUUID().toString());
        }
        if (request.getRequestTime() == null) {
            request.setRequestTime(LocalDateTime.now());
        }

        log.info("[API-SYNC] 동기 구독 요청: userId={}, action={}",
                request.getUserId(), request.getAction());

        SubscriptionResponse response = syncService.processSync(request);

        return ResponseEntity.ok(response);
    }

    /**
     * 비동기 방식 구독 처리 API (성능 개선 후)
     *
     * 요청 검증 후 MQ에 발행하고 즉시 응답
     * 예상 응답시간: 10ms ~ 30ms
     */
    @PostMapping("/async")
    public ResponseEntity<SubscriptionResponse> handleSubscriptionAsync(
            @RequestBody SubscriptionRequest request) {

        // requestId가 없으면 생성
        if (request.getRequestId() == null) {
            request.setRequestId(java.util.UUID.randomUUID().toString());
        }
        if (request.getRequestTime() == null) {
            request.setRequestTime(LocalDateTime.now());
        }

        log.info("[API-ASYNC] 비동기 구독 요청: userId={}, action={}",
                request.getUserId(), request.getAction());

        SubscriptionResponse response = asyncService.processAsync(request);

        return ResponseEntity.ok(response);
    }

    /**
     * 처리 통계 조회
     */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        Map<String, Object> stats = new LinkedHashMap<>();

        // 동기 API 통계
        Map<String, Object> syncStats = new LinkedHashMap<>();
        syncStats.put("totalRequests", syncService.getTotalRequests());
        syncStats.put("averageResponseTimeMs", syncService.getAverageProcessingTime());
        stats.put("sync", syncStats);

        // 비동기 API 통계
        Map<String, Object> asyncStats = new LinkedHashMap<>();
        asyncStats.put("totalRequests", asyncService.getTotalRequests());
        asyncStats.put("averageResponseTimeMs", asyncService.getAverageProcessingTime());
        stats.put("async", asyncStats);

        // Consumer 통계
        Map<String, Object> consumerStats = new LinkedHashMap<>();
        consumerStats.put("processedCount", consumer.getProcessedCount());
        consumerStats.put("failedCount", consumer.getFailedCount());
        consumerStats.put("averageProcessingTimeMs", consumer.getAverageProcessingTime());
        stats.put("consumer", consumerStats);

        return ResponseEntity.ok(stats);
    }

    /**
     * 통계 초기화
     */
    @DeleteMapping("/stats")
    public ResponseEntity<Map<String, String>> resetStats() {
        syncService.resetStats();
        asyncService.resetStats();
        consumer.resetStats();

        log.info("통계가 초기화되었습니다.");

        return ResponseEntity.ok(Map.of(
                "status", "SUCCESS",
                "message", "모든 통계가 초기화되었습니다."
        ));
    }

    /**
     * 테스트용 간편 요청 생성 API
     */
    @PostMapping("/sync/simple")
    public ResponseEntity<SubscriptionResponse> handleSyncSimple(
            @RequestParam String userId,
            @RequestParam(defaultValue = "SVC001") String serviceId,
            @RequestParam(defaultValue = "SUBSCRIBE") String action,
            @RequestParam(defaultValue = "PARTNER001") String partnerCode) {

        SubscriptionRequest request = SubscriptionRequest.create(userId, serviceId, action, partnerCode);
        return handleSubscriptionSync(request);
    }

    @PostMapping("/async/simple")
    public ResponseEntity<SubscriptionResponse> handleAsyncSimple(
            @RequestParam String userId,
            @RequestParam(defaultValue = "SVC001") String serviceId,
            @RequestParam(defaultValue = "SUBSCRIBE") String action,
            @RequestParam(defaultValue = "PARTNER001") String partnerCode) {

        SubscriptionRequest request = SubscriptionRequest.create(userId, serviceId, action, partnerCode);
        return handleSubscriptionAsync(request);
    }
}

