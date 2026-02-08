#!/bin/bash
# Performance Demo System - 전체 시스템 시작 스크립트
# MySQL, Redis, RabbitMQ, Spring Boot App, nGrinder, Pinpoint 모두 시작

set -e

echo "🚀 Performance Demo System - 전체 시스템 시작..."
echo ""

cd "$(dirname "$0")"

# 1단계: Pinpoint 시작 (별도 디렉토리)
echo "============================================"
echo "1️⃣  Pinpoint APM 시작"
echo "============================================"
echo ""

PINPOINT_DIR="../pinpoint-docker-official"

if [ -d "$PINPOINT_DIR" ]; then
    echo "📍 Pinpoint 시작 중 (start-pinpoint.sh 실행)..."
    ./start-pinpoint.sh
else
    echo "⚠️  Pinpoint가 설치되어 있지 않습니다: $PINPOINT_DIR"
    echo ""
    echo "🔧 Pinpoint 설치 방법:"
    echo "   ./install-pinpoint.sh"
    echo ""
    echo "   또는 Pinpoint 없이 계속 진행하려면 Enter를 누르세요..."
    read -t 10 -p "" || true
fi

echo ""
echo "⏳ Pinpoint 네트워크 초기화 대기 중..."
sleep 5

# 2단계: 인프라 서비스 시작
echo ""
echo "============================================"
echo "2️⃣  인프라 서비스 시작"
echo "============================================"
echo ""
echo "📦 MySQL, Redis, RabbitMQ 시작 중..."
docker-compose up -d mysql redis rabbitmq

echo "⏳ 인프라 서비스 준비 대기 중..."
sleep 10

# 3단계: Spring Boot 앱 시작
echo ""
echo "============================================"
echo "3️⃣  Spring Boot Application 시작"
echo "============================================"
echo ""
echo "🌱 Spring Boot App 시작 중 (Docker + Pinpoint Agent)..."
docker-compose up -d app

echo "⏳ Spring Boot 앱 시작 대기 중..."

# 헬스 체크
max_wait=60
waited=0
while [ $waited -lt $max_wait ]; do
    if curl -s -o /dev/null -w "%{http_code}" http://localhost:8081/actuator/health 2>/dev/null | grep -q "200"; then
        echo ""
        echo "✅ Spring Boot App 정상 시작!"
        break
    fi
    echo -n "."
    sleep 2
    waited=$((waited + 2))
done

if [ $waited -ge $max_wait ]; then
    echo ""
    echo "⚠️  Spring Boot 앱 시작 시간 초과. 로그를 확인하세요:"
    echo "   docker-compose logs -f app"
fi



echo ""
echo "============================================"
echo "✅ 전체 시스템 시작 완료!"
echo "============================================"
echo ""
echo "📊 접속 URL:"
echo "   🌱 Spring Boot App: http://localhost:8081  (성능 테스트 데모)"
echo "   🔍 Pinpoint:        http://localhost:8079  (APM 대시보드)"
echo "   🐰 RabbitMQ:        http://localhost:15672 (perfuser/perfpass)"
echo "   📊 HBase Master:    http://localhost:16010 (Pinpoint 데이터)"
echo ""
echo "💡 nGrinder 시작 (별도):"
echo "   ./start-ngrinder.sh"
echo "   접속: http://localhost:8080 (admin/admin)"
echo ""
echo "💡 참고:"
echo "   - Spring Boot 앱: 성능 테스트 웹 대시보드"
echo "   - Pinpoint: APM 분산 트레이싱"
echo ""
echo "⚠️  Pinpoint 사용 시 주의사항:"
echo "   - HBase 초기화에 3-5분 소요됩니다"
echo "   - 트래픽이 발생해야 Pinpoint에 데이터가 표시됩니다"
echo "   - 데이터 표시까지 1-2분 추가 소요될 수 있습니다"
echo ""
echo "🔥 트래픽 생성 예시:"
echo "   curl http://localhost:8081/api/products"
echo "   curl http://localhost:8081/api/products/1"
echo ""
echo "📌 전체 서비스 상태 확인:"
echo "   docker-compose ps"
if [ -d "$PINPOINT_DIR" ]; then
    echo "   cd $PINPOINT_DIR && docker compose ps"
fi
echo ""
echo "📌 종료:"
echo "   ./stop.sh"
echo ""
