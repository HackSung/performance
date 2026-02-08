package com.skplanet.performance.service;

import com.skplanet.performance.entity.Product;
import com.skplanet.performance.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductService {

    private final ProductRepository productRepository;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String PRODUCT_CACHE_PREFIX = "product:";
    private static final String PRODUCTS_ALL_CACHE = "products:all";
    private static final Duration CACHE_TTL = Duration.ofMinutes(10);

    @Transactional(readOnly = true)
    public List<Product> findAll() {
        return productRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Page<Product> findAll(Pageable pageable) {
        return productRepository.findAll(pageable);
    }

    @Transactional(readOnly = true)
    public Optional<Product> findById(Long id) {
        String cacheKey = PRODUCT_CACHE_PREFIX + id;

        // Try cache first
        Object cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            log.debug("Cache hit for product id: {}", id);
            return Optional.of((Product) cached);
        }

        // Cache miss - fetch from DB
        log.debug("Cache miss for product id: {}", id);
        Optional<Product> product = productRepository.findById(id);

        // Store in cache
        product.ifPresent(p ->
            redisTemplate.opsForValue().set(cacheKey, p, CACHE_TTL)
        );

        return product;
    }

    @Transactional(readOnly = true)
    public Optional<Product> findByIdNoCache(Long id) {
        // Direct DB access without cache - for performance comparison
        return productRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<Product> findByCategory(String category) {
        return productRepository.findByCategory(category);
    }

    @Transactional(readOnly = true)
    public List<Product> findByPriceRange(BigDecimal minPrice, BigDecimal maxPrice) {
        return productRepository.findByPriceRange(minPrice, maxPrice);
    }

    @Transactional(readOnly = true)
    public List<Product> searchByName(String name) {
        return productRepository.findByNameContainingIgnoreCase(name);
    }

    @Transactional
    public Product save(Product product) {
        Product saved = productRepository.save(product);
        // Invalidate cache
        redisTemplate.delete(PRODUCT_CACHE_PREFIX + saved.getId());
        redisTemplate.delete(PRODUCTS_ALL_CACHE);
        return saved;
    }

    @Transactional
    public void deleteById(Long id) {
        productRepository.deleteById(id);
        redisTemplate.delete(PRODUCT_CACHE_PREFIX + id);
        redisTemplate.delete(PRODUCTS_ALL_CACHE);
    }

    // CPU intensive operation for performance testing
    public long cpuIntensiveOperation(int iterations) {
        long result = 0;
        for (int i = 0; i < iterations; i++) {
            result += Math.sqrt(i) * Math.sin(i) * Math.cos(i);
        }
        return result;
    }

    // Memory intensive operation for performance testing
    public int memoryIntensiveOperation(int size) {
        int[][] matrix = new int[size][size];
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < size; j++) {
                matrix[i][j] = i * j;
            }
        }
        return matrix[size - 1][size - 1];
    }

    // Simulate slow database query
    @Transactional(readOnly = true)
    public List<Product> slowQuery() throws InterruptedException {
        // Simulate network latency or complex query
        Thread.sleep(500);
        return productRepository.findAll();
    }
}
