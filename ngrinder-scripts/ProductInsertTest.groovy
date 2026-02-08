import static net.grinder.script.Grinder.grinder
import static org.junit.Assert.*
import static org.hamcrest.Matchers.*
import net.grinder.script.GTest
import net.grinder.script.Grinder
import net.grinder.scriptengine.groovy.junit.GrinderRunner
import net.grinder.scriptengine.groovy.junit.annotation.BeforeProcess
import net.grinder.scriptengine.groovy.junit.annotation.BeforeThread
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Test
import org.junit.runner.RunWith

import org.ngrinder.http.HTTPRequest
import org.ngrinder.http.HTTPRequestControl
import org.ngrinder.http.HTTPResponse
import org.ngrinder.http.cookie.Cookie
import org.ngrinder.http.cookie.CookieManager

/**
 * Product INSERT API 성능 테스트
 *
 * 설명: Performance Demo System의 Product 테이블에 INSERT 성능을 테스트합니다.
 *
 * 테스트 대상: POST http://localhost:8081/api/products
 *
 * @author nGrinder
 */
@RunWith(GrinderRunner)
class ProductInsertTest {

    public static GTest test
    public static HTTPRequest request
    public static List<Map> productTemplates

    // 테스트 대상 서버 URL
    // Docker 네트워크에서 perf-app 호스트명 대신 IP 주소 사용
    public static String baseUrl = "http://172.19.0.5:8081"

    @BeforeProcess
    public static void beforeProcess() {
        // 테스트 정의
        test = new GTest(1, "Product INSERT API Test")
        request = new HTTPRequest()

        // Product 템플릿 데이터 준비 (다양한 카테고리)
        productTemplates = [
            [name: "MacBook Pro M4", category: "Electronics", price: 2500.00, stock: 50, description: "Latest Apple laptop"],
            [name: "iPhone 16 Pro", category: "Electronics", price: 1200.00, stock: 100, description: "Latest iPhone"],
            [name: "Samsung Galaxy S25", category: "Electronics", price: 1100.00, stock: 80, description: "Samsung flagship"],
            [name: "Sony WH-1000XM6", category: "Audio", price: 350.00, stock: 150, description: "Premium headphones"],
            [name: "LG OLED TV 77", category: "Electronics", price: 3500.00, stock: 30, description: "77-inch OLED TV"],
            [name: "Nike Air Max", category: "Shoes", price: 150.00, stock: 200, description: "Running shoes"],
            [name: "Adidas Ultra Boost", category: "Shoes", price: 180.00, stock: 150, description: "Premium running shoes"],
            [name: "Dell XPS 15", category: "Electronics", price: 1800.00, stock: 60, description: "Premium laptop"],
            [name: "Microsoft Surface Pro", category: "Electronics", price: 1200.00, stock: 70, description: "2-in-1 device"],
            [name: "iPad Pro M4", category: "Electronics", price: 1100.00, stock: 90, description: "Latest iPad"]
        ]

        grinder.logger.info("Product templates loaded: {} items", productTemplates.size())
    }

    @BeforeThread
    public void beforeThread() {
        // 각 스레드마다 테스트 래핑
        test.record(this, "test")
        grinder.statistics.delayReports = true

        // HTTP 요청 설정
        request.setHeaders([
            "Content-Type": "application/json",
            "Accept": "application/json"
        ])

        grinder.logger.info("Thread {} initialized", grinder.threadNumber)
    }

    @Before
    public void before() {
        // 각 테스트 실행 전 준비
        request.setHeaders([
            "Content-Type": "application/json",
            "Accept": "application/json"
        ])
    }

    @Test
    public void test() {
        // 랜덤하게 Product 템플릿 선택
        def template = productTemplates[grinder.threadNumber % productTemplates.size()]

        // 고유한 Product 데이터 생성 (Thread ID와 Run Number 조합)
        def productName = "${template.name} - T${grinder.threadNumber}-R${grinder.runNumber}"

        def productData = [
            name: productName,
            category: template.category,
            price: template.price,
            stock: template.stock + grinder.runNumber,  // 재고는 동적으로 변경
            description: "${template.description} (Test run ${grinder.runNumber})"
        ]

        // JSON으로 변환
        def jsonBody = groovy.json.JsonOutput.toJson(productData)

        // POST 요청 실행
        HTTPResponse response = request.POST("${baseUrl}/api/products", jsonBody.getBytes("UTF-8"))

        // 응답 검증
        if (response.statusCode == 200 || response.statusCode == 201) {
            assertThat("Status code should be 200 or 201", response.statusCode, anyOf(is(200), is(201)))
            grinder.logger.debug("Product created: {}", productName)
        } else {
            grinder.logger.error("Failed to create product. Status: {}, Response: {}",
                response.statusCode, response.getText())
            fail("Product creation failed with status: " + response.statusCode)
        }
    }
}

