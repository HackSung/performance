# nGrinder Scripts - Performance Case Studies

Java 성능 최적화 교육을 위한 nGrinder 부하 테스트 스크립트 모음입니다.

## 📁 Case Study별 스크립트 목록

### 🚀 Case Study 3: Redis Write-Back 패턴 (상품 조회수)

Row Lock 경합 효과를 측정하는 스크립트들입니다.

#### 1. ProductViewDbTest.groovy ⭐
- **테스트 대상**: `GET /api/product/view/db/1`
- **방식**: DB 직접 (UPDATE + SELECT)
- **예상 결과**: Lock 경합으로 응답시간 증가
  - 단일 요청: 5~10ms
  - 100 TPS: 500~1,000ms (Lock 대기)
- **권장 설정**:
  - Agent: 1
  - VUser: 100
  - Duration: 3분
  - Target TPS: 100

#### 2. ProductViewRedisTest.groovy ⭐
- **테스트 대상**: `GET /api/product/view/redis/1`
- **방식**: Redis Write-Back (INCR + SELECT)
- **예상 결과**: Lock 없어 일정한 응답시간 유지
  - 단일 요청: 5~10ms
  - 100 TPS: 5~10ms (일정)
- **권장 설정**:
  - Agent: 1
  - VUser: 100
  - Duration: 3분
  - Target TPS: 100

#### 3. ProductViewCompareTest.groovy
- **테스트 대상**: DB 직접 vs Redis Write-Back 동시 비교
- **특징**: 하나의 스크립트에서 두 API를 번갈아 호출
- **nGrinder 리포트**: Test 1(DB) vs Test 2(Redis) 개별 통계
- **권장 설정**:
  - Agent: 1
  - VUser: 50
  - Duration: 5분

### ⚡ Case Study 2: 비동기 처리 개선 (서비스 해지)

동기 vs 비동기 응답시간을 비교하는 스크립트들입니다.

#### 4. CancellationSyncTest.groovy ⭐
- **테스트 대상**: `POST /api/cancellation/sync`
- **방식**: 동기 처리 (DB 저장 완료 후 응답)
- **예상 결과**: 
  - TPS: 10~20
  - 응답시간: 1,000~1,500ms
  - 에러율: ~5%
- **권장 설정**:
  - Agent: 1
  - VUser: 50
  - Duration: 3분

#### 5. CancellationAsyncTest.groovy ⭐
- **테스트 대상**: `POST /api/cancellation/async`
- **방식**: 비동기 처리 (RabbitMQ 전달 후 즉시 응답)
- **예상 결과**:
  - TPS: 100+
  - 응답시간: 5~15ms
  - 에러율: 0%
- **권장 설정**:
  - Agent: 1
  - VUser: 50
  - Duration: 3분

#### 6. CancellationCompareTest.groovy
- **테스트 대상**: 동기 vs 비동기 동시 비교
- **특징**: 하나의 스크립트에서 두 API를 번갈아 호출
- **nGrinder 리포트**: Test 1(Sync) vs Test 2(Async) 개별 통계
- **권장 설정**:
  - Agent: 1
  - VUser: 30
  - Duration: 3분

### 📦 기타 스크립트 (참고용)

#### 7. ProductInsertTest.groovy
- **테스트 대상**: `POST /api/products`
- **설명**: Product INSERT API 테스트 (10가지 템플릿)
- **용도**: 배치 성능 비교의 부하 시뮬레이션

#### 8. ProductInsertSimpleTest.groovy
- **테스트 대상**: `POST /api/products`
- **설명**: 간단한 INSERT 테스트 (Smoke Test)

#### 9. ProductMixedScenarioTest.groovy
- **테스트 대상**: 실전 CRUD 혼합 시나리오
- **비율**: 70% READ, 20% CREATE, 10% UPDATE

#### 10. SubscriptionSyncTest.groovy, SubscriptionAsyncTest.groovy
- **설명**: 구 버전 API 스크립트 (참고용)
- **상태**: Deprecated (CancellationSyncTest.groovy, CancellationAsyncTest.groovy 사용 권장)

---

## 🚀 빠른 시작 가이드

### 1️⃣ nGrinder 접속 및 로그인

```bash
# nGrinder 시작 (아직 시작하지 않았다면)
./start-ngrinder.sh

# 브라우저 접속
open http://localhost:8080

# 로그인
# ID: admin
# PW: admin
```

### 2️⃣ 스크립트 등록

1. **좌측 메뉴 → Script 클릭**
2. **Create a script 버튼 클릭**
3. **스크립트 작성**:
   - Script Name: `ProductViewDbTest` (예시)
   - Script Type: `Groovy`
   - 해당 `.groovy` 파일 내용을 복사 붙여넣기
4. **Validate 버튼** 클릭하여 문법 검증
5. **Save 버튼** 클릭

### 3️⃣ 성능 테스트 생성 및 실행

1. **좌측 메뉴 → Performance Test 클릭**
2. **Create Test 버튼 클릭**
3. **테스트 설정**:
   - **Test Name**: "Redis Write-Back vs DB Direct" (예시)
   - **Agent**: 1
   - **Vuser per agent**: 100 (스크립트별 권장값 참조)
   - **Script**: 등록한 스크립트 선택
   - **Duration**: 3분 (00:03:00)
   - **Run Count**: Infinite (체크)
   - **Enable Ramp-Up**: 체크, Period: 1분
4. **Save and Start 버튼** 클릭

### 4️⃣ 결과 확인

테스트 완료 후:
1. **Detailed Report 클릭**
2. **주요 지표 확인**:
   - **TPS** (Transaction Per Second): 초당 처리량
   - **Mean Test Time (MTT)**: 평균 응답시간
   - **Peak TPS**: 최대 처리량
   - **Executed Tests**: 총 실행 횟수
   - **Errors**: 에러 발생 수

---

## 📊 예상 테스트 결과

### Case Study 2: 비동기 처리 비교

| 방식 | TPS | 평균 응답시간 | 에러율 | 개선율 |
|------|-----|------------|-------|--------|
| **동기** (Sync) | 10~20 | 1,000~1,500ms | ~5% | - |
| **비동기** (Async) | 100+ | 5~15ms | 0% | **100배** |

### Case Study 3: Redis Write-Back 비교

| 방식 | TPS | 평균 응답시간 | 에러율 | 개선율 |
|------|-----|------------|-------|--------|
| **DB 직접** | 50~70 | 500~1,000ms | ~10% | - |
| **Redis Write-Back** | 100+ | 5~10ms | 0% | **100배** |

---

## 🎯 테스트 시나리오별 가이드

### 시나리오 1: Row Lock 경합 효과 측정 (Case Study 3)

**목적**: 동일 상품에 대한 동시 조회로 UPDATE Lock 경합 재현

**스크립트**: `ProductViewDbTest.groovy` vs `ProductViewRedisTest.groovy`

**테스트 순서**:
1. **사전 준비**:
   ```bash
   # 테스트 상품 생성
   curl -X POST "http://localhost:8081/api/product/view/create-test-product"
   
   # 통계 초기화
   curl -X DELETE "http://localhost:8081/api/product/view/stats"
   ```

2. **DB 직접 방식 테스트**:
   - 스크립트: `ProductViewDbTest.groovy`
   - VUser: 100
   - Duration: 3분
   - 예상: 응답시간 점점 증가 (Lock 대기)

3. **대시보드 확인**:
   ```bash
   open http://localhost:8081/cache-dashboard
   ```

4. **통계 초기화**:
   ```bash
   curl -X DELETE "http://localhost:8081/api/product/view/stats"
   curl -X POST "http://localhost:8081/api/product/view/sync"
   ```

5. **Redis Write-Back 테스트**:
   - 스크립트: `ProductViewRedisTest.groovy`
   - 동일 설정 (VUser: 100, Duration: 3분)
   - 예상: 응답시간 일정 유지

6. **결과 비교**:
   - nGrinder 리포트에서 TPS, MTT 비교
   - 대시보드에서 실시간 통계 확인

### 시나리오 2: 동기 vs 비동기 응답 속도 비교 (Case Study 2)

**목적**: 외부 API 응답 시간 제약 상황에서 비동기 처리 효과 측정

**스크립트**: `CancellationSyncTest.groovy` vs `CancellationAsyncTest.groovy`

**테스트 순서**:
1. **사전 준비**:
   ```bash
   # 통계 초기화
   curl -X DELETE "http://localhost:8081/api/cancellation/stats"
   ```

2. **동기 방식 테스트**:
   - 스크립트: `CancellationSyncTest.groovy`
   - VUser: 50
   - Duration: 3분
   - 예상: TPS 낮음, 응답시간 높음

3. **대시보드 확인**:
   ```bash
   open http://localhost:8081/async-dashboard
   ```

4. **통계 초기화**:
   ```bash
   curl -X DELETE "http://localhost:8081/api/cancellation/stats"
   ```

5. **비동기 방식 테스트**:
   - 스크립트: `CancellationAsyncTest.groovy`
   - 동일 설정 (VUser: 50, Duration: 3분)
   - 예상: TPS 높음, 응답시간 낮음

6. **결과 비교**:
   - nGrinder: TPS 10배 차이, MTT 100배 차이
   - RabbitMQ: http://localhost:15672 (메시지 처리 확인)

---

## ⚙️ 테스트 팁

### Docker 네트워크 확인

nGrinder Agent와 Spring Boot App이 같은 Docker 네트워크에 있어야 합니다:

```bash
# 네트워크 확인
docker network inspect performance_default

# 컨테이너 IP 확인
docker inspect perf-app | grep IPAddress
```

### 스크립트 URL 설정

**중요**: nGrinder Worker 프로세스에서 DNS 해석 문제를 우회하기 위해 **IP 주소를 직접 사용**합니다:

```groovy
// ✅ IP 주소 사용 (권장 - 모든 스크립트에 적용됨)
public static String baseUrl = "http://172.19.0.6:8081"

// ❌ 호스트명 사용 (Worker 프로세스에서 DNS 실패)
public static String baseUrl = "http://perf-app:8081"
```

**IP 주소 확인 방법**:
```bash
docker network inspect performance_perf-network --format '{{range .Containers}}{{.Name}}: {{.IPv4Address}}{{"\n"}}{{end}}' | grep perf-app
# 출력: perf-app: 172.19.0.6/16
```

> ⚠️ **주의**: Docker 컨테이너 재생성 시 IP가 변경될 수 있습니다. 
> IP가 변경되면 스크립트의 `baseUrl`도 수정해야 합니다.

### 테스트 전 체크리스트

✅ **Spring Boot App 정상 작동**:
```bash
curl http://localhost:8081/actuator/health
```

✅ **테스트 상품 생성** (Case Study 3):
```bash
curl -X POST "http://localhost:8081/api/product/view/create-test-product"
```

✅ **RabbitMQ 연결** (Case Study 2):
```bash
curl "http://localhost:8081/api/cancellation/queue/count"
```

### 통계 초기화

각 테스트 전에 통계를 초기화하세요:

```bash
# Case Study 2
curl -X DELETE "http://localhost:8081/api/cancellation/stats"

# Case Study 3
curl -X DELETE "http://localhost:8081/api/product/view/stats"
curl -X POST "http://localhost:8081/api/product/view/sync"  # Redis 동기화
```

---

## 📈 결과 분석 가이드

### nGrinder 리포트 해석

**TPS (Transaction Per Second)**
- 초당 처리 가능한 요청 수
- 높을수록 좋음
- 동기 vs 비동기: 10배 차이 예상

**MTT (Mean Test Time)**
- 평균 응답 시간 (ms)
- 낮을수록 좋음
- DB 직접 vs Redis: 100배 차이 예상 (부하 시)

**Peak TPS**
- 최대 순간 처리량
- 시스템 최대 성능 지표

**Errors**
- 에러 발생 수
- 0이 이상적
- Lock 타임아웃 발생 시 증가

### 대시보드 비교

**배치 대시보드**: http://localhost:8081/batch-dashboard
- 실행 시간, 메모리 사용량, TPS 비교

**비동기 대시보드**: http://localhost:8081/async-dashboard
- 동기/비동기 응답시간, 처리량, RabbitMQ 큐 크기

**캐시 대시보드**: http://localhost:8081/cache-dashboard
- DB/Redis 응답시간, 성능 개선율, 동기화 상태

---

## 🔧 트러블슈팅

### 1. Connection Refused 에러

**증상**: `java.net.ConnectException: Connection refused`

**원인**: Docker 네트워크 문제

**해결**:
```bash
# 1. App이 정상 실행 중인지 확인
docker ps | grep perf-app

# 2. App 로그 확인
docker logs perf-app --tail 50

# 3. 네트워크 확인
docker network inspect performance_default
```

### 2. 404 Not Found 에러

**증상**: `404 Not Found`

**원인**: API 경로 오류

**해결**:
- 스크립트의 baseUrl 및 경로 확인
- 브라우저에서 직접 API 호출 테스트

### 3. 응답시간이 예상과 다름

**Case Study 3 (Redis)가 느린 경우**:
```bash
# Redis 상태 확인
docker exec perf-redis redis-cli PING

# Redis 초기화 (잘못된 데이터 제거)
docker exec perf-redis redis-cli FLUSHALL
```

**Case Study 2 (비동기)가 느린 경우**:
```bash
# RabbitMQ 큐 확인
curl "http://localhost:8081/api/cancellation/queue/count"

# Consumer 로그 확인
docker logs perf-app | grep -i "CancellationConsumer"
```

---

## 📚 참고 자료

### 관련 문서
- **메인 README**: `../README.md` - 전체 시스템 가이드
- **nGrinder 가이드**: `../NGRINDER_PRODUCT_TEST_GUIDE.md` - 상세 사용법

### 대시보드 URL
- **메인 홈**: http://localhost:8081
- **배치 비교**: http://localhost:8081/batch-dashboard
- **비동기 비교**: http://localhost:8081/async-dashboard
- **Redis 캐시**: http://localhost:8081/cache-dashboard

### 모니터링 URL
- **nGrinder**: http://localhost:8080 (admin/admin)
- **RabbitMQ**: http://localhost:15672 (perfuser/perfpass)
- **Pinpoint**: http://localhost:8079

---

**작성일**: 2026-02-08
**최종 수정**: 2026-02-08


