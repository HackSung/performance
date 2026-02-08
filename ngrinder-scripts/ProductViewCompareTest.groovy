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
 * DB 직접 vs Redis Write-Back 동시 비교 테스트
 *
 * 각 VUser가 번갈아가며 두 방식을 호출하여 동일 조건에서 성능 비교
 * nGrinder 리포트에서 Test 1(DB) vs Test 2(Redis) 비교 가능
 *
 * 권장 설정:
 * - Agent: 1
 * - VUser: 30~50
 * - Duration: 5분
 */
@RunWith(GrinderRunner)
class ProductViewCompareTest {

    public static GTest testDb
    public static GTest testRedis
    public static HTTPRequest request

    // 테스트 대상 서버 URL
    // Docker 네트워크에서 perf-app 호스트명 대신 IP 주소 사용
    public static String baseUrl = "http://172.19.0.5:8081"

    // 인기 상품 ID
    public static int hotProductId = 1

    @BeforeProcess
    public static void beforeProcess() {
        // 두 개의 테스트를 별도로 정의 (nGrinder에서 각각 통계 수집)
        testDb = new GTest(1, "DB Direct")
        testRedis = new GTest(2, "Redis Write-Back")
        request = new HTTPRequest()

        grinder.logger.info("=== Compare Test 초기화 ===")
        grinder.logger.info("DB Direct: ${baseUrl}/api/product/view/db/${hotProductId}")
        grinder.logger.info("Redis: ${baseUrl}/api/product/view/redis/${hotProductId}")
    }

    @BeforeThread
    public void beforeThread() {
        // 각 테스트 메서드에 통계 수집 연결
        testDb.record(this, "testDbDirect")
        testRedis.record(this, "testRedisWriteBack")
        grinder.statistics.delayReports = true
        grinder.logger.info("Thread {} started", grinder.threadNumber)
    }

    /**
     * DB 직접 방식 테스트
     */
    @Test
    public void testDbDirect() {
        String url = "${baseUrl}/api/product/view/db/${hotProductId}"

        HTTPResponse response = request.GET(url)

        assertThat(response.statusCode, is(200))
        assertThat(response.bodyText, containsString("DB_DIRECT"))
    }

    /**
     * Redis Write-Back 방식 테스트
     */
    @Test
    public void testRedisWriteBack() {
        String url = "${baseUrl}/api/product/view/redis/${hotProductId}"

        HTTPResponse response = request.GET(url)

        assertThat(response.statusCode, is(200))
        assertThat(response.bodyText, containsString("REDIS_WRITE_BACK"))
    }
}

