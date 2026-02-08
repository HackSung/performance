# 📡 Docker 네트워크 - perf-app IP 주소 정보

## ✅ perf-app IP 주소

### Docker 네트워크별 IP

```
performance_perf-network: 172.19.0.5  ← nGrinder에서 사용
pinpoint 네트워크:        172.24.0.6
```

### 확인 명령어

```bash
# IP 주소 확인
docker inspect perf-app | grep -E "IPAddress" -A 2

# 네트워크별 IP 확인
docker inspect perf-app --format='{{range .NetworkSettings.Networks}}{{.IPAddress}}{{end}}'
```

---

## 📝 nGrinder 스크립트 IP 업데이트 완료

### 업데이트된 스크립트

모든 스크립트가 **172.19.0.5** 를 사용하도록 업데이트됨:

```groovy
✅ CancellationAsyncTest.groovy
✅ CancellationSyncTest.groovy
✅ ProductViewCompareTest.groovy
✅ ProductViewDbTest.groovy
✅ ProductViewRedisTest.groovy
```

### 호스트명 사용 스크립트 (권장)

다음 스크립트는 호스트명(`perf-app`)을 사용 (더 안정적):

```groovy
✅ ProductInsertSimpleTest.groovy
✅ ProductInsertTest.groovy
✅ ProductMixedScenarioTest.groovy
```

**설정:**
```groovy
public static String baseUrl = "http://perf-app:8081"
// public static String baseUrl = "http://172.19.0.5:8081"  // IP 주소 백업
```

---

## 🌐 Docker 네트워크 구성

### performance_perf-network (172.19.0.0/16)

| 컨테이너 | IP 주소 | 호스트명 |
|---------|---------|---------|
| perf-app | **172.19.0.5** | perf-app, app |
| perf-mysql | 172.19.0.2 | mysql |
| perf-redis | 172.19.0.3 | redis |
| perf-rabbitmq | 172.19.0.4 | rabbitmq |
| perf-ngrinder-controller | 172.19.0.6 | ngrinder-controller |
| perf-ngrinder-agent | 172.19.0.7 | ngrinder-agent |

### 네트워크 정보 확인

```bash
# 네트워크 상세 정보
docker network inspect performance_perf-network

# 네트워크 내 모든 컨테이너 IP 확인
docker network inspect performance_perf-network | grep -E "Name|IPv4Address"
```

---

## 🔧 nGrinder 테스트 설정

### 스크립트에서 사용할 URL

#### 방법 1: 호스트명 사용 (권장) ⭐

```groovy
public static String baseUrl = "http://perf-app:8081"
```

**장점:**
- IP 변경에 영향 없음
- Docker DNS가 자동 해석
- 더 안정적

**단점:**
- DNS 해석 실패 시 오류 (매우 드뭄)

#### 방법 2: IP 주소 사용

```groovy
public static String baseUrl = "http://172.19.0.5:8081"
```

**장점:**
- DNS 해석 불필요
- 약간 더 빠름 (수 ms)

**단점:**
- IP 변경 시 스크립트 수정 필요
- 컨테이너 재생성 시 IP 변경 가능

---

## ⚠️ IP 주소 변경 시

Docker 컨테이너를 재생성하면 IP가 변경될 수 있습니다.

### IP 재확인 방법

```bash
# perf-app IP 확인
docker inspect perf-app | grep "IPAddress" | grep "172.19"

# 또는
docker inspect perf-app --format='{{range .NetworkSettings.Networks}}{{.IPAddress}}{{end}}'
```

### IP 변경 시 스크립트 업데이트

```bash
cd /Users/1004359/IdeaProjects/performance/ngrinder-scripts

# 일괄 변경 (예: 172.19.0.5 → 172.19.0.10)
sed -i '' 's/172\.19\.0\.5/172.19.0.10/g' *.groovy
```

---

## 💡 권장 사항

### 호스트명 사용 (Best Practice)

스크립트에서는 **호스트명(`perf-app`)**을 사용하는 것을 권장합니다:

```groovy
// 권장 ⭐
public static String baseUrl = "http://perf-app:8081"

// IP 주소는 주석으로 백업
// public static String baseUrl = "http://172.19.0.5:8081"
```

**이유:**
- Docker compose에서 설정한 서비스명 사용
- IP 변경에 영향 없음
- Docker의 내장 DNS가 자동 해석
- `docker-compose.yaml`에 정의된 대로 안정적

### docker-compose.yaml 설정

```yaml
app:
  container_name: perf-app
  networks:
    perf-network:
      aliases:
        - app
        - perf-app  # 이 호스트명으로 접근 가능
```

---

## 🚀 테스트 준비 완료

### 현재 상태

```
✅ perf-app IP: 172.19.0.5
✅ 모든 nGrinder 스크립트 IP 업데이트 완료
✅ 호스트명(perf-app) 사용 스크립트 준비됨
✅ 네트워크: performance_perf-network
```

### 다음 단계

1. **nGrinder 접속**: http://localhost:8080
2. **스크립트 업로드**: ngrinder-scripts 폴더의 .groovy 파일들
3. **테스트 생성**: Performance Test → Create Test
4. **테스트 실행**: Vuser 설정 후 시작

---

## 📊 네트워크 구조

```
┌─────────────────────────────────────────────┐
│ performance_perf-network (172.19.0.0/16)    │
├─────────────────────────────────────────────┤
│                                             │
│  ┌──────────────────────────────────────┐  │
│  │ perf-app (172.19.0.5)                │  │
│  │ - Spring Boot Application            │  │
│  │ - Port: 8081                         │  │
│  │ - Hostname: perf-app, app            │  │
│  └──────────────────────────────────────┘  │
│                   ↑                         │
│                   │ HTTP 요청                │
│                   │                         │
│  ┌──────────────────────────────────────┐  │
│  │ perf-ngrinder-agent (172.19.0.7)     │  │
│  │ - 부하 테스트 실행                     │  │
│  │ - Worker 프로세스                     │  │
│  └──────────────────────────────────────┘  │
│                                             │
│  ┌──────────────────────────────────────┐  │
│  │ perf-mysql (172.19.0.2)              │  │
│  │ perf-redis (172.19.0.3)              │  │
│  │ perf-rabbitmq (172.19.0.4)           │  │
│  └──────────────────────────────────────┘  │
│                                             │
└─────────────────────────────────────────────┘
```

---

**perf-app IP 주소: 172.19.0.5** ✅

**모든 nGrinder 스크립트 IP 업데이트 완료!** 🎉

