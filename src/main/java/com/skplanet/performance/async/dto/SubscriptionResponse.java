package com.skplanet.performance.async.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 서비스 가입/해지 응답 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionResponse {

    private String requestId;           // 요청 고유 ID
    private String status;              // ACCEPTED, COMPLETED, FAILED
    private String message;             // 응답 메시지
    private long processingTimeMs;      // 처리 시간 (ms)
    private LocalDateTime responseTime; // 응답 시간

    public static SubscriptionResponse accepted(String requestId, long processingTimeMs) {
        return SubscriptionResponse.builder()
                .requestId(requestId)
                .status("ACCEPTED")
                .message("요청이 접수되었습니다. 비동기로 처리됩니다.")
                .processingTimeMs(processingTimeMs)
                .responseTime(LocalDateTime.now())
                .build();
    }

    public static SubscriptionResponse completed(String requestId, long processingTimeMs) {
        return SubscriptionResponse.builder()
                .requestId(requestId)
                .status("COMPLETED")
                .message("요청이 완료되었습니다.")
                .processingTimeMs(processingTimeMs)
                .responseTime(LocalDateTime.now())
                .build();
    }

    public static SubscriptionResponse failed(String requestId, String errorMessage, long processingTimeMs) {
        return SubscriptionResponse.builder()
                .requestId(requestId)
                .status("FAILED")
                .message(errorMessage)
                .processingTimeMs(processingTimeMs)
                .responseTime(LocalDateTime.now())
                .build();
    }
}

