#!/bin/bash
# Pinpoint 시작 스크립트 (필수 구성만)

set -e

echo "🚀 Pinpoint 시작..."
echo ""

PINPOINT_DIR="/Users/1004359/IdeaProjects/pinpoint-docker-official"

# 1. Pinpoint 설치 확인
if [ ! -d "$PINPOINT_DIR" ]; then
    echo "❌ Pinpoint가 설치되어 있지 않습니다!"
    echo ""
    echo "🔧 먼저 Pinpoint를 설치하세요:"
    echo "   ./install-pinpoint.sh"
    echo ""
    exit 1
fi

# 2. 디렉토리 이동
cd "$PINPOINT_DIR"

echo "📍 Pinpoint 디렉토리: $(pwd)"
echo ""

# 3. 필수 서비스만 시작 (MySQL, Batch, Flink 제외)
echo "✅ 시작할 서비스:"
echo "   - Zookeeper (zoo1, zoo2, zoo3)"
echo "   - HBase (데이터 저장소)"
echo "   - Collector (데이터 수집)"
echo "   - Web (모니터링 UI)"
echo "   - Agent (샘플 앱 모니터링)"
echo "   - QuickStart (샘플 앱)"
echo ""
echo "❌ 제외된 서비스:"
echo "   - MySQL (알람 기능용)"
echo "   - Batch (알람 발송용)"
echo "   - Flink (Application Inspector용)"
echo ""

docker compose up -d zoo1 zoo2 zoo3 pinpoint-hbase pinpoint-collector pinpoint-web pinpoint-agent pinpoint-quickstart

echo ""
echo "🛑 불필요한 서비스 중지 중..."
docker compose stop pinpoint-mysql pinpoint-batch jobmanager taskmanager 2>/dev/null || true

echo ""
echo "⏳ 잠시 대기 중..."
sleep 5

# 4. 상태 확인
echo ""
echo "============================================"
echo "📊 Pinpoint 컨테이너 상태"
echo "============================================"
docker compose ps

echo ""
echo "============================================"
echo "✅ Pinpoint 시작 완료!"
echo "============================================"
echo ""
echo "📍 접속 URL:"
echo "   - Pinpoint Web: http://localhost:8079"
echo "   - HBase Master: http://localhost:16010"
echo ""
echo "⏳ HBase 초기화 진행 중..."
echo "   로그 확인: docker logs -f pinpoint-hbase"
echo "   3-5분 후 http://localhost:8079 에서 사용 가능합니다"
echo ""
echo "💡 참고:"
echo "   - 트래픽이 발생해야 Pinpoint에 데이터가 표시됩니다"
echo "   - 데이터 표시까지 1-2분 추가 소요될 수 있습니다"
echo ""
echo "🔥 트래픽 생성 예시:"
echo "   curl http://localhost:8081/api/products"
echo "   curl http://localhost:8081/api/products/1"
echo ""
echo "📌 종료: ./stop-pinpoint.sh 또는 docker compose down"
echo ""

