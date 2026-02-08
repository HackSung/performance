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
 * 상품 조회수 - Redis Write-Back 방식 부하 테스트
 *
 * 테스트 목적: Redis INCR의 빠른 응답 측정
 * 예상 결과: 동시 요청 증가해도 응답시간 일정 유지 (Lock 없음)
 *
 * 권장 설정:
 * - Agent: 1
 * - VUser: 50~100
 * - Duration: 3분
 */
@RunWith(GrinderRunner)
class ProductViewRedisTest {

    public static GTest test
    public static HTTPRequest request

    // 테스트 대상 서버 URL
    // Docker 네트워크에서 perf-app 호스트명 대신 IP 주소 사용
    public static String baseUrl = "http://172.19.0.5:8081"

    // 인기 상품 ID (동일 상품에 요청 집중)
    public static int hotProductId = 1

    @BeforeProcess
    public static void beforeProcess() {
        test = new GTest(1, "Redis Write-Back - Product View")
        request = new HTTPRequest()
        grinder.logger.info("=== Redis Write-Back Test 초기화 ===")
        grinder.logger.info("Target: ${baseUrl}/api/product/view/redis/${hotProductId}")
    }

    @BeforeThread
    public void beforeThread() {
        test.record(this, "testViewProductRedis")
        grinder.statistics.delayReports = true
        grinder.logger.info("Thread {} started", grinder.threadNumber)
    }

    @Test
    public void testViewProductRedis() {
        // 인기 상품에 조회 집중 (Redis INCR - Lock 없음)
        String url = "${baseUrl}/api/product/view/redis/${hotProductId}"

        HTTPResponse response = request.GET(url)

        // 응답 검증
        assertThat("HTTP Status", response.statusCode, is(200))
        assertThat("Response body", response.bodyText, containsString("REDIS_WRITE_BACK"))

        // 응답 시간 로깅
        grinder.logger.debug("[Redis Write-Back] Response time: {}ms", response.bodyText)
    }
}

