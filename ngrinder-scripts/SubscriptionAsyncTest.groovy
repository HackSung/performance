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
import org.ngrinder.http.HTTPRequestControl
import org.ngrinder.http.HTTPResponse

/**
 * 비동기 방식 구독 처리 API 부하 테스트
 *
 * Case Study 2: 비동기 처리 성능 개선 - After (비동기 처리)
 *
 * 테스트 대상: POST /api/subscription/async
 * 처리 방식: RabbitMQ로 메시지 전달 후 즉시 응답 (비동기)
 * 예상 응답시간: 5ms ~ 15ms
 * 예상 TPS: 100+
 *
 * 권장 설정:
 * - Agent: 1
 * - VUser: 50
 * - Duration: 3분
 * - Ramp-Up: 1분
 */
@RunWith(GrinderRunner)
class SubscriptionAsyncTest {

    public static GTest test
    public static HTTPRequest request
    public static Map<String, String> headers = [:]

    // 테스트 대상 서버 URL
    // Docker 네트워크에서 perf-app 컨테이너 IP 주소 사용
    public static String baseUrl = "http://172.19.0.5:8081"

    @BeforeProcess
    public static void beforeProcess() {
        test = new GTest(1, "Subscription Async API Test")
        request = new HTTPRequest()

        // JSON Content-Type 헤더 설정
        headers.put("Content-Type", "application/json")

        grinder.logger.info("=== Subscription Async Test 초기화 ===")
        grinder.logger.info("Target: ${baseUrl}/api/subscription/async")
    }

    @BeforeThread
    public void beforeThread() {
        test.record(this, "testAsyncSubscription")
        grinder.statistics.delayReports = true
        grinder.logger.info("Thread {} started", grinder.threadNumber)
    }

    @Test
    public void testAsyncSubscription() {
        // 고유한 사용자 ID 생성
        String userId = "USER${grinder.threadNumber}_${grinder.runNumber}_${System.currentTimeMillis()}"

        String requestBody = """
        {
            "userId": "${userId}",
            "serviceId": "SVC001",
            "action": "SUBSCRIBE",
            "partnerCode": "PARTNER001"
        }
        """

        // 비동기 API 호출 - RabbitMQ 전달 후 즉시 응답
        HTTPResponse response = request.POST("${baseUrl}/api/subscription/async", requestBody.bytes, headers)

        // 응답 검증
        assertThat("HTTP Status", response.statusCode, is(200))

        String responseBody = response.bodyText
        assertThat("Response contains ACCEPTED or QUEUED", responseBody, anyOf(containsString("ACCEPTED"), containsString("QUEUED")))

        // 응답 시간 로깅
        grinder.logger.debug("[Async] User: ${userId}, Response: ${response.bodyText}")
    }
}

