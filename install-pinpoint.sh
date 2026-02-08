#!/bin/bash
# Pinpoint 설치 스크립트 (최초 1회만 실행)

set -e

echo "🔍 Pinpoint 공식 Docker 설치..."
echo ""

cd /Users/1004359/IdeaProjects

# 1. 기존 pinpoint-docker-official 디렉토리 확인
if [ -d "pinpoint-docker-official" ]; then
    echo "⚠️  기존 pinpoint-docker-official 디렉토리 발견"
    read -p "   삭제 후 새로 설치하시겠습니까? (y/N): " -n 1 -r
    echo
    if [[ ! $REPLY =~ ^[Yy]$ ]]; then
        echo "❌ 설치를 취소했습니다."
        echo "💡 기존 Pinpoint를 사용하려면 start-pinpoint.sh를 실행하세요."
        exit 0
    fi
    echo "🗑️  기존 디렉토리 삭제 중..."
    rm -rf pinpoint-docker-official
fi

# 2. Pinpoint 공식 저장소 클론
echo "📥 Pinpoint 저장소 클론 중..."
git clone https://github.com/pinpoint-apm/pinpoint-docker.git pinpoint-docker-official

# 3. 디렉토리 이동
cd pinpoint-docker-official

# 4. M4 Mac 호환 버전으로 체크아웃
echo "🔄 2.5.4 버전으로 체크아웃 (M4 Mac 호환)..."
git checkout 2.5.4

# 5. 포트 변경 (8080 → 8079)
echo "⚙️  포트 설정 변경 (8080 → 8079)..."
if [ -f .env ]; then
    sed -i '' 's/WEB_SERVER_PORT=8080/WEB_SERVER_PORT=8079/g' .env
    echo "✅ 포트 변경 완료: 8080 → 8079"
else
    echo "⚠️  .env 파일이 없습니다. 기본 설정 사용"
fi

echo ""
echo "============================================"
echo "✅ Pinpoint 설치 완료!"
echo "============================================"
echo ""
echo "📌 설치 위치: $(pwd)"
echo ""
echo "🚀 다음 단계:"
echo "   1. Pinpoint 시작: cd $(dirname $0) && ./start-pinpoint.sh"
echo "   2. 전체 시스템 시작: cd $(dirname $0) && ./start.sh"
echo ""
echo "💡 참고:"
echo "   - Pinpoint는 필수 구성만 시작됩니다 (MySQL, Batch, Flink 제외)"
echo "   - HBase 초기화에 3-5분 소요됩니다"
echo ""

