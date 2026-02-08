# Pinpoint 관리 스크립트 가이드

Pinpoint 설치와 실행을 분리하여 더 유연하게 관리할 수 있도록 3개의 스크립트를 제공합니다.

## 📜 스크립트 개요

| 스크립트 | 용도 | 실행 시기 | 소요 시간 |
|---------|------|----------|----------|
| **`./install-pinpoint.sh`** | Pinpoint 설치 (저장소 클론, 버전 설정) | 최초 1회만 | ~1분 |
| **`./start-pinpoint.sh`** | Pinpoint 시작 (필수 구성만) | 필요할 때마다 | ~1분 |
| **`./stop-pinpoint.sh`** | Pinpoint 종료 (옵션 선택) | 종료 시 | 즉시 |

---

## 1️⃣ install-pinpoint.sh - Pinpoint 설치

### 🎯 기능

- Pinpoint 공식 저장소 클론
- 2.5.4 버전 체크아웃 (M4 Mac 호환)
- 포트 변경 (8080 → 8079, nGrinder 충돌 방지)
- **컨테이너는 시작하지 않음** (설치만 수행)

### 📝 사용법

```bash
./install-pinpoint.sh
```

### 💡 특징

- 기존 디렉토리가 있으면 삭제 여부 확인
- 설치 위치: `/Users/1004359/IdeaProjects/pinpoint-docker-official`
- 설치 후 다음 단계 안내

---

## 2️⃣ start-pinpoint.sh - Pinpoint 시작

### 🎯 기능

- Pinpoint **필수 구성만** 시작
- MySQL, Batch, Flink 제외
- 자동으로 불필요한 서비스 중지

### ✅ 시작되는 서비스

```
✅ Zookeeper (zoo1, zoo2, zoo3) - 분산 코디네이션
✅ HBase - 데이터 저장소 (16010 포트)
✅ Collector - 데이터 수집 (9991-9996 포트)
✅ Web - 모니터링 UI (8079 포트)
✅ Agent - 샘플 앱 모니터링
✅ QuickStart - 샘플 앱 (8085 포트)
```

### ❌ 제외되는 서비스

```
❌ MySQL - 알람 기능용 (3306 포트 충돌 방지)
❌ Batch - 알람 발송용
❌ Flink - Application Inspector용
```

### 📝 사용법

```bash
./start-pinpoint.sh
```

### 📍 접속 URL

```bash
# Pinpoint Web UI
http://localhost:8079

# HBase Master UI
http://localhost:16010

# QuickStart 샘플 앱
http://localhost:8085
```

### ⏳ 초기화 시간

- **HBase 초기화**: 3-5분 소요
- **데이터 표시**: 트래픽 발생 후 1-2분

### 🔥 트래픽 생성 예시

Pinpoint에 데이터를 표시하려면 트래픽이 필요합니다:

```bash
# MySQL 사용 API
curl http://localhost:8081/api/products

# Redis 캐시 사용 API
curl http://localhost:8081/api/products/1

# RabbitMQ 사용 API
curl -X POST http://localhost:8081/api/messages \
  -H "Content-Type: application/json" \
  -d '{"type":"test","data":"hello"}'
```

---

## 3️⃣ stop-pinpoint.sh - Pinpoint 종료

### 🎯 기능

- 종료 옵션을 선택하여 Pinpoint를 안전하게 종료

### 📝 사용법

```bash
./stop-pinpoint.sh
```

### 🎨 종료 옵션

스크립트 실행 시 3가지 옵션 중 선택:

#### 1️⃣ 컨테이너만 중지 (데이터 보존)

```
- 컨테이너: 중지
- 볼륨(데이터): 보존
- 재시작: ./start-pinpoint.sh (빠름)
```

#### 2️⃣ 컨테이너 삭제 (데이터 보존)

```
- 컨테이너: 삭제
- 볼륨(데이터): 보존
- 재시작: ./start-pinpoint.sh (중간)
```

#### 3️⃣ 완전 삭제 (데이터 포함)

```
- 컨테이너: 삭제
- 볼륨(데이터): 삭제
- 재시작: ./install-pinpoint.sh 후 ./start-pinpoint.sh (느림)
```

---

## 🚀 전체 시스템 시작 (start.sh)

`start.sh`는 Pinpoint를 포함한 **전체 시스템**을 시작합니다:

```bash
./start.sh
```

**시작 순서:**
1. Pinpoint (start-pinpoint.sh 호출)
2. MySQL, Redis, RabbitMQ
3. Spring Boot App
4. nGrinder

---

## 📊 사용 시나리오

### 🆕 처음 시작 (Clean Start)

```bash
# 1. 모든 컨테이너 정리
docker compose down -v
./stop-pinpoint.sh  # 옵션 3 선택

# 2. Pinpoint 설치 (최초 1회)
./install-pinpoint.sh

# 3. 전체 시스템 시작
./start.sh
```

### 🔄 재시작 (이미 설치됨)

```bash
# Pinpoint만 재시작
./start-pinpoint.sh

# 또는 전체 시스템 재시작
./start.sh
```

### 🛑 종료

```bash
# 전체 시스템 종료
./stop.sh

# Pinpoint만 종료 (옵션 선택)
./stop-pinpoint.sh
```

### 🧪 Pinpoint만 사용

```bash
# Pinpoint만 시작
./start-pinpoint.sh

# Pinpoint만 종료
./stop-pinpoint.sh
```

---

## 🔧 트러블슈팅

### ❌ 3306 포트 충돌

**문제:** Pinpoint MySQL이 3306 포트 사용

**해결:**
```bash
cd /Users/1004359/IdeaProjects/pinpoint-docker-official
docker compose stop pinpoint-mysql
```

### ❌ Pinpoint Web에 데이터가 안 보임

**원인:** 트래픽이 발생하지 않음

**해결:**
```bash
# 트래픽 생성
curl http://localhost:8081/api/products
curl http://localhost:8081/api/products/1

# 1-2분 대기 후 http://localhost:8079 새로고침
```

### ❌ HBase 초기화 중

**증상:** Pinpoint Web이 로딩 중

**해결:**
```bash
# HBase 로그 확인
docker logs -f pinpoint-hbase

# 3-5분 대기 (정상)
```

---

## 📌 핵심 포인트

### ✅ 장점

1. **설치와 실행 분리**: 설치는 1회만, 실행은 필요할 때마다
2. **불필요한 서비스 제외**: MySQL, Batch, Flink 자동 제외
3. **포트 충돌 방지**: Pinpoint MySQL 중지로 3306 포트 확보
4. **선택적 종료**: 데이터 보존/삭제 선택 가능

### 💡 권장 사항

- **처음 사용:** `./install-pinpoint.sh` → `./start.sh`
- **일상 사용:** `./start.sh` (전체 시스템)
- **개발 모드:** Pinpoint만 별도로 `./start-pinpoint.sh`

---

## 📂 관련 파일

```
performance/
├── install-pinpoint.sh        # Pinpoint 설치
├── start-pinpoint.sh          # Pinpoint 시작
├── stop-pinpoint.sh           # Pinpoint 종료
├── start.sh                   # 전체 시스템 시작 (Pinpoint 포함)
├── stop.sh                    # 전체 시스템 종료
└── README.md                  # 전체 문서
```

---

## 🔗 접속 URL 요약

| 서비스 | URL | 포트 |
|--------|-----|------|
| Spring Boot App | http://localhost:8081 | 8081 |
| nGrinder | http://localhost:8080 | 8080 |
| **Pinpoint Web** | **http://localhost:8079** | 8079 |
| **HBase Master** | **http://localhost:16010** | 16010 |
| QuickStart | http://localhost:8085 | 8085 |
| RabbitMQ | http://localhost:15672 | 15672 |

