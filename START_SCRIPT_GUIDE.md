# 시작 스크립트 가이드

## 🆕 처음부터 시작하기 (Clean Start)

모든 컨테이너를 정리하고 깨끗하게 시작하는 방법입니다.

### 1️⃣ 전체 정리

```bash
# 현재 프로젝트 컨테이너 및 볼륨 삭제
docker compose down -v

# Pinpoint가 설치되어 있다면 함께 정리
cd ../pinpoint-docker-official 2>/dev/null && docker compose down -v && cd - || true
```

### 2️⃣ Pinpoint 설치 (필수 구성만)

```bash
# Pinpoint 설치 스크립트 실행
./install-pinpoint-official.sh
```

**설치되는 서비스:**
- ✅ Zookeeper (zoo1, zoo2, zoo3)
- ✅ HBase (데이터 저장소)
- ✅ Collector (데이터 수집기)
- ✅ Web (모니터링 UI, 포트 8079)
- ✅ Agent (샘플 앱 모니터링)
- ✅ QuickStart (샘플 앱)

**제외되는 서비스 (선택사항):**
- ❌ MySQL (알람 기능용)
- ❌ Batch (알람 발송용)
- ❌ Flink (Application Inspector용)

**소요 시간:** 3-5분 (HBase 초기화)

### 3️⃣ 전체 시스템 시작 (권장 ⭐)

```bash
# start.sh 하나로 모든 서비스 시작!
./start.sh
```

**자동으로 시작되는 서비스:**
- ✅ Pinpoint (이미 설치되어 있다면 재시작)
- ✅ MySQL (3306)
- ✅ Redis (6379)
- ✅ RabbitMQ (5672, 15672)
- ✅ Spring Boot App (8081)
- ✅ nGrinder Controller (8080)
- ✅ nGrinder Agent

**소요 시간:** 약 2분

### 4️⃣ 접속 확인

```bash
# 성능 테스트 대시보드
open http://localhost:8081

# nGrinder (admin/admin)
open http://localhost:8080

# Pinpoint (3-5분 후 사용 가능)
open http://localhost:8079

# RabbitMQ Management (perfuser/perfpass)
open http://localhost:15672

# HBase Master
open http://localhost:16010
```

### 5️⃣ 전체 종료

```bash
# 한 번에 전체 종료
./stop.sh
```

**데이터까지 완전 삭제:**
```bash
docker compose down -v
cd ../pinpoint-docker-official && docker compose down -v && cd -
```

---

## 📋 스크립트 선택 가이드

Performance Demo System은 **3가지 시작 방식**을 제공합니다.

### 🎯 빠른 비교

| 스크립트 | 용도 | 시작되는 서비스 | 주요 포트 | 시작 시간 | 메모리 사용량 |
|---------|------|----------------|-----------|-----------|--------------|
| **`./start.sh`** | 🔥 전체 시스템 (권장) | MySQL, Redis, RabbitMQ, Spring Boot, nGrinder, Pinpoint | 8079, 8080, 8081 | ~5분 | ~6GB |
| **`docker-compose up -d`** | 📚 부분 시작 (Pinpoint 제외) | MySQL, Redis, RabbitMQ, Spring Boot, nGrinder | 8080, 8081 | ~2분 | ~4GB |
| **Manual Start** | 🛠️ 개발 모드 | 필요한 것만 선택적으로 시작 | 선택 가능 | 다양 | 다양 |

---

## 1️⃣ start.sh - 전체 시스템 (권장)

### 🎓 이런 경우에 사용

- ✅ **전체 기능 체험 (APM 모니터링 포함)**
- ✅ **Effective Java 성능 최적화 교육**
- ✅ **부하 테스트 + 분산 트레이싱**
- ✅ **실전과 유사한 완전한 환경**

### 시작 서비스

```
✅ MySQL (3306)              - 데이터베이스
✅ Redis (6379)              - 캐시
✅ RabbitMQ (5672, 15672)    - 메시지 큐
✅ Spring Boot App (8081)    - 웹 애플리케이션
✅ nGrinder Controller (8080) - 부하 테스트
✅ nGrinder Agent            - 부하 생성
✅ Pinpoint Web (8079)       - APM 대시보드
✅ Pinpoint Collector        - 데이터 수집
✅ HBase (16010)             - 데이터 저장
```

### 사용법

```bash
# 시작
./start.sh

# 접속
open http://localhost:8081  # 성능 테스트 대시보드
open http://localhost:8080  # nGrinder
open http://localhost:8079  # Pinpoint

# 중지
./stop.sh
```

### 특징

- 🔥 **완전한 환경**: 모든 기능 사용 가능
- ⏱️ **긴 시작 시간**: 약 5분 (Pinpoint HBase 초기화)
- 💾 **많은 메모리**: 약 6GB
- ✅ **프로덕션 유사**: 실전과 가장 비슷한 환경

---

## 2️⃣ docker-compose up -d - 부분 시스템

### 🔥 이런 경우에 사용

- ✅ **Pinpoint 없이 빠르게 시작**
- ✅ **nGrinder 부하 테스트만 필요**
- ✅ **성능 테스트 웹 대시보드 사용**
- ✅ **메모리 절약**

### 시작 서비스

```
✅ MySQL (3306)
✅ Redis (6379)
✅ RabbitMQ (5672, 15672)
✅ Spring Boot App (8081)
✅ nGrinder Controller (8080)
✅ nGrinder Agent
```

### 사용법

```bash
# 시작
docker-compose up -d

# 접속
open http://localhost:8081  # Spring Boot App
open http://localhost:8080  # nGrinder (admin/admin)

# 로그 확인
docker-compose logs -f app

# 중지
docker-compose down

# 완전 삭제 (데이터 포함)
docker-compose down -v
```

### 특징

- ⚡ **빠른 시작**: 약 2분
- 💾 **많은 메모리**: 약 4GB
- ⚠️ **에뮬레이션**: nGrinder는 AMD64 이미지 (Rosetta 2)

---

## 3️⃣ start-pinpoint.sh - APM 모니터링

### 🔍 이런 경우에 사용

- ✅ **분산 트레이싱 분석**
- ✅ **서비스 맵 시각화**
- ✅ **JVM 모니터링**
- ✅ **응답 시간 분석**
- ✅ **고급 성능 튜닝**

### 시작 서비스 (별도 디렉토리)

```
✅ Pinpoint Web (8079)       - APM 대시보드
✅ Pinpoint Collector        - 데이터 수집기
✅ HBase Master (16010)      - 데이터 저장소
```

### 사용법

```bash
# Pinpoint 설치 (최초 1회)
git clone https://github.com/pinpoint-apm/pinpoint-docker.git pinpoint-docker-official
cd pinpoint-docker-official
git checkout 2.5.4

# 환경 설정
sed -i '' 's/WEB_SERVER_PORT=8080/WEB_SERVER_PORT=8079/g' .env

# 시작 (HBase 초기화에 3-5분 소요)
docker compose up -d

# 접속
open http://localhost:8079

# 중지
docker compose down
```

### 특징

- 🔍 **강력한 모니터링**: 실시간 분산 트레이싱
- ⏱️ **매우 긴 시작 시간**: 5-8분 (HBase 초기화)
- 💾 **많은 메모리**: 약 3GB
- ⚠️ **별도 관리**: 다른 서비스와 독립적
- ⚠️ **M4 Mac 주의**: 2.5.4 버전 필수 (ARM64 호환)

---

## 🎯 상황별 추천

### 일반적인 교육 세션

```bash
./start.sh              # 가볍고 빠르게 시작
open http://localhost:8081
# 교육 진행...
./stop.sh               # 깔끔하게 종료
```

**이유**: 
- 빠른 시작/종료
- 적은 리소스
- 안정적인 동작

---

### 부하 테스트 포함 교육

```bash
docker-compose up -d    # 전체 시스템 시작
open http://localhost:8081  # 앱 접속
open http://localhost:8080  # nGrinder 접속
# 부하 테스트 실행...
docker-compose down     # 종료
```

**이유**:
- nGrinder로 실제 부하 생성
- 성능 한계 확인
- TPS, 응답시간 측정

---

### APM 고급 교육

```bash
# 1단계: Pinpoint 시작 (별도 터미널)
cd ../pinpoint-docker-official
docker compose up -d

# 2단계: 애플리케이션 시작
cd ../performance
./start.sh

# 3단계: 트래픽 생성
curl http://localhost:8081/api/products

# 4단계: Pinpoint에서 확인
open http://localhost:8079
```

**이유**:
- 서비스 맵 시각화
- 분산 트레이싱 분석
- JVM 메트릭 확인

---

## 🛑 종료 방법

### start.sh로 시작한 경우

```bash
./stop.sh
```

### docker-compose로 시작한 경우

```bash
# 서비스만 중지 (데이터 보존)
docker-compose down

# 데이터까지 완전 삭제
docker-compose down -v
```

### Pinpoint를 시작한 경우

```bash
cd ../pinpoint-docker-official
docker compose down
```

---

## 📊 포트 사용 현황

| 포트 | 서비스 | 접속 방법 | 필요 시점 |
|------|--------|-----------|-----------|
| **8081** | Spring Boot App | http://localhost:8081 | 항상 |
| **8080** | nGrinder | http://localhost:8080 (admin/admin) | 부하 테스트 시 |
| **8079** | Pinpoint | http://localhost:8079 | APM 분석 시 |
| 3306 | MySQL | - | 항상 |
| 6379 | Redis | - | 항상 |
| 5672 | RabbitMQ | - | 항상 |
| 15672 | RabbitMQ UI | http://localhost:15672 (perfuser/perfpass) | 메시지 큐 확인 시 |
| 16010 | HBase Master UI | http://localhost:16010 | Pinpoint 사용 시 |

---

## ⚠️ 주의사항

### M4 Mac (Apple Silicon)

1. **nGrinder**: AMD64 이미지 → Rosetta 2 에뮬레이션 → 느림
2. **Pinpoint**: 반드시 2.5.4 버전 사용 (ARM64 호환)
3. **Docker 메모리**: 최소 8GB 할당 권장

### 포트 충돌

- **8080**: nGrinder가 사용 → Spring Boot는 8081 사용
- **8079**: Pinpoint가 사용 → 충돌 방지

### 시작 순서

1. **인프라 먼저** (MySQL, Redis, RabbitMQ)
2. **애플리케이션** (Spring Boot)
3. **부하 테스트 도구** (nGrinder) - 선택
4. **모니터링 도구** (Pinpoint) - 선택

---

## 🚀 빠른 참조

```bash
# 기본 교육 - 가장 일반적
./start.sh && open http://localhost:8081

# 부하 테스트 포함
docker-compose up -d

# 전체 종료
./stop.sh
docker-compose down

# 완전 초기화
docker-compose down -v
docker volume prune -f
```

---

## 💡 FAQ

**Q: 어떤 스크립트를 사용해야 하나요?**
A: 대부분의 경우 `./start.sh`로 충분합니다. nGrinder가 필요할 때만 `docker-compose up -d`를 사용하세요.

**Q: Pinpoint는 언제 사용하나요?**
A: 분산 트레이싱이나 APM 분석이 필요한 고급 교육에서만 사용합니다. 일반 성능 교육에는 불필요합니다.

**Q: 왜 Pinpoint가 별도로 분리되어 있나요?**
A: 리소스를 많이 사용하고 시작 시간이 오래 걸려서 필요할 때만 선택적으로 사용하도록 분리했습니다.

**Q: M4 Mac에서 느린 이유는?**
A: nGrinder와 Pinpoint가 AMD64 이미지라 Rosetta 2로 에뮬레이션됩니다. 하지만 교육용으로는 충분합니다.

**Q: 데이터를 유지하고 싶어요**
A: `docker-compose down`만 사용하세요. `-v` 옵션을 붙이면 데이터까지 삭제됩니다.

