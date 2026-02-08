package com.skplanet.performance.controller;

import com.skplanet.performance.entity.Product;
import com.skplanet.performance.service.PerformanceTestService;
import com.skplanet.performance.service.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class PerformanceTestController {

    private final PerformanceTestService performanceTestService;
    private final ProductService productService;

    public PerformanceTestController(PerformanceTestService performanceTestService,
                                    ProductService productService) {
        this.performanceTestService = performanceTestService;
        this.productService = productService;
    }

    /**
     * 메인 페이지 - 성능 테스트 대시보드
     */
    @GetMapping("/")
    public String index() {
        return "index";
    }

    /**
     * 성능 테스트 실행 및 결과 표시
     */
    @PostMapping("/run-tests")
    public String runTests(
            @RequestParam(defaultValue = "1000000") int objectCreationIterations,
            @RequestParam(defaultValue = "100000") int patternIterations,
            @RequestParam(defaultValue = "10000000") int primitiveIterations,
            @RequestParam(defaultValue = "10000") int stringIterations,
            @RequestParam(defaultValue = "1000000") int cpuIterations,
            @RequestParam(defaultValue = "500") int memorySize,
            Model model) {

        // Effective Java 테스트
        Map<String, Object> objectCreationResult = performObjectCreationTest(objectCreationIterations);
        Map<String, Object> patternCachingResult = performExpensiveObjectCachingTest(patternIterations);
        Map<String, Object> primitiveVsBoxedResult = performPrimitiveVsBoxedTest(primitiveIterations);
        Map<String, Object> stringConcatResult = performStringConcatenationTest(stringIterations);

        // Product 성능 테스트
        Map<String, Object> cpuTestResult = performCpuTest(cpuIterations);
        Map<String, Object> memoryTestResult = performMemoryTest(memorySize);
        Map<String, Object> slowQueryResult = performSlowQueryTest();

        // 모델에 결과 추가
        model.addAttribute("objectCreation", objectCreationResult);
        model.addAttribute("patternCaching", patternCachingResult);
        model.addAttribute("primitiveVsBoxed", primitiveVsBoxedResult);
        model.addAttribute("stringConcat", stringConcatResult);
        model.addAttribute("cpuTest", cpuTestResult);
        model.addAttribute("memoryTest", memoryTestResult);
        model.addAttribute("slowQuery", slowQueryResult);

        // 입력값 유지
        model.addAttribute("objectCreationIterations", objectCreationIterations);
        model.addAttribute("patternIterations", patternIterations);
        model.addAttribute("primitiveIterations", primitiveIterations);
        model.addAttribute("stringIterations", stringIterations);
        model.addAttribute("cpuIterations", cpuIterations);
        model.addAttribute("memorySize", memorySize);

        return "result";
    }

    /**
     * Item 6: 불필요한 객체 생성 테스트 (REST API)
     */
    @GetMapping("/api/performance-test/object-creation")
    @ResponseBody
    public Map<String, Object> testObjectCreation(
            @RequestParam(defaultValue = "1000000") int iterations) {

        Map<String, Object> result = performObjectCreationTest(iterations);
        result.put("badApproach_ms", result.get("badTime"));
        result.put("goodApproach_ms", result.get("goodTime"));
        result.put("improvement", String.format("%.2f%%", (Double) result.get("improvement")));
        result.remove("badTime");
        result.remove("goodTime");
        result.remove("speedup");

        return result;
    }

    /**
     * Item 6: 생성 비용이 큰 객체 캐싱 테스트 (REST API)
     */
    @GetMapping("/api/performance-test/expensive-object-caching")
    @ResponseBody
    public Map<String, Object> testExpensiveObjectCaching(
            @RequestParam(defaultValue = "100000") int iterations) {

        Map<String, Object> result = performExpensiveObjectCachingTest(iterations);
        result.put("withoutCaching_ms", result.get("badTime"));
        result.put("withCaching_ms", result.get("goodTime"));
        result.put("improvement", String.format("%.2f%%", (Double) result.get("improvement")));
        result.remove("badTime");
        result.remove("goodTime");
        result.remove("speedup");

        return result;
    }

    /**
     * Item 61: 박싱된 타입보다 기본 타입 사용 (REST API)
     */
    @GetMapping("/api/performance-test/primitive-vs-boxed")
    @ResponseBody
    public Map<String, Object> testPrimitiveVsBoxed(
            @RequestParam(defaultValue = "10000000") int iterations) {

        Map<String, Object> result = performPrimitiveVsBoxedTest(iterations);
        result.put("boxedType_ms", result.get("badTime"));
        result.put("primitiveType_ms", result.get("goodTime"));
        result.put("improvement", String.format("%.2f%%", (Double) result.get("improvement")));
        result.put("result", result.get("calculatedSum"));
        result.remove("badTime");
        result.remove("goodTime");
        result.remove("speedup");
        result.remove("calculatedSum");

        return result;
    }

    /**
     * Item 63: 문자열 연결 성능 테스트 (REST API)
     */
    @GetMapping("/api/performance-test/string-concatenation")
    @ResponseBody
    public Map<String, Object> testStringConcatenation(
            @RequestParam(defaultValue = "10000") int iterations) {

        Map<String, Object> result = performStringConcatenationTest(iterations);
        result.put("plusOperator_ms", result.get("badTime"));
        result.put("stringBuilder_ms", result.get("goodTime"));
        result.put("improvement", String.format("%.2f%%", (Double) result.get("improvement")));
        result.remove("badTime");
        result.remove("goodTime");
        result.remove("speedup");

        return result;
    }

    /**
     * 모든 테스트를 한번에 실행 (REST API)
     */
    @GetMapping("/api/performance-test/all-tests")
    @ResponseBody
    public Map<String, Object> runAllTests() {
        Map<String, Object> result = new HashMap<>();

        result.put("objectCreation", testObjectCreation(1_000_000));
        result.put("expensiveObjectCaching", testExpensiveObjectCaching(100_000));
        result.put("primitiveVsBoxed", testPrimitiveVsBoxed(10_000_000));
        result.put("stringConcatenation", testStringConcatenation(10_000));

        return result;
    }

    // ========== 내부 테스트 메서드 ==========

    private Map<String, Object> performObjectCreationTest(int iterations) {
        Map<String, Object> result = new HashMap<>();

        long startBad = System.nanoTime();
        performanceTestService.badStringCreation(iterations);
        long badTime = System.nanoTime() - startBad;

        long startGood = System.nanoTime();
        performanceTestService.goodStringCreation(iterations);
        long goodTime = System.nanoTime() - startGood;

        result.put("iterations", iterations);
        result.put("badTime", badTime / 1_000_000.0);
        result.put("goodTime", goodTime / 1_000_000.0);
        result.put("improvement", ((badTime - goodTime) * 100.0 / badTime));
        result.put("speedup", badTime / (double) goodTime);

        return result;
    }

    private Map<String, Object> performExpensiveObjectCachingTest(int iterations) {
        Map<String, Object> result = new HashMap<>();

        long startBad = System.nanoTime();
        performanceTestService.badPatternUsage(iterations);
        long badTime = System.nanoTime() - startBad;

        long startGood = System.nanoTime();
        performanceTestService.goodPatternUsage(iterations);
        long goodTime = System.nanoTime() - startGood;

        result.put("iterations", iterations);
        result.put("badTime", badTime / 1_000_000.0);
        result.put("goodTime", goodTime / 1_000_000.0);
        result.put("improvement", ((badTime - goodTime) * 100.0 / badTime));
        result.put("speedup", badTime / (double) goodTime);

        return result;
    }

    private Map<String, Object> performPrimitiveVsBoxedTest(int iterations) {
        Map<String, Object> result = new HashMap<>();

        long startBad = System.nanoTime();
        long badSum = performanceTestService.sumWithBoxedType(iterations);
        long badTime = System.nanoTime() - startBad;

        long startGood = System.nanoTime();
        long goodSum = performanceTestService.sumWithPrimitiveType(iterations);
        long goodTime = System.nanoTime() - startGood;

        result.put("iterations", iterations);
        result.put("badTime", badTime / 1_000_000.0);
        result.put("goodTime", goodTime / 1_000_000.0);
        result.put("improvement", ((badTime - goodTime) * 100.0 / badTime));
        result.put("speedup", badTime / (double) goodTime);
        result.put("calculatedSum", goodSum);

        return result;
    }

    private Map<String, Object> performStringConcatenationTest(int iterations) {
        Map<String, Object> result = new HashMap<>();

        long startBad = System.nanoTime();
        String badResult = performanceTestService.badStringConcatenation(iterations);
        long badTime = System.nanoTime() - startBad;

        long startGood = System.nanoTime();
        String goodResult = performanceTestService.goodStringConcatenation(iterations);
        long goodTime = System.nanoTime() - startGood;

        result.put("iterations", iterations);
        result.put("badTime", badTime / 1_000_000.0);
        result.put("goodTime", goodTime / 1_000_000.0);
        result.put("improvement", ((badTime - goodTime) * 100.0 / badTime));
        result.put("speedup", badTime / (double) goodTime);
        result.put("resultLength", goodResult.length());

        return result;
    }

    // ========== Product 성능 테스트 메서드 ==========

    private Map<String, Object> performCpuTest(int iterations) {
        Map<String, Object> result = new HashMap<>();

        long startTime = System.currentTimeMillis();
        long calculationResult = productService.cpuIntensiveOperation(iterations);
        long duration = System.currentTimeMillis() - startTime;

        result.put("iterations", iterations);
        result.put("result", calculationResult);
        result.put("durationMs", duration);

        return result;
    }

    private Map<String, Object> performMemoryTest(int size) {
        Map<String, Object> result = new HashMap<>();

        Runtime runtime = Runtime.getRuntime();
        long beforeMemory = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);

        long startTime = System.currentTimeMillis();
        int matrixResult = productService.memoryIntensiveOperation(size);
        long duration = System.currentTimeMillis() - startTime;

        long afterMemory = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);
        long usedMemory = afterMemory - beforeMemory;

        result.put("matrixSize", size);
        result.put("result", matrixResult);
        result.put("durationMs", duration);
        result.put("usedMemoryMB", usedMemory);
        result.put("totalMemoryMB", afterMemory);

        return result;
    }

    private Map<String, Object> performSlowQueryTest() {
        Map<String, Object> result = new HashMap<>();

        try {
            long startTime = System.currentTimeMillis();
            List<Product> products = productService.slowQuery();
            long duration = System.currentTimeMillis() - startTime;

            result.put("productCount", products.size());
            result.put("durationMs", duration);
            result.put("success", true);
        } catch (Exception e) {
            result.put("productCount", 0);
            result.put("durationMs", 0);
            result.put("success", false);
            result.put("error", e.getMessage());
        }

        return result;
    }
}

