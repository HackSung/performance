import static net.grinder.script.Grinder.grinder
import static org.junit.Assert.*
import static org.hamcrest.Matchers.*

import net.grinder.script.GTest
import net.grinder.script.Grinder
import net.grinder.scriptengine.groovy.junit.GrinderRunner
import net.grinder.scriptengine.groovy.junit.annotation.BeforeProcess
import net.grinder.scriptengine.groovy.junit.annotation.BeforeThread
import net.grinder.scriptengine.groovy.junit.annotation.AfterProcess

import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

import org.ngrinder.http.HTTPRequest
import org.ngrinder.http.HTTPResponse

/**
 * 동기 vs 비동기 구독 처리 비교 테스트
 *
 * Case Study 2: 비동기 처리 성능 개선 - 동시 비교
 *
 * 하나의 스크립트에서 동기/비동기 API를 번갈아 호출하여
 * 동일 조건에서 성능 비교 (nGrinder 리포트에서 Test 1 vs Test 2 비교)
 *
 * 테스트 대상:
 * - Test 1: POST /api/subscription/sync (동기 - 느림)
 * - Test 2: POST /api/subscription/async (비동기 - 빠름)
 *
 * 권장 설정:
 * - Agent: 1
 * - VUser: 30
 * - Duration: 3분
 * - Ramp-Up: 1분
 */
@RunWith(GrinderRunner)
class SubscriptionCompareTest {

    public static GTest syncTest
    public static GTest asyncTest
    public static HTTPRequest request
    public static Map<String, String> headers = [:]

    // 테스트 대상 서버 URL
    // Docker 네트워크에서 perf-app 컨테이너 IP 주소 사용
    public static String baseUrl = "http://172.19.0.5:8081"

    // 통계 수집용
    public static long syncTotalTime = 0
    public static long asyncTotalTime = 0
    public static int syncCount = 0
    public static int asyncCount = 0

    @BeforeProcess
    public static void beforeProcess() {
        // 두 개의 테스트를 별도로 정의 (nGrinder에서 각각 통계 수집)
        syncTest = new GTest(1, "Subscription Sync")
        asyncTest = new GTest(2, "Subscription Async")
        request = new HTTPRequest()

        // JSON Content-Type 헤더 설정
        headers.put("Content-Type", "application/json")

        grinder.logger.info("=== Subscription Compare Test 초기화 ===")
        grinder.logger.info("Sync URL: ${baseUrl}/api/subscription/sync")
        grinder.logger.info("Async URL: ${baseUrl}/api/subscription/async")
    }

    @BeforeThread
    public void beforeThread() {
        // 두 테스트 모두 기록
        syncTest.record(this, "testSyncSubscription")
        asyncTest.record(this, "testAsyncSubscription")
        grinder.statistics.delayReports = true
        grinder.logger.info("Thread {} started", grinder.threadNumber)
    }

    @Test
    public void testSyncSubscription() {
        long startTime = System.currentTimeMillis()

        String userId = "USER_SYNC_${grinder.threadNumber}_${grinder.runNumber}"
        String requestBody = """
        {
            "userId": "${userId}",
            "serviceId": "SVC001",
            "action": "SUBSCRIBE",
            "partnerCode": "PARTNER001"
        }
        """

        HTTPResponse response = request.POST("${baseUrl}/api/subscription/sync", requestBody.bytes, headers)

        assertThat("HTTP Status", response.statusCode, is(200))
        assertThat("Response contains SUCCESS or COMPLETED", response.bodyText, anyOf(containsString("SUCCESS"), containsString("COMPLETED")))

        long elapsed = System.currentTimeMillis() - startTime
        synchronized(this.class) {
            syncTotalTime += elapsed
            syncCount++
        }

        grinder.logger.debug("[Sync] ${userId}: ${elapsed}ms")
    }

    @Test
    public void testAsyncSubscription() {
        long startTime = System.currentTimeMillis()

        String userId = "USER_ASYNC_${grinder.threadNumber}_${grinder.runNumber}"
        String requestBody = """
        {
            "userId": "${userId}",
            "serviceId": "SVC001",
            "action": "SUBSCRIBE",
            "partnerCode": "PARTNER001"
        }
        """

        HTTPResponse response = request.POST("${baseUrl}/api/subscription/async", requestBody.bytes, headers)

        assertThat("HTTP Status", response.statusCode, is(200))
        assertThat("Response contains ACCEPTED or QUEUED", response.bodyText, anyOf(containsString("ACCEPTED"), containsString("QUEUED")))

        long elapsed = System.currentTimeMillis() - startTime
        synchronized(this.class) {
            asyncTotalTime += elapsed
            asyncCount++
        }

        grinder.logger.debug("[Async] ${userId}: ${elapsed}ms")
    }

    @AfterProcess
    public static void afterProcess() {
        grinder.logger.info("=== 테스트 완료 통계 ===")
        if (syncCount > 0) {
            grinder.logger.info("[Sync] Total: ${syncCount}, Avg: ${syncTotalTime / syncCount}ms")
        }
        if (asyncCount > 0) {
            grinder.logger.info("[Async] Total: ${asyncCount}, Avg: ${asyncTotalTime / asyncCount}ms")
        }
        if (syncCount > 0 && asyncCount > 0) {
            double improvement = (syncTotalTime / syncCount) / (asyncTotalTime / asyncCount)
            grinder.logger.info("[개선율] 비동기가 동기보다 ${String.format('%.1f', improvement)}배 빠름")
        }
    }
}

