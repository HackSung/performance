package com.skplanet.performance.async.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 서비스 가입/해지 요청 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubscriptionRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String requestId;           // 요청 고유 ID
    private String userId;              // 사용자 ID
    private String serviceId;           // 서비스 ID
    private String action;              // SUBSCRIBE / UNSUBSCRIBE
    private String partnerCode;         // 외부기관 코드
    private LocalDateTime requestTime;  // 요청 시간

    public static SubscriptionRequest create(String userId, String serviceId, String action, String partnerCode) {
        return SubscriptionRequest.builder()
                .requestId(java.util.UUID.randomUUID().toString())
                .userId(userId)
                .serviceId(serviceId)
                .action(action)
                .partnerCode(partnerCode)
                .requestTime(LocalDateTime.now())
                .build();
    }
}

