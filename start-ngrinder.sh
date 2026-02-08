#!/bin/bash
# nGrinder 시작 스크립트

set -e

echo "🚀 nGrinder 시작..."
echo ""

cd "$(dirname "$0")"

# 1. nGrinder Controller 시작
echo "============================================"
echo "🔧 nGrinder Controller 시작"
echo "============================================"
echo ""
echo "📍 nGrinder Controller 시작 중..."
docker-compose up -d ngrinder-controller

echo "⏳ nGrinder Controller 준비 대기 중 (약 3분 소요)..."
echo "   M4 Mac에서는 AMD64 에뮬레이션으로 인해 시작 시간이 길어집니다."
echo "   healthcheck start_period: 180초"
echo ""

# nGrinder Controller 시작 대기
max_wait=240
waited=0
while [ $waited -lt $max_wait ]; do
    if curl -s -o /dev/null -w "%{http_code}" http://localhost:8080 2>/dev/null | grep -q "200\|302"; then
        echo ""
        echo "✅ nGrinder Controller 정상 시작!"
        break
    fi
    echo -n "."
    sleep 10
    waited=$((waited + 10))
done

if [ $waited -ge $max_wait ]; then
    echo ""
    echo "⚠️  nGrinder Controller 시작 시간 초과."
    echo "   로그 확인: docker-compose logs -f ngrinder-controller"
    echo ""
    echo "   계속 진행하려면 Enter를 누르세요..."
    read -t 10 -p "" || true
fi

# 2. nGrinder Agent 시작
echo ""
echo "============================================"
echo "🔧 nGrinder Agent 시작"
echo "============================================"
echo ""
echo "📍 nGrinder Agent 시작 중..."
docker-compose up -d ngrinder-agent

echo "⏳ 잠시 대기 중..."
sleep 5

# 3. 상태 확인
echo ""
echo "============================================"
echo "📊 nGrinder 컨테이너 상태"
echo "============================================"
docker-compose ps | grep ngrinder

echo ""
echo "============================================"
echo "✅ nGrinder 시작 완료!"
echo "============================================"
echo ""
echo "📍 접속 URL:"
echo "   - nGrinder Web: http://localhost:8080"
echo "   - 계정: admin / admin"
echo ""
echo "💡 사용 방법:"
echo "   1. 브라우저에서 http://localhost:8080 접속"
echo "   2. admin/admin으로 로그인"
echo "   3. 스크립트 작성 및 테스트 실행"
echo ""
echo "⏳ 참고사항:"
echo "   - M4 Mac: 초기 시작에 3분 정도 소요"
echo "   - Controller가 완전히 준비되기까지 1-2분 추가 대기 필요"
echo ""
echo "📌 종료: ./stop-ngrinder.sh 또는 docker-compose stop ngrinder-controller ngrinder-agent"
echo ""

