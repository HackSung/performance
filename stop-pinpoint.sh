#!/bin/bash
# Pinpoint 종료 스크립트

set -e

echo "🛑 Pinpoint 종료..."
echo ""

PINPOINT_DIR="/Users/1004359/IdeaProjects/pinpoint-docker-official"

# 1. Pinpoint 디렉토리 확인
if [ ! -d "$PINPOINT_DIR" ]; then
    echo "❌ Pinpoint 디렉토리를 찾을 수 없습니다: $PINPOINT_DIR"
    exit 1
fi

# 2. 디렉토리 이동
cd "$PINPOINT_DIR"

echo "📍 Pinpoint 디렉토리: $(pwd)"
echo ""

# 3. 종료 옵션 선택
echo "종료 옵션을 선택하세요:"
echo "  1) 컨테이너만 중지 (데이터 보존)"
echo "  2) 컨테이너 삭제 (데이터 보존)"
echo "  3) 완전 삭제 (데이터 포함)"
echo ""
read -p "선택 (1/2/3): " -n 1 -r
echo

case $REPLY in
    1)
        echo "🔵 컨테이너 중지 중..."
        docker compose stop
        echo "✅ Pinpoint 컨테이너가 중지되었습니다."
        echo "💡 재시작: ./start-pinpoint.sh"
        ;;
    2)
        echo "🟡 컨테이너 삭제 중..."
        docker compose down
        echo "✅ Pinpoint 컨테이너가 삭제되었습니다."
        echo "💡 재시작: ./start-pinpoint.sh"
        ;;
    3)
        echo "🔴 완전 삭제 중 (데이터 포함)..."
        docker compose down -v
        echo "✅ Pinpoint가 완전히 삭제되었습니다."
        echo "💡 다시 사용하려면: ./install-pinpoint.sh"
        ;;
    *)
        echo "❌ 잘못된 선택입니다. 종료합니다."
        exit 1
        ;;
esac

echo ""

