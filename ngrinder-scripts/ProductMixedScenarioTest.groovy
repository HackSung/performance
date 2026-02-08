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
import java.util.concurrent.ThreadLocalRandom

/**
 * Product CRUD 혼합 시나리오 테스트
 *
 * 실제 사용 패턴을 시뮬레이션합니다:
 * - 70% 조회 (GET)
 * - 20% 생성 (POST)
 * - 10% 수정 (PUT)
 */
@RunWith(GrinderRunner)
class ProductMixedScenarioTest {

    public static GTest createTest
    public static GTest readTest
    public static GTest updateTest
    public static HTTPRequest request

    // 테스트 대상 서버 URL
    // Docker 네트워크에서 perf-app 호스트명 대신 IP 주소 사용
    public static String baseUrl = "http://172.19.0.5:8081"

    public static List<String> categories = ["Electronics", "Clothing", "Books", "Food", "Sports"]

    @BeforeProcess
    public static void beforeProcess() {
        createTest = new GTest(1, "Product CREATE (POST)")
        readTest = new GTest(2, "Product READ (GET)")
        updateTest = new GTest(3, "Product UPDATE (PUT)")
        request = new HTTPRequest()
        grinder.logger.info("Mixed scenario test initialized")
    }

    @BeforeThread
    public void beforeThread() {
        createTest.record(this, "testCreate")
        readTest.record(this, "testRead")
        updateTest.record(this, "testUpdate")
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
        // 랜덤하게 시나리오 선택
        int scenario = ThreadLocalRandom.current().nextInt(100)

        if (scenario < 20) {
            // 20% - CREATE
            testCreate()
        } else if (scenario < 90) {
            // 70% - READ
            testRead()
        } else {
            // 10% - UPDATE
            testUpdate()
        }
    }

    public void testCreate() {
        def productData = [
            name: "Product-${System.currentTimeMillis()}-${grinder.threadNumber}",
            category: categories[ThreadLocalRandom.current().nextInt(categories.size())],
            price: ThreadLocalRandom.current().nextDouble(10.0, 1000.0).round(2),
            stock: ThreadLocalRandom.current().nextInt(10, 500),
            description: "Performance test product created by thread ${grinder.threadNumber}"
        ]

        def jsonBody = groovy.json.JsonOutput.toJson(productData)
        HTTPResponse response = request.POST("${baseUrl}/api/products", jsonBody.getBytes("UTF-8"))

        assert response.statusCode == 200 || response.statusCode == 201
        grinder.logger.debug("Product created: {}", productData.name)
    }

    public void testRead() {
        // 랜덤 ID로 조회 (1-1000 범위)
        def productId = ThreadLocalRandom.current().nextInt(1, 1001)
        HTTPResponse response = request.GET("${baseUrl}/api/products/${productId}")

        // 404는 정상 (데이터가 없을 수 있음)
        assert response.statusCode == 200 || response.statusCode == 404
        grinder.logger.debug("Product read: ID={}, Status={}", productId, response.statusCode)
    }

    public void testUpdate() {
        def productId = ThreadLocalRandom.current().nextInt(1, 101)

        def updateData = [
            name: "Updated-Product-${System.currentTimeMillis()}",
            category: categories[ThreadLocalRandom.current().nextInt(categories.size())],
            price: ThreadLocalRandom.current().nextDouble(10.0, 1000.0).round(2),
            stock: ThreadLocalRandom.current().nextInt(0, 100),
            description: "Updated by performance test"
        ]

        def jsonBody = groovy.json.JsonOutput.toJson(updateData)
        HTTPResponse response = request.PUT("${baseUrl}/api/products/${productId}", jsonBody.getBytes("UTF-8"))

        // 200(성공), 404(없음) 모두 정상
        assert response.statusCode == 200 || response.statusCode == 404
        grinder.logger.debug("Product update: ID={}, Status={}", productId, response.statusCode)
    }
}

