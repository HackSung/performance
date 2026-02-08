# Redis 캐시 성능 비교 가이드 (Write-Back 패턴)

## 📋 개요

상품 조회수(view_count) UPDATE 시 발생하는 **Row Lock 경합** 문제를 
**Redis Write-Back 패턴**으로 해결하여 응답 시간을 **50배 이상 개선**합니다.

---

## 🚨 Case Study: 인기 상품 조회 시 DB 다운

### 상황
- 인기 상품 페이지 조회 시 **조회수 UPDATE**가 함께 실행
- 동일 상품에 100 TPS 조회 요청 발생

### 문제
- `UPDATE products SET view_count = view_count + 1 WHERE id = ?`
- 동일 Row에 **Lock 경합** 발생
- SELECT 쿼리도 **Lock 대기**로 느려짐
- 응답 시간 **500ms ~ 1,000ms**, DB CPU 100%

### 해결
- Redis Write-Back 패턴 적용
- 응답 시간 **10ms 이하**, DB 부하 **98% 감소**

---

## 🎯 아키텍처 비교

### ❌ DB 직접 방식 (Before)

```
[조회 요청] → [UPDATE view_count +1] → [Row Lock 경합]
                                            ↓
           ← [응답 500ms+] ← [SELECT product] ← [Lock 대기]
```

**문제점:**
- 매 요청마다 UPDATE 쿼리 실행
- 동일 Row에 Lock 경합
- SELECT도 Lock 대기로 지연
- DB Write IOPS 폭증

### ✅ Redis Write-Back 방식 (After)

```
[조회 요청] → [Redis INCR] → [즉시 응답 5ms]
                   ↓ (비동기)
        [스케줄러 1분마다]
                   ↓
        [Batch UPDATE] → [DB 반영]
```

**개선점:**
- Redis INCR (1ms 이하, Lock 없음)
- 상품 정보는 Redis 캐시에서 조회
- 1분마다 배치로 DB 반영
- DB Write **98% 감소**

---

## 🚀 사용 방법

### 1. 애플리케이션 시작

```bash
# Docker로 MySQL, Redis 시작
docker-compose up -d

# 애플리케이션 시작
./gradlew bootRun
```

### 2. 대시보드 접속

- **홈 화면**: http://localhost:8082
- **Redis 캐시 대시보드**: http://localhost:8082/cache-dashboard

### 3. API 테스트

```bash
# DB 직접 방식 (느림)
curl http://localhost:8082/api/product/view/db/1

# Redis Write-Back 방식 (빠름)
curl http://localhost:8082/api/product/view/redis/1

# 통계 조회
curl http://localhost:8082/api/product/view/stats

# 강제 동기화
curl -X POST http://localhost:8082/api/product/view/sync
```

---

## 📊 API 엔드포인트

### 상품 조회수 API

| Method | Endpoint | 설명 |
|--------|----------|------|
| GET | `/api/product/view/db/{id}` | DB 직접 방식 (Lock 발생) |
| GET | `/api/product/view/redis/{id}` | Redis Write-Back 방식 |
| GET | `/api/product/view/stats` | 통계 조회 |
| DELETE | `/api/product/view/stats` | 통계 초기화 |
| POST | `/api/product/view/sync` | 강제 동기화 |
| GET | `/api/product/view/pending/{id}` | Redis 누적 조회수 확인 |

### 응답 예시

```json
{
    "productId": 1,
    "productName": "상품 1",
    "viewCount": 1523,
    "method": "REDIS_WRITE_BACK",
    "responseTimeMs": 5
}
```

---

## 🔧 Write-Back 패턴 상세

### 1. 조회수 증가 (Redis INCR)

```java
// Redis Key: "product:view:{productId}"
redisTemplate.opsForValue().increment("product:view:123", 1);
// 1ms 이하, 원자적 연산, Lock 없음
```

### 2. 스케줄러 동기화 (1분마다)

```java
@Scheduled(fixedRate = 60000) // 1분마다 실행
public void syncViewCountsToDatabase() {
    // 1. Redis에서 모든 조회수 키 조회
    Set<String> keys = redisTemplate.keys("product:view:*");
    
    // 2. GETSET으로 값 가져오고 0으로 초기화 (원자적)
    for (String key : keys) {
        Long count = redisTemplate.opsForValue().getAndSet(key, 0);
        // ...
    }
    
    // 3. DB Batch UPDATE
    productRepository.incrementViewCountByAmount(productId, count);
}
```

### 3. 실시간 조회수 계산

```java
// 실시간 조회수 = DB 값 + Redis 누적값
Long realTimeViewCount = dbViewCount + redisTemplate.opsForValue().get(key);
```

---

## 🔥 nGrinder 부하 테스트

### 제공 스크립트

| 스크립트 | 설명 | 권장 설정 |
|---------|------|----------|
| `ProductViewDbTest.groovy` | DB 직접 방식 | VUser: 50~100, 3분 |
| `ProductViewRedisTest.groovy` | Redis Write-Back | VUser: 50~100, 3분 |
| `ProductViewCompareTest.groovy` | 동시 비교 | VUser: 30~50, 5분 |

### 핵심 테스트 포인트

- **동일 상품(ID=1)**에 요청 집중하여 **Lock 경합 재현**
- VUser 증가에 따른 **응답 시간 변화** 관찰
- DB 직접 방식: VUser 증가 시 응답 시간 **급격히 증가**
- Redis 방식: VUser 증가해도 응답 시간 **일정 유지**

### 예상 결과

| 구분 | DB 직접 | Redis Write-Back | 개선율 |
|:---:|:---:|:---:|:---:|
| 평균 응답시간 | 500ms | 10ms | **50배** |
| TPS | 100 | 5,000 | **50배** |
| DB Write 부하 | 100% | 2% | **98% 감소** |

---

## 📁 프로젝트 구조

```
src/main/java/com/skplanet/performance/
├── entity/
│   └── Product.java                      # viewCount 필드 포함
├── repository/
│   └── ProductRepository.java            # incrementViewCount 메서드
├── cache/
│   ├── service/
│   │   ├── ProductViewService.java       # DB 직접 방식
│   │   └── ProductViewCacheService.java  # Redis Write-Back
│   └── scheduler/
│       └── ViewCountSyncScheduler.java   # 동기화 스케줄러
├── controller/
│   ├── ProductViewController.java        # 조회수 API
│   └── CacheDashboardController.java     # 대시보드
src/main/resources/templates/
└── cache-dashboard.html                  # 대시보드 UI

ngrinder-scripts/
├── ProductViewDbTest.groovy
├── ProductViewRedisTest.groovy
└── ProductViewCompareTest.groovy
```

---

## 🎓 교육 포인트

### 1. Row Lock 경합 문제
- 동일 Row에 UPDATE 집중 시 Lock 경합
- SELECT도 Lock 대기로 지연
- 읽기 성능까지 저하

### 2. Write-Back 패턴의 장점
- 쓰기를 메모리(Redis)에서 처리
- 주기적으로 배치 반영
- DB 부하 대폭 감소

### 3. 실시간성 vs 일관성 Trade-off
- 1분 지연 허용 (대부분의 조회수는 즉시 정확할 필요 없음)
- 비즈니스 요건에 따라 동기화 주기 조정

### 4. 데이터 유실 방지
- Redis 영속화 (AOF/RDB)
- 애플리케이션 종료 시 강제 동기화 (`@PreDestroy`)
- 실패 시 Redis에 다시 추가하여 재시도

---

## ⚠️ 실무 적용 시 고려사항

1. **동기화 주기 설정**
   - 너무 짧으면: DB 부하 증가
   - 너무 길면: 데이터 유실 위험 증가
   - 권장: 1분 ~ 5분

2. **Redis 장애 대응**
   - Fallback으로 DB 직접 처리
   - Redis Sentinel/Cluster 구성

3. **정확한 조회수가 필요한 경우**
   - 결제, 정산 등은 DB 직접 사용
   - 조회수, 좋아요 등 통계성 데이터에 적합

4. **캐시 무효화**
   - 상품 정보 수정 시 캐시 무효화 필요
   - `invalidateCache(productId)` 호출

