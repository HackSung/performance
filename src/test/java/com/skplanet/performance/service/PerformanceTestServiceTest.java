package com.skplanet.performance.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class PerformanceTestServiceTest {

    @Autowired
    private PerformanceTestService service;

    @Test
    void testObjectCreation() {
        // Given
        int iterations = 100_000;

        // When
        long startBad = System.nanoTime();
        service.badStringCreation(iterations);
        long badTime = System.nanoTime() - startBad;

        long startGood = System.nanoTime();
        service.goodStringCreation(iterations);
        long goodTime = System.nanoTime() - startGood;

        // Then
        System.out.println("=== Item 6: 불필요한 객체 생성 테스트 ===");
        System.out.println("나쁜 예 (new String): " + badTime / 1_000_000.0 + "ms");
        System.out.println("좋은 예 (String 리터럴): " + goodTime / 1_000_000.0 + "ms");
        System.out.println("개선율: " + String.format("%.2f%%", ((badTime - goodTime) * 100.0 / badTime)));
        System.out.println();

        assertTrue(goodTime < badTime, "String 리터럴이 더 빨라야 합니다");
    }

    @Test
    void testExpensiveObjectCaching() {
        // Given
        int iterations = 10_000;

        // When
        long startBad = System.nanoTime();
        int badResult = service.badPatternUsage(iterations);
        long badTime = System.nanoTime() - startBad;

        long startGood = System.nanoTime();
        int goodResult = service.goodPatternUsage(iterations);
        long goodTime = System.nanoTime() - startGood;

        // Then
        System.out.println("=== Item 6: 생성 비용이 큰 객체 캐싱 테스트 ===");
        System.out.println("나쁜 예 (매번 Pattern 생성): " + badTime / 1_000_000.0 + "ms");
        System.out.println("좋은 예 (Pattern 캐싱): " + goodTime / 1_000_000.0 + "ms");
        System.out.println("개선율: " + String.format("%.2f%%", ((badTime - goodTime) * 100.0 / badTime)));
        System.out.println();

        assertEquals(badResult, goodResult, "결과가 동일해야 합니다");
        assertTrue(goodTime < badTime, "캐싱이 더 빨라야 합니다");
    }

    @Test
    void testPrimitiveVsBoxed() {
        // Given
        int iterations = 1_000_000;

        // When
        long startBad = System.nanoTime();
        long badResult = service.sumWithBoxedType(iterations);
        long badTime = System.nanoTime() - startBad;

        long startGood = System.nanoTime();
        long goodResult = service.sumWithPrimitiveType(iterations);
        long goodTime = System.nanoTime() - startGood;

        // Then
        System.out.println("=== Item 61: 박싱된 타입 vs 기본 타입 ===");
        System.out.println("나쁜 예 (Long - 박싱된 타입): " + badTime / 1_000_000.0 + "ms");
        System.out.println("좋은 예 (long - 기본 타입): " + goodTime / 1_000_000.0 + "ms");
        System.out.println("개선율: " + String.format("%.2f%%", ((badTime - goodTime) * 100.0 / badTime)));
        System.out.println("계산 결과: " + goodResult);
        System.out.println();

        assertEquals(badResult, goodResult, "결과가 동일해야 합니다");
        assertTrue(goodTime < badTime, "기본 타입이 더 빨라야 합니다");
    }

    @Test
    void testStringConcatenation() {
        // Given
        int iterations = 5_000;

        // When
        long startBad = System.nanoTime();
        String badResult = service.badStringConcatenation(iterations);
        long badTime = System.nanoTime() - startBad;

        long startGood = System.nanoTime();
        String goodResult = service.goodStringConcatenation(iterations);
        long goodTime = System.nanoTime() - startGood;

        // Then
        System.out.println("=== Item 63: 문자열 연결 성능 테스트 ===");
        System.out.println("나쁜 예 (+ 연산자): " + badTime / 1_000_000.0 + "ms");
        System.out.println("좋은 예 (StringBuilder): " + goodTime / 1_000_000.0 + "ms");
        System.out.println("개선율: " + String.format("%.2f%%", ((badTime - goodTime) * 100.0 / badTime)));
        System.out.println("결과 길이: " + goodResult.length());
        System.out.println();

        assertEquals(badResult.length(), goodResult.length(), "결과 길이가 동일해야 합니다");
        assertTrue(goodTime < badTime, "StringBuilder가 더 빨라야 합니다");
    }

    @Test
    void testComplexStringConcatenation() {
        // Given
        int iterations = 1_000;

        // When
        long startBad = System.nanoTime();
        String badResult = service.badComplexStringConcatenation(iterations);
        long badTime = System.nanoTime() - startBad;

        long startGood = System.nanoTime();
        String goodResult = service.goodComplexStringConcatenation(iterations);
        long goodTime = System.nanoTime() - startGood;

        // Then
        System.out.println("=== Item 63: 복잡한 문자열 연결 성능 테스트 ===");
        System.out.println("나쁜 예 (+ 연산자): " + badTime / 1_000_000.0 + "ms");
        System.out.println("좋은 예 (StringBuilder): " + goodTime / 1_000_000.0 + "ms");
        System.out.println("개선율: " + String.format("%.2f%%", ((badTime - goodTime) * 100.0 / badTime)));
        System.out.println();

        assertEquals(badResult.length(), goodResult.length(), "결과 길이가 동일해야 합니다");
        assertTrue(goodTime < badTime, "StringBuilder가 더 빨라야 합니다");
    }

    @Test
    void testBooleanUsage() {
        // Given
        int iterations = 100_000;

        // When
        long startBad = System.nanoTime();
        int badResult = service.badBooleanUsage(iterations);
        long badTime = System.nanoTime() - startBad;

        long startGood = System.nanoTime();
        int goodResult = service.goodBooleanUsage(iterations);
        long goodTime = System.nanoTime() - startGood;

        // Then
        System.out.println("=== Item 6: Boolean 객체 생성 테스트 ===");
        System.out.println("나쁜 예 (new Boolean): " + badTime / 1_000_000.0 + "ms");
        System.out.println("좋은 예 (Boolean.valueOf): " + goodTime / 1_000_000.0 + "ms");
        System.out.println("개선율: " + String.format("%.2f%%", ((badTime - goodTime) * 100.0 / badTime)));
        System.out.println();

        assertEquals(badResult, goodResult, "결과가 동일해야 합니다");
        assertTrue(goodTime < badTime, "valueOf가 더 빨라야 합니다");
    }

    @Test
    void runAllPerformanceTests() {
        System.out.println("\n");
        System.out.println("╔══════════════════════════════════════════════════════════════╗");
        System.out.println("║         Effective Java 성능 최적화 종합 테스트              ║");
        System.out.println("╚══════════════════════════════════════════════════════════════╝");
        System.out.println();

        testObjectCreation();
        testExpensiveObjectCaching();
        testPrimitiveVsBoxed();
        testStringConcatenation();
        testComplexStringConcatenation();
        testBooleanUsage();

        System.out.println("╔══════════════════════════════════════════════════════════════╗");
        System.out.println("║                    테스트 완료                               ║");
        System.out.println("╚══════════════════════════════════════════════════════════════╝");
    }
}
