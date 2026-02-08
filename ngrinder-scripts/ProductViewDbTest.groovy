import static net.grinder.script.Grinder.grinder
import static org.junit.Assert.*
import static org.hamcrest.Matchers.*

import net.grinder.script.GTest
import net.grinder.script.Grinder
import net.grinder.scriptengine.groovy.junit.GrinderRunner
import net.grinder.scriptengine.groovy.junit.annotation.BeforeProcess
import net.grinder.scriptengine.groovy.junit.annotation.BeforeThread

import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

import org.ngrinder.http.HTTPRequest
import org.ngrinder.http.HTTPResponse

/**
 * 상품 조회수 - DB 직접 방식 부하 테스트
 *
 * 테스트 목적: UPDATE Row Lock에 의한 성능 저하 측정
 * 예상 결과: 동시 요청 증가 시 응답시간 급격히 증가 (Lock 경합)
 *
 * 권장 설정:
 * - Agent: 1
 * - VUser: 50~100
 * - Duration: 3분
 */
@RunWith(GrinderRunner)
class ProductViewDbTest {

    public static GTest test
    public static HTTPRequest request

    // 테스트 대상 서버 URL
    // Docker 네트워크에서 perf-app 호스트명 대신 IP 주소 사용
    // (Grinder Worker 프로세스에서 DNS 해석 문제 우회)
    public static String baseUrl = "http://172.19.0.5:8081"

    // 인기 상품 ID (동일 상품에 요청 집중 - 실제 트래픽 패턴)
    public static int hotProductId = 1

    @BeforeProcess
    public static void beforeProcess() {
        test = new GTest(1, "DB Direct - Product View")
        request = new HTTPRequest()
        grinder.logger.info("=== DB Direct Test 초기화 ===")
        grinder.logger.info("Target: ${baseUrl}/api/product/view/db/${hotProductId}")
    }

    @BeforeThread
    public void beforeThread() {
        test.record(this, "testViewProductDb")
        grinder.statistics.delayReports = true
        grinder.logger.info("Thread {} started", grinder.threadNumber)
    }

    @Test
    public void testViewProductDb() {
        // 인기 상품에 조회 집중 (Row Lock 경합 유발)
        String url = "${baseUrl}/api/product/view/db/${hotProductId}"

        HTTPResponse response = request.GET(url)

        // 응답 검증
        assertThat("HTTP Status", response.statusCode, is(200))
        assertThat("Response body", response.bodyText, containsString("DB_DIRECT"))

        // 응답 시간 로깅
        grinder.logger.debug("[DB Direct] Response time: {}ms", response.bodyText)
    }
}

