# 비동기 처리 성능 비교 가이드

## 📋 개요

외부기관 서비스 가입/해지 API의 **동기 vs 비동기** 처리 성능 비교 데모입니다.
RabbitMQ를 활용한 비동기 처리로 API 응답 속도를 **35배 이상 개선**할 수 있습니다.

---

## 🚨 Case Study: SLA 위반 위기

### 상황
- 외부 제휴기관(통신사, 카드사)에서 **서비스 가입/해지 통보 API** 호출
- 평소 200ms 내 응답으로 문제없이 운영
- 월말 정산 시즌 **트래픽 10배 폭증** → 응답 시간 **3~5초까지 지연**

### 문제
- 외부기관으로부터 **"500ms 이내 응답 필수"** SLA 요건 통보
- 기존 동기 방식으로는 SLA 준수 불가능

### 해결
- RabbitMQ를 활용한 **비동기 처리 전환**
- 응답 시간 **700ms → 20ms** (35배 개선)
- SLA 준수 성공!

---

## 🎯 API 비교

| 구분 | 동기 API (개선 전) | 비동기 API (개선 후) |
|:---:|:---:|:---:|
| **엔드포인트** | `POST /api/subscription/sync` | `POST /api/subscription/async` |
| **처리 방식** | 모든 작업 완료 후 응답 | 검증 후 MQ 발행, 즉시 응답 |
| **응답 상태** | `COMPLETED` | `ACCEPTED` |
| **예상 응답시간** | 500ms ~ 1,000ms | 10ms ~ 30ms |
| **TPS** | ~70 | ~2,500 |
| **SLA 준수** | ❌ 위반 | ✅ 준수 |

---

## 🔧 아키텍처

### 동기 방식 (Before)
```
[외부기관] → [API 호출] → [검증] → [DB저장] → [정산] → [알림] → [응답]
                          10ms    200ms     350ms    150ms   = 700ms+
```

### 비동기 방식 (After)
```
[외부기관] → [API 호출] → [검증] → [MQ발행] → [즉시응답] = 20ms!
                          10ms     5ms
                                    ↓
                             [RabbitMQ Queue]
                                    ↓
                    [Consumer: DB저장 + 정산 + 알림] (백그라운드)
```

---

## 🚀 사용 방법

### 1. 애플리케이션 시작

```bash
# Docker로 RabbitMQ 시작
docker-compose up -d

# 애플리케이션 시작
./gradlew bootRun
```

### 2. 대시보드 접속

- **홈 화면**: http://localhost:8082
- **비동기 대시보드**: http://localhost:8082/async-dashboard

### 3. 간단 테스트

대시보드에서 "동기 API 테스트" / "비동기 API 테스트" 버튼 클릭

### 4. nGrinder 부하 테스트

실제 성능 비교는 nGrinder로 진행

---

## 📊 API 엔드포인트

### 구독 처리 API

| Method | Endpoint | 설명 |
|--------|----------|------|
| POST | `/api/subscription/sync` | 동기 방식 구독 처리 |
| POST | `/api/subscription/async` | 비동기 방식 구독 처리 |
| GET | `/api/subscription/stats` | 처리 통계 조회 |
| DELETE | `/api/subscription/stats` | 통계 초기화 |

### 요청 예시

```json
{
    "userId": "user001",
    "serviceId": "SVC001",
    "action": "SUBSCRIBE",
    "partnerCode": "PARTNER001"
}
```

### 동기 API 응답 예시

```json
{
    "requestId": "550e8400-e29b-41d4-a716-446655440000",
    "status": "COMPLETED",
    "message": "요청이 완료되었습니다.",
    "processingTimeMs": 723,
    "responseTime": "2026-02-07T10:30:00"
}
```

### 비동기 API 응답 예시

```json
{
    "requestId": "550e8400-e29b-41d4-a716-446655440000",
    "status": "ACCEPTED",
    "message": "요청이 접수되었습니다. 비동기로 처리됩니다.",
    "processingTimeMs": 18,
    "responseTime": "2026-02-07T10:30:00"
}
```

---

## 🔥 nGrinder 테스트 가이드

### 제공 스크립트

| 스크립트 | 설명 | 권장 설정 |
|---------|------|----------|
| `SubscriptionSyncTest.groovy` | 동기 API 부하 테스트 | VUser: 50, 3분 |
| `SubscriptionAsyncTest.groovy` | 비동기 API 부하 테스트 | VUser: 50, 3분 |
| `SubscriptionCompareTest.groovy` | 동기/비동기 동시 비교 | VUser: 30, 5분 |

### 테스트 순서

1. nGrinder 웹 UI 접속 (http://localhost:8880)
2. Script → Create a script
3. 스크립트 코드 붙여넣기
4. Performance Test → Create Test
5. 테스트 실행 및 결과 비교

### 예상 결과

| 구분 | 동기 API | 비동기 API | 개선율 |
|:---:|:---:|:---:|:---:|
| 평균 응답시간 | 700ms | 20ms | **35배** |
| 최대 응답시간 | 3,000ms | 50ms | **60배** |
| TPS | 70 | 2,500 | **35배** |
| 에러율 | 5% (Timeout) | 0% | - |

---

## ⚠️ 핵심 포인트

### 1. 동기 처리의 문제점

```java
// ❌ 동기 방식 - 모든 처리 완료 후 응답
@PostMapping("/sync")
public Response handleSync(Request request) {
    validate(request);      // 10ms
    saveToDatabase(request); // 200ms
    processPoints(request);  // 350ms
    sendNotification(request); // 150ms
    return Response.completed(); // 총 710ms 후 응답
}
```

**문제점:**
- 모든 처리가 완료되어야 응답 가능
- 하나라도 느려지면 전체 응답 지연
- 트래픽 증가 시 Thread Pool 고갈

### 2. 비동기 처리의 해결책

```java
// ✅ 비동기 방식 - 검증 후 즉시 응답
@PostMapping("/async")
public Response handleAsync(Request request) {
    validate(request);       // 10ms
    rabbitTemplate.convertAndSend(QUEUE, request); // 5ms
    return Response.accepted(); // 15ms 후 즉시 응답!
}

// Consumer에서 백그라운드 처리
@RabbitListener(queues = QUEUE)
public void process(Request request) {
    saveToDatabase(request);
    processPoints(request);
    sendNotification(request);
    // API 응답과 무관하게 처리
}
```

**장점:**
- 즉시 응답으로 SLA 준수
- 장애 전파 차단 (MQ가 버퍼 역할)
- Consumer 수평 확장 가능

---

## 📁 프로젝트 구조

```
src/main/java/com/skplanet/performance/
├── async/
│   ├── dto/
│   │   ├── SubscriptionRequest.java    # 요청 DTO
│   │   └── SubscriptionResponse.java   # 응답 DTO
│   ├── service/
│   │   ├── SyncSubscriptionService.java   # 동기 처리 서비스
│   │   └── AsyncSubscriptionService.java  # 비동기 처리 서비스
│   └── consumer/
│       └── SubscriptionConsumer.java   # RabbitMQ Consumer
├── controller/
│   ├── SubscriptionController.java     # 구독 API
│   └── AsyncDashboardController.java   # 대시보드
├── config/
│   └── RabbitMQConfig.java             # RabbitMQ 설정
src/main/resources/templates/
└── async-dashboard.html                # 비동기 대시보드 UI

ngrinder-scripts/
├── SubscriptionSyncTest.groovy         # 동기 API 테스트
├── SubscriptionAsyncTest.groovy        # 비동기 API 테스트
└── SubscriptionCompareTest.groovy      # 비교 테스트
```

---

## 🎓 교육 포인트

1. **SLA가 중요한 API는 비동기 처리 고려**
   - 외부 시스템 연동 시 응답 시간 보장 필요

2. **"접수 완료"만 알려주면 된다**
   - 실제 처리는 백그라운드에서 수행
   - 상태 조회 API 별도 제공

3. **Message Queue의 역할**
   - 버퍼 역할로 트래픽 스파이크 흡수
   - 장애 전파 차단
   - 재처리 가능한 구조

4. **확장성 확보**
   - Consumer 수평 확장으로 처리량 증가
   - API 서버와 Worker 분리

---

## 💡 실무 적용 시 고려사항

1. **멱등성(Idempotency) 보장**
   - 동일 요청 중복 처리 방지
   - requestId 기반 중복 체크

2. **Dead Letter Queue (DLQ)**
   - 처리 실패 메시지 별도 관리
   - 재처리 또는 알림 발송

3. **모니터링**
   - Queue 적체 모니터링
   - Consumer 처리 지연 알림

4. **Graceful Shutdown**
   - 애플리케이션 종료 시 처리 중인 메시지 완료 대기

