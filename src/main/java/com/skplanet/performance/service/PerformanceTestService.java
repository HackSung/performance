package com.skplanet.performance.service;

import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

@Service
public class PerformanceTestService {

    // 생성 비용이 큰 객체를 캐싱하여 재사용 (Item 6)
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,6}$",
            Pattern.CASE_INSENSITIVE
    );

    /**
     * Item 6: 나쁜 예 - 매번 새로운 String 객체 생성
     */
    public void badStringCreation(int iterations) {
        for (int i = 0; i < iterations; i++) {
            @SuppressWarnings("unused")
            String s = new String("performance-test"); // 매번 새로운 객체 생성
        }
    }

    /**
     * Item 6: 좋은 예 - String 리터럴 재사용
     */
    public void goodStringCreation(int iterations) {
        for (int i = 0; i < iterations; i++) {
            @SuppressWarnings("unused")
            String s = "performance-test"; // 문자열 풀에서 재사용
        }
    }

    /**
     * Item 6: 나쁜 예 - 생성 비용이 큰 객체를 매번 생성
     */
    public int badPatternUsage(int iterations) {
        int count = 0;
        String email = "test@example.com";

        for (int i = 0; i < iterations; i++) {
            // 매번 새로운 Pattern 객체 생성 (비용이 큼)
            if (Pattern.matches("^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,6}$", email)) {
                count++;
            }
        }
        return count;
    }

    /**
     * Item 6: 좋은 예 - 생성 비용이 큰 객체를 캐싱하여 재사용
     */
    public int goodPatternUsage(int iterations) {
        int count = 0;
        String email = "test@example.com";

        for (int i = 0; i < iterations; i++) {
            // 캐싱된 Pattern 객체 재사용
            if (EMAIL_PATTERN.matcher(email).matches()) {
                count++;
            }
        }
        return count;
    }

    /**
     * Item 61: 나쁜 예 - 박싱된 타입 사용 (오토박싱 발생)
     */
    public long sumWithBoxedType(int iterations) {
        Long sum = 0L; // 박싱된 타입 사용

        for (long i = 0; i < iterations; i++) {
            sum += i; // 매번 오토박싱/언박싱 발생 → 성능 저하
        }
        return sum;
    }

    /**
     * Item 61: 좋은 예 - 기본 타입 사용
     */
    public long sumWithPrimitiveType(int iterations) {
        long sum = 0L; // 기본 타입 사용

        for (long i = 0; i < iterations; i++) {
            sum += i; // 오토박싱 없음 → 빠른 성능
        }
        return sum;
    }

    /**
     * Item 63: 나쁜 예 - 반복문에서 + 연산자로 문자열 연결
     */
    public String badStringConcatenation(int iterations) {
        String result = "";

        for (int i = 0; i < iterations; i++) {
            result += "item" + i + ","; // 매번 새로운 String 객체 생성 → O(n²) 성능
        }
        return result;
    }

    /**
     * Item 63: 좋은 예 - StringBuilder 사용
     */
    public String goodStringConcatenation(int iterations) {
        StringBuilder sb = new StringBuilder(iterations * 10);

        for (int i = 0; i < iterations; i++) {
            sb.append("item").append(i).append(","); // 효율적인 문자열 조합 → O(n) 성능
        }
        return sb.toString();
    }

    /**
     * 추가: 문자열 연결 - 더 복잡한 케이스
     */
    public String badComplexStringConcatenation(int iterations) {
        String result = "Results: ";

        for (int i = 0; i < iterations; i++) {
            result += "[id=" + i + ", name=item" + i + ", value=" + (i * 100) + "] ";
        }
        return result;
    }

    /**
     * 추가: StringBuilder를 사용한 복잡한 문자열 연결
     */
    public String goodComplexStringConcatenation(int iterations) {
        StringBuilder sb = new StringBuilder(iterations * 50);
        sb.append("Results: ");

        for (int i = 0; i < iterations; i++) {
            sb.append("[id=").append(i)
              .append(", name=item").append(i)
              .append(", value=").append(i * 100)
              .append("] ");
        }
        return sb.toString();
    }

    /**
     * 추가: 불필요한 객체 생성 - Boolean 예제
     */
    @SuppressWarnings("deprecation")
    public int badBooleanUsage(int iterations) {
        int count = 0;
        for (int i = 0; i < iterations; i++) {
            @SuppressWarnings("unused")
            Boolean b = new Boolean(i % 2 == 0); // 매번 새로운 객체 생성 (의도적인 나쁜 예)
            if (i % 2 == 0) count++;
        }
        return count;
    }

    /**
     * 추가: Boolean 정적 팩토리 메서드 사용
     */
    public int goodBooleanUsage(int iterations) {
        int count = 0;
        for (int i = 0; i < iterations; i++) {
            @SuppressWarnings({"unused", "UnnecessaryBoxing"})
            Boolean b = Boolean.valueOf(i % 2 == 0); // 캐싱된 객체 재사용
            if (i % 2 == 0) count++;
        }
        return count;
    }
}
