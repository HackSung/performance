#!/bin/bash
# nGrinder 종료 스크립트

set -e

echo "🛑 nGrinder 종료..."
echo ""

cd "$(dirname "$0")"

# 종료 옵션 선택
echo "종료 옵션을 선택하세요:"
echo "  1) 컨테이너만 중지 (데이터 보존)"
echo "  2) 컨테이너 삭제 (데이터 보존)"
echo "  3) 완전 삭제 (데이터 포함)"
echo ""
read -p "선택 (1/2/3): " -n 1 -r
echo

case $REPLY in
    1)
        echo "🔵 nGrinder 컨테이너 중지 중..."
        docker-compose stop ngrinder-controller ngrinder-agent
        echo "✅ nGrinder 컨테이너가 중지되었습니다."
        echo "💡 재시작: ./start-ngrinder.sh"
        ;;
    2)
        echo "🟡 nGrinder 컨테이너 삭제 중..."
        docker-compose stop ngrinder-controller ngrinder-agent
        docker-compose rm -f ngrinder-controller ngrinder-agent
        echo "✅ nGrinder 컨테이너가 삭제되었습니다."
        echo "💡 재시작: ./start-ngrinder.sh"
        ;;
    3)
        echo "🔴 완전 삭제 중 (데이터 포함)..."
        docker-compose stop ngrinder-controller ngrinder-agent
        docker-compose rm -f ngrinder-controller ngrinder-agent
        docker volume rm performance_ngrinder_controller performance_ngrinder_agent 2>/dev/null || true
        echo "✅ nGrinder가 완전히 삭제되었습니다."
        echo "💡 재시작: ./start-ngrinder.sh (데이터 초기화됨)"
        ;;
    *)
        echo "❌ 잘못된 선택입니다. 종료합니다."
        exit 1
        ;;
esac

echo ""

