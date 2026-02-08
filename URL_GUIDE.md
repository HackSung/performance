# 🎯 Java 성능 최적화 교육 - 접속 정보

## 🌐 웹 대시보드 URL

### 메인 페이지
```
http://localhost:8081
```

> ⚠️ **중요**: nGrinder가 **8080 포트**를 사용하므로, 이 애플리케이션은 **8081 포트**를 사용합니다!

---

## 📝 모든 서비스 포트 정보

| 서비스 | 포트 | URL | 계정 | start.sh | start-ngrinder.sh |
|--------|------|-----|------|----------|-------------------|
| **Performance App** | 8081 | http://localhost:8081 | - | ✅ | - |
| **nGrinder Controller** | 8080 | http://localhost:8080 | admin/admin | ❌ | ✅ |
| **nGrinder Agent** | - | - | - | ❌ | ✅ |
| **Pinpoint Web** | 8079 | http://localhost:8079 | - | ✅ | - |
| **Pinpoint Collector** | 9991-9996 | - | - | ✅ | - |
| **MySQL** | 3306 | - | perfuser/perfpass | ✅ | - |
| **Redis** | 6379 | - | - | ✅ | - |
| **RabbitMQ** | 5672 | - | perfuser/perfpass | ✅ | - |
| **RabbitMQ Management** | 15672 | http://localhost:15672 | perfuser/perfpass | ✅ | - |
| **HBase Master** | 16010 | http://localhost:16010 | - | ✅ | - |

> 💡 **참고**: 
> - `./start.sh`: 기본 시스템 (Pinpoint + 인프라 + App)
> - `./start-ngrinder.sh`: nGrinder (부하 테스트 필요 시)
> - `docker-compose up -d`: nGrinder 포함 모든 Docker 서비스 (Pinpoint 제외)
> - Pinpoint는 `../pinpoint-docker-official` 디렉토리에 별도 설치

---

## 📍 모든 접속 URL

### Case Study 대시보드

| URL | 설명 | Case Study |
|-----|------|-----------|
| 🏠 **http://localhost:8081** | 메인 홈페이지 | - |
| 📊 **http://localhost:8081/batch-dashboard** | 배치 성능 비교 | CS1: 배치 성능 개선 |
| ⚡ **http://localhost:8081/async-dashboard** | 비동기 처리 비교 | CS2: 비동기 처리 |
| 🚀 **http://localhost:8081/cache-dashboard** | Redis 캐시 비교 | CS3: Redis Write-Back |

### REST API 엔드포인트

**Case Study 1: 배치 성능**
- `POST /api/batch/sample-data?count=10000` - 샘플 CSV 생성
- `POST /api/batch/compare` - 배치 성능 비교 실행
- `POST /api/batch/slow-v1` - Slow V1 실행
- `POST /api/batch/slow-v2` - Slow V2 실행
- `POST /api/batch/slow-v3` - Slow V3 실행
- `POST /api/batch/fast` - Fast 실행

**Case Study 2: 비동기 처리**
- `POST /api/cancellation/sync` - 동기 처리 API
- `POST /api/cancellation/async` - 비동기 처리 API
- `GET /api/cancellation/stats` - 통계 조회
- `DELETE /api/cancellation/stats` - 통계 초기화

**Case Study 3: Redis 캐시**
- `GET /api/product/view/db/{id}` - DB 직접 방식
- `GET /api/product/view/redis/{id}` - Redis Write-Back
- `GET /api/product/view/stats` - 통계 조회
- `POST /api/product/view/sync` - 강제 동기화
- `DELETE /api/product/view/stats` - 통계 초기화

## 🚀 빠른 시작

### 🆕 처음부터 시작하기 (Clean Start)

**1. 모든 컨테이너 정리**
```bash
docker compose down -v
./stop-pinpoint.sh  # 옵션 3 선택 (완전 삭제)
```

**2. Pinpoint 설치 (최초 1회만)**
```bash
./install-pinpoint.sh
```
> ⏱️ 약 1분 소요 (다운로드만)

**3. 기본 시스템 시작**
```bash
# Pinpoint + 인프라 + Spring Boot App 시작
./start.sh
```
> ⏱️ 약 5분 소요 (Pinpoint HBase 초기화 포함)

**4. nGrinder 시작 (선택사항)**
```bash
# 부하 테스트가 필요하다면
./start-ngrinder.sh
```
> ⏱️ 약 3-4분 소요 (M4 Mac AMD64 에뮬레이션)

**5. 접속 확인**
```bash
open http://localhost:8081              # 메인 홈
open http://localhost:8081/batch-dashboard     # 배치 비교
open http://localhost:8081/async-dashboard     # 비동기 비교
open http://localhost:8081/cache-dashboard     # 캐시 비교
open http://localhost:8079              # Pinpoint (3-5분 후)
open http://localhost:8080              # nGrinder (admin/admin)
```

**6. 종료**
```bash
./stop.sh              # 기본 시스템 종료
./stop-ngrinder.sh     # nGrinder 종료 (선택)
./stop-pinpoint.sh     # Pinpoint 종료 (선택)
```

---

### 방법 1: start.sh (권장 ⭐)

**기본 시스템을 시작**합니다:

```bash
./start.sh              # Pinpoint + 인프라 + App (nGrinder 제외)
./start-ngrinder.sh     # nGrinder (필요 시)
./stop.sh               # 종료
```

**시작되는 서비스 (start.sh):**
- ✅ Pinpoint (Zookeeper, HBase, Collector, Web)
- ✅ MySQL, Redis, RabbitMQ
- ✅ Spring Boot App

**별도 시작 (start-ngrinder.sh):**
- ✅ nGrinder Controller, Agent

---

### 방법 2: Docker Compose (부분 시작)

**Pinpoint 없이 빠르게 시작**합니다:

```bash
docker-compose up -d    # Pinpoint 제외
docker-compose down     # 종료
```

---

### 방법 3: 개발 모드 (선택적 시작)

**필요한 서비스만 선택적으로 시작**합니다:

```bash
# 인프라만 시작
docker-compose up -d mysql redis rabbitmq

# 애플리케이션 직접 실행 (개발 모드)
./gradlew bootRun
```

### 2단계: 브라우저 접속
```bash
open http://localhost:8081
```

### 3단계: 대시보드 선택
1. 메인 홈페이지에서 원하는 Case Study 선택
2. 각 대시보드에서 테스트 실행
3. 결과 확인!

## 🔌 REST API 사용 예제

### Case Study 1: 배치 성능 비교

**샘플 데이터 생성 (10,000건)**
```bash
curl -X POST "http://localhost:8081/api/batch/sample-data?count=10000"
```

**배치 성능 비교 실행 (4가지 방식)**
```bash
curl -X POST "http://localhost:8081/api/batch/compare" | jq
```

**개별 배치 실행**
```bash
# Slow V1 - 파일 전체 메모리 로드 + 단일 INSERT
curl -X POST "http://localhost:8081/api/batch/slow-v1" | jq

# Slow V2 - Auto-commit (가장 느림)
curl -X POST "http://localhost:8081/api/batch/slow-v2" | jq

# Slow V3 - JPA saveAll() + IDENTITY
curl -X POST "http://localhost:8081/api/batch/slow-v3" | jq

# Fast - Streaming + JDBC Batch INSERT
curl -X POST "http://localhost:8081/api/batch/fast" | jq
```

### Case Study 2: 비동기 처리 비교

**동기 처리 (느림)**
```bash
curl -X POST "http://localhost:8081/api/cancellation/sync" \
  -H "Content-Type: application/json" \
  -d '{"memberId":"M001","reason":"서비스 불만족"}' | jq
```

**비동기 처리 (빠름)**
```bash
curl -X POST "http://localhost:8081/api/cancellation/async" \
  -H "Content-Type: application/json" \
  -d '{"memberId":"M002","reason":"이사"}' | jq
```

**통계 조회**
```bash
curl "http://localhost:8081/api/cancellation/stats" | jq
```

**통계 초기화**
```bash
curl -X DELETE "http://localhost:8081/api/cancellation/stats"
```

**RabbitMQ 대기 메시지 수**
```bash
curl "http://localhost:8081/api/cancellation/queue/count" | jq
```

### Case Study 3: Redis 캐시 비교

**테스트 상품 생성 (최초 1회)**
```bash
curl -X POST "http://localhost:8081/api/product/view/create-test-product" | jq
```

**DB 직접 방식 (Row Lock 발생)**
```bash
curl "http://localhost:8081/api/product/view/db/1" | jq
```

**Redis Write-Back (Lock 없음)**
```bash
curl "http://localhost:8081/api/product/view/redis/1" | jq
```

**통계 조회**
```bash
curl "http://localhost:8081/api/product/view/stats" | jq
```

**강제 동기화 (Redis → DB)**
```bash
curl -X POST "http://localhost:8081/api/product/view/sync" | jq
```

**통계 초기화**
```bash
curl -X DELETE "http://localhost:8081/api/product/view/stats"
```

## ⚙️ 포트 설정

포트는 `src/main/resources/application.yml` 파일에서 설정됩니다:

```yaml
server:
  port: 8081
```

### 포트 변경이 필요한 경우

1. `application.yml` 파일 수정:
```yaml
server:
  port: 원하는포트번호
```

2. 애플리케이션 재시작:
```bash
./gradlew bootRun
```

## 🎓 교육 시나리오

### 시나리오 1: 배치 성능 개선 (Case Study 1)

**프로젝터 시연**
```bash
# 1. 전체 시스템 시작
./start.sh

# 2. 배치 대시보드 열기
open http://localhost:8081/batch-dashboard

# 3. 샘플 데이터 생성 (10,000건)
# 웹 UI에서 "샘플 CSV 생성" 클릭

# 4. 배치 성능 비교 실행
# "배치 성능 비교 실행" 버튼 클릭

# 5. 결과 비교
# - Slow V1: 메모리 사용량 높음
# - Slow V2: 가장 느림 (Auto-commit)
# - Slow V3: JPA IDENTITY 전략
# - Fast: 478배 빠름!
```

**교육 포인트:**
- 파일 전체 로드 vs 스트리밍 읽기
- Auto-commit의 성능 영향
- JDBC Batch INSERT의 중요성
- `rewriteBatchedStatements=true` 옵션

### 시나리오 2: 비동기 처리 (Case Study 2)

**프로젝터 시연**
```bash
# 1. 비동기 대시보드 열기
open http://localhost:8081/async-dashboard

# 2. 동기 방식 호출 (느림)
# "동기 처리 호출" 버튼 클릭 → 1,000ms+ 응답

# 3. 비동기 방식 호출 (빠름)
# "비동기 처리 호출" 버튼 클릭 → 10ms 이하 응답

# 4. RabbitMQ 확인
open http://localhost:15672  # perfuser/perfpass
# Queues 탭에서 메시지 처리 확인
```

**nGrinder 부하 테스트:**
```bash
# nGrinder 시작
./start-ngrinder.sh

# nGrinder 접속
open http://localhost:8080  # admin/admin

# 스크립트 등록: CancellationSyncTest.groovy
# 스크립트 등록: CancellationAsyncTest.groovy
# 각각 50 VUser, 3분 테스트
# 결과 비교: TPS 10배, 응답시간 100배 차이
```

**교육 포인트:**
- 동기 vs 비동기 응답시간 차이
- RabbitMQ 메시지 큐 활용
- 외부 API 타임아웃 대응

### 시나리오 3: Redis Write-Back (Case Study 3)

**프로젝터 시연**
```bash
# 1. 캐시 대시보드 열기
open http://localhost:8081/cache-dashboard

# 2. 테스트 상품 생성
# "📦 테스트 상품 생성" 버튼 클릭

# 3. DB 직접 방식 호출
# "❌ DB 직접 방식 호출" 버튼 여러 번 클릭
# → 단일 요청: 5~10ms

# 4. Redis Write-Back 호출
# "✅ Redis Write-Back 호출" 버튼 여러 번 클릭
# → 단일 요청: 5~10ms (비슷함)

# 5. nGrinder 부하 테스트로 차이 확인
```

**nGrinder 부하 테스트:**
```bash
# 스크립트 등록: ProductViewDbTest.groovy
# 100 VUser, 3분 테스트
# 결과: 500~1,000ms (Row Lock 경합)

# 스크립트 등록: ProductViewRedisTest.groovy
# 100 VUser, 3분 테스트
# 결과: 5~10ms (Lock 없음, 100배 빠름!)
```

**교육 포인트:**
- Row Lock 경합 문제
- Redis Write-Back 패턴
- 스케줄러 배치 동기화 (1분 주기)
- 단일 요청 vs 부하 테스트 차이

### 시나리오 4: 학생 실습

```bash
# 인프라만 시작 (학생용)
docker-compose up -d mysql redis rabbitmq

# 학생들이 각자 실행
./gradlew bootRun

# 각 대시보드에서 실습
open http://localhost:8081/batch-dashboard
open http://localhost:8081/async-dashboard
open http://localhost:8081/cache-dashboard

# 과제:
# - 각 Case Study 결과 스크린샷 제출
# - 왜 성능 차이가 나는지 보고서 작성
```

## 📊 예상 성능 개선율

| Case Study | Before | After | 개선율 | 속도 향상 |
|-----------|--------|-------|--------|-----------|
| **배치 성능** | 2,389초 | 5초 | 99.8% | 478배 |
| **비동기 처리** | 1,500ms | 10ms | 99.3% | 150배 |
| **Redis 캐시** | 500~1,000ms | 5~10ms | 99% | 100배 |

## 🛠️ 문제 해결

### 포트 충돌
```
Error: Address already in use: bind
```
→ 다른 애플리케이션이 8081 포트를 사용 중입니다.
→ `application.properties`에서 다른 포트로 변경하세요.

### 애플리케이션 실행 안됨
```bash
# Gradle 빌드 확인
./gradlew clean build

# 포트 확인
lsof -i :8081

# 강제 종료 후 재시작
pkill -f performance
./gradlew bootRun
```

### 브라우저 접속 안됨
1. 애플리케이션이 실행 중인지 확인
2. 포트 번호가 맞는지 확인 (8081)
3. Health Check: `curl http://localhost:8081/actuator/health`

### 대시보드가 안 보임
```bash
# 템플릿 파일 확인
ls src/main/resources/templates/

# 있어야 할 파일:
# - index.html
# - batch-dashboard.html
# - async-dashboard.html
# - cache-dashboard.html

# Docker 이미지 재빌드
docker-compose build --no-cache app
docker-compose up -d app
```

### API 호출 시 404 에러
```bash
# 엔드포인트 확인
curl http://localhost:8081/actuator/mappings | jq

# 또는 로그에서 확인
docker logs perf-app 2>&1 | grep "Mapped"
```


## 🎉 시작하기

가장 쉬운 방법:

```bash
./start.sh
open http://localhost:8081
```

개발 모드:

```bash
./gradlew bootRun
open http://localhost:8081
```

**즐거운 학습 되세요! 🚀**
