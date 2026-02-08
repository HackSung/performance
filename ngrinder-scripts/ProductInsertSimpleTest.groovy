import static net.grinder.script.Grinder.grinder
import static org.junit.Assert.*
import net.grinder.script.GTest
import net.grinder.scriptengine.groovy.junit.GrinderRunner
import net.grinder.scriptengine.groovy.junit.annotation.BeforeProcess
import net.grinder.scriptengine.groovy.junit.annotation.BeforeThread
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.ngrinder.http.HTTPRequest
import org.ngrinder.http.HTTPResponse

/**
 * Product INSERT API 간단 버전
 *
 * 고정된 Product 데이터를 반복해서 INSERT합니다.
 */
@RunWith(GrinderRunner)
class ProductInsertSimpleTest {

    public static GTest test
    public static HTTPRequest request

    // 테스트 대상 서버 URL
    // Docker 네트워크에서 perf-app 호스트명 대신 IP 주소 사용
    public static String baseUrl = "http://172.19.0.5:8081"

    @BeforeProcess
    public static void beforeProcess() {
        test = new GTest(1, "Product INSERT - Simple")
        request = new HTTPRequest()
        grinder.logger.info("Test initialized")
    }

    @BeforeThread
    public void beforeThread() {
        test.record(this, "test")
        grinder.statistics.delayReports = true
    }

    @Before
    public void before() {
        request.setHeaders([
            "Content-Type": "application/json",
            "Accept": "application/json"
        ])
    }

    @Test
    public void test() {
        // 간단한 Product 데이터
        def productData = [
            name: "Test Product ${System.currentTimeMillis()}",
            category: "Test",
            price: 99.99,
            stock: 100,
            description: "nGrinder Performance Test"
        ]

        def jsonBody = groovy.json.JsonOutput.toJson(productData)

        HTTPResponse response = request.POST("${baseUrl}/api/products", jsonBody.getBytes("UTF-8"))

        // 간단한 검증
        assert response.statusCode == 200 || response.statusCode == 201
    }
}

