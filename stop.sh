#!/bin/bash
# Performance Demo System - 전체 시스템 중지 스크립트

set -e

echo "🛑 Performance Demo System - 전체 시스템 중지..."
echo ""

cd "$(dirname "$0")"

# 1단계: Performance 서비스 중지
echo "📦 Performance 서비스 중지 중..."
docker-compose down

# 2단계: Pinpoint 중지 (있는 경우)
echo ""
PINPOINT_DIR="../pinpoint-docker-official"

if [ -d "$PINPOINT_DIR" ]; then
    echo "🔍 Pinpoint 중지 중..."
    cd "$PINPOINT_DIR"
    docker compose stop
    cd - > /dev/null
    echo "✅ Pinpoint 중지 완료 (컨테이너 중지, 데이터 보존)"
    echo "💡 Pinpoint 완전 종료: ./stop-pinpoint.sh"
else
    echo "ℹ️  Pinpoint 디렉토리를 찾을 수 없습니다 (설치되지 않음)"
fi

echo ""
echo "============================================"
echo "✅ 전체 시스템 중지 완료!"
echo "============================================"
echo ""
echo "💡 데이터는 Docker Volume에 보존됩니다."
echo ""
echo "💡 nGrinder 종료 (별도):"
echo "   ./stop-ngrinder.sh"
echo ""
echo "📌 서비스 상태 확인:"
echo "   docker-compose ps"
if [ -d "$PINPOINT_DIR" ]; then
    echo "   cd $PINPOINT_DIR && docker compose ps"
fi
echo ""
echo "📌 서비스 재시작:"
echo "   ./start.sh"
echo ""
echo "📌 완전 삭제 (데이터 포함):"
echo "   docker-compose down -v"
if [ -d "$PINPOINT_DIR" ]; then
    echo "   cd $PINPOINT_DIR && docker compose down -v"
fi
echo ""

