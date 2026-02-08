package com.skplanet.performance.batch.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.math.BigDecimal;
import java.util.Random;

/**
 * 배치 테스트용 대량 Product 데이터 CSV 파일 생성기
 */
@Slf4j
@Component
public class ProductDataGenerator {

    private static final String[] CATEGORIES = {
        "Electronics", "Clothing", "Books", "Home", "Sports",
        "Beauty", "Toys", "Food", "Automotive", "Garden"
    };

    private static final String[] PRODUCT_PREFIXES = {
        "Premium", "Basic", "Pro", "Ultra", "Eco",
        "Smart", "Classic", "Modern", "Deluxe", "Standard"
    };

    private static final String[] PRODUCT_TYPES = {
        "Widget", "Gadget", "Device", "Tool", "Kit",
        "Set", "Pack", "Bundle", "System", "Unit"
    };

    private final Random random = new Random();

    /**
     * 지정된 건수의 Product 데이터를 CSV 파일로 생성
     *
     * @param count 생성할 데이터 건수
     * @param filePath 저장할 파일 경로
     * @return 생성된 파일 경로
     */
    public Path generateCsvFile(int count, String filePath) throws IOException {
        Path path = Paths.get(filePath);

        // 디렉토리가 없으면 생성
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }

        log.info("Generating {} product records to {}", count, filePath);
        long startTime = System.currentTimeMillis();

        try (BufferedWriter writer = Files.newBufferedWriter(path)) {
            // CSV 헤더
            writer.write("name,description,price,stock,category");
            writer.newLine();

            // 데이터 생성
            for (int i = 1; i <= count; i++) {
                String line = generateProductLine(i);
                writer.write(line);
                writer.newLine();

                // 진행 로그 (10% 단위)
                if (i % (count / 10) == 0) {
                    log.info("Generated {} / {} records ({}%)", i, count, (i * 100 / count));
                }
            }
        }

        long elapsed = System.currentTimeMillis() - startTime;
        long fileSize = Files.size(path);
        log.info("Generated {} records in {} ms. File size: {} KB",
                count, elapsed, fileSize / 1024);

        return path;
    }

    /**
     * 기본 경로에 1만건 데이터 생성
     */
    public Path generateDefaultFile() throws IOException {
        String defaultPath = System.getProperty("user.dir") + "/data/products.csv";
        return generateCsvFile(10_000, defaultPath);
    }

    /**
     * 지정된 건수로 기본 경로에 데이터 생성
     */
    public Path generateFile(int count) throws IOException {
        String defaultPath = System.getProperty("user.dir") + "/data/products.csv";
        return generateCsvFile(count, defaultPath);
    }

    /**
     * CSV 한 줄 생성
     */
    private String generateProductLine(int index) {
        String prefix = PRODUCT_PREFIXES[random.nextInt(PRODUCT_PREFIXES.length)];
        String type = PRODUCT_TYPES[random.nextInt(PRODUCT_TYPES.length)];
        String category = CATEGORIES[random.nextInt(CATEGORIES.length)];

        String name = String.format("%s %s %d", prefix, type, index);
        String description = String.format("High quality %s %s for %s category. Product ID: %d",
                prefix.toLowerCase(), type.toLowerCase(), category.toLowerCase(), index);
        BigDecimal price = BigDecimal.valueOf(10 + random.nextDouble() * 990)
                .setScale(2, java.math.RoundingMode.HALF_UP);
        int stock = random.nextInt(1000) + 1;

        // CSV 형식으로 반환 (description에 쉼표가 있을 수 있으므로 따옴표로 감싸기)
        return String.format("%s,\"%s\",%s,%d,%s",
                name, description, price, stock, category);
    }

    /**
     * 데이터 파일 존재 여부 확인
     */
    public boolean isDataFileExists() {
        String defaultPath = System.getProperty("user.dir") + "/data/products.csv";
        return Files.exists(Paths.get(defaultPath));
    }

    /**
     * 데이터 파일 경로 반환
     */
    public String getDefaultFilePath() {
        return System.getProperty("user.dir") + "/data/products.csv";
    }

    /**
     * 데이터 파일 삭제
     */
    public boolean deleteDataFile() {
        try {
            String defaultPath = System.getProperty("user.dir") + "/data/products.csv";
            return Files.deleteIfExists(Paths.get(defaultPath));
        } catch (IOException e) {
            log.error("Failed to delete data file", e);
            return false;
        }
    }
}

