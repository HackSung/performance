# 배치 성능 비교 데모 가이드

## 📋 개요

교육생들에게 배치 성능 개선의 중요성을 보여주기 위한 데모 시스템입니다.
4가지 배치 시나리오를 통해 실무에서 자주 발생하는 성능 문제와 해결책을 비교합니다.

---

## 🎯 배치 시나리오

| 시나리오 | 문제점 | 예상 결과 |
|---------|--------|----------|
| **Slow V1** | 파일 전체 메모리 로드 + 단일 INSERT | 느림 + 메모리 급증 |
| **Slow V2** | 건별 트랜잭션 (Auto-commit) | 매우 느림 (트랜잭션 오버헤드) |
| **Slow V3** | JPA saveAll() + IDENTITY 전략 | 느림 (Batch INSERT 불가) |
| **Fast** | 스트리밍 + JDBC Batch INSERT | 빠름 + 메모리 안정 |

---

## 🚀 사용 방법

### 1. 애플리케이션 시작

```bash
# Docker로 MySQL, Redis, RabbitMQ 시작
docker-compose up -d

# 애플리케이션 시작
./gradlew bootRun
```

### 2. 대시보드 접속

- **홈 화면**: http://localhost:8082
- **배치 대시보드**: http://localhost:8082/batch-dashboard

### 3. 배치 실행 순서

1. **샘플 데이터 생성** (10만건 CSV 파일 생성)
2. **개별 배치 실행** 또는 **전체 비교 실행**
3. **결과 차트 및 테이블 확인**

---

## 📊 API 엔드포인트

### 데이터 관리

| Method | Endpoint | 설명 |
|--------|----------|------|
| POST | `/api/batch/generate-data?count=100000` | 샘플 데이터 생성 |
| GET | `/api/batch/data-status` | 데이터 파일 및 DB 상태 확인 |
| DELETE | `/api/batch/clear-data` | Products 테이블 초기화 |

### 배치 실행

| Method | Endpoint | 설명 |
|--------|----------|------|
| POST | `/api/batch/slow-v1` | Slow V1 배치 실행 |
| POST | `/api/batch/slow-v2` | Slow V2 배치 실행 |
| POST | `/api/batch/slow-v3` | Slow V3 배치 실행 |
| POST | `/api/batch/fast` | Fast 배치 실행 |
| POST | `/api/batch/run-all` | 4가지 배치 순차 실행 |

### 결과 조회

| Method | Endpoint | 설명 |
|--------|----------|------|
| GET | `/api/batch/results` | 배치 결과 조회 |
| DELETE | `/api/batch/results` | 배치 결과 초기화 |

---

## ⚠️ 실무 실수 케이스 설명

### 1. Slow V1: 파일 전체 메모리 로드 + 단일 INSERT

```java
// ❌ 잘못된 예
List<String> allLines = Files.readAllLines(path);  // 전체 메모리 로드
for (Product product : products) {
    productRepository.save(product);  // 건별 INSERT
}
```

**문제점:**
- 대용량 파일 시 `OutOfMemoryError` 발생 위험
- N번의 DB 왕복으로 네트워크 오버헤드

---

### 2. Slow V2: 건별 트랜잭션

```java
// ❌ 잘못된 예
for (Product product : products) {
    transactionTemplate.execute(status -> {
        productRepository.save(product);  // 매번 새 트랜잭션!
        return null;
    });
}
```

**문제점:**
- 트랜잭션 시작/종료 비용이 INSERT보다 큼
- 실무에서 `@Transactional(propagation = REQUIRES_NEW)` 오용 시 발생

---

### 3. Slow V3: JPA saveAll() + IDENTITY 전략

```java
// ❌ 착각하기 쉬운 예
productRepository.saveAll(products);  // Batch 처리될 것 같지만...
```

**문제점:**
- `@GeneratedValue(strategy = GenerationType.IDENTITY)` 사용 시 Batch INSERT 불가
- INSERT 후 생성된 ID를 반환받아야 하므로 개별 INSERT 강제
- 많은 개발자가 `saveAll()`을 쓰면 자동으로 Batch 된다고 오해

**해결책:**
- `SEQUENCE` 또는 `TABLE` 전략 사용
- 또는 JDBC Batch INSERT 직접 사용

---

### 4. Fast: 스트리밍 + JDBC Batch INSERT

```java
// ✅ 올바른 예
try (BufferedReader reader = Files.newBufferedReader(path)) {
    // 스트리밍으로 읽기 - 메모리 효율적
    while ((line = reader.readLine()) != null) {
        chunk.add(parseLine(line));
        if (chunk.size() >= CHUNK_SIZE) {
            jdbcTemplate.batchUpdate(INSERT_SQL, chunk, CHUNK_SIZE, ...);
            chunk.clear();
        }
    }
}
```

**개선 포인트:**
- `BufferedReader`로 스트리밍 읽기 → 메모리 효율
- `JdbcTemplate.batchUpdate()`로 Batch INSERT
- 청크 단위 트랜잭션 → 실패 시 해당 청크만 롤백

---

## 🔧 설정 최적화

### application.properties

```properties
# MySQL JDBC URL에 rewriteBatchedStatements=true 추가 (필수!)
spring.datasource.url=jdbc:mysql://localhost:3306/performance?rewriteBatchedStatements=true

# JPA Batch 설정
spring.jpa.properties.hibernate.jdbc.batch_size=1000
spring.jpa.properties.hibernate.order_inserts=true
spring.jpa.properties.hibernate.order_updates=true
```

### 주의사항

- `rewriteBatchedStatements=true` 없으면 MySQL에서 실제 Batch 효과 없음
- `hibernate.jdbc.batch_size`는 청크 사이즈와 맞추는 것이 좋음

---

## 📈 예상 성능 비교

| 시나리오 | 10만건 예상 시간 | Fast 대비 |
|---------|----------------|----------|
| **Fast** | ~5초 | 1x (기준) |
| **Slow V3** | ~30초 | 6x |
| **Slow V1** | ~60초 | 12x |
| **Slow V2** | ~120초 | 24x |

*실제 결과는 하드웨어 환경에 따라 다를 수 있습니다.

---

## 📁 프로젝트 구조

```
src/main/java/com/skplanet/performance/
├── batch/
│   ├── dto/
│   │   └── BatchResultDto.java          # 배치 결과 DTO
│   ├── service/
│   │   ├── SlowBatchV1Service.java      # 메모리 로드 + 단일 INSERT
│   │   ├── SlowBatchV2Service.java      # 건별 트랜잭션
│   │   ├── SlowBatchV3Service.java      # JPA saveAll + IDENTITY
│   │   └── FastBatchService.java        # 스트리밍 + JDBC Batch
│   └── util/
│       ├── ProductDataGenerator.java    # 샘플 데이터 생성기
│       └── MemoryMonitor.java           # 메모리 모니터링
├── controller/
│   ├── BatchController.java             # 배치 REST API
│   └── BatchDashboardController.java    # 대시보드 페이지
src/main/resources/templates/
└── batch-dashboard.html                 # 배치 대시보드 UI
```

---

## 🎓 교육 포인트

1. **파일 처리**: 대용량 파일은 반드시 스트리밍으로 처리
2. **트랜잭션 범위**: 적절한 청크 단위로 트랜잭션 설계
3. **JPA 한계 이해**: IDENTITY 전략의 Batch INSERT 불가 문제
4. **JDBC 활용**: 대량 데이터는 JPA 대신 JDBC Batch 사용 권장
5. **설정의 중요성**: `rewriteBatchedStatements=true` 등 드라이버 설정

