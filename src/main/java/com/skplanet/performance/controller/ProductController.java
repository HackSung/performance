package com.skplanet.performance.controller;

import com.skplanet.performance.entity.Product;
import com.skplanet.performance.service.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
@Slf4j
public class ProductController {

    private final ProductService productService;

    @GetMapping
    public ResponseEntity<List<Product>> getAllProducts() {
        log.debug("Getting all products");
        return ResponseEntity.ok(productService.findAll());
    }

    @GetMapping("/page")
    public ResponseEntity<Page<Product>> getProductsPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        log.debug("Getting products page: {}, size: {}", page, size);
        return ResponseEntity.ok(productService.findAll(PageRequest.of(page, size)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Product> getProductById(@PathVariable Long id) {
        log.debug("Getting product by id: {}", id);
        return productService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/no-cache")
    public ResponseEntity<Product> getProductByIdNoCache(@PathVariable Long id) {
        log.debug("Getting product by id (no cache): {}", id);
        return productService.findByIdNoCache(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/category/{category}")
    public ResponseEntity<List<Product>> getProductsByCategory(@PathVariable String category) {
        log.debug("Getting products by category: {}", category);
        return ResponseEntity.ok(productService.findByCategory(category));
    }

    @GetMapping("/price-range")
    public ResponseEntity<List<Product>> getProductsByPriceRange(
            @RequestParam BigDecimal min,
            @RequestParam BigDecimal max) {
        log.debug("Getting products by price range: {} - {}", min, max);
        return ResponseEntity.ok(productService.findByPriceRange(min, max));
    }

    @GetMapping("/search")
    public ResponseEntity<List<Product>> searchProducts(@RequestParam String name) {
        log.debug("Searching products by name: {}", name);
        return ResponseEntity.ok(productService.searchByName(name));
    }

    @PostMapping
    public ResponseEntity<Product> createProduct(@RequestBody Product product) {
        log.debug("Creating product: {}", product.getName());
        return ResponseEntity.ok(productService.save(product));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Product> updateProduct(
            @PathVariable Long id,
            @RequestBody Product product) {
        log.debug("Updating product id: {}", id);
        return productService.findById(id)
                .map(existing -> {
                    product.setId(id);
                    return ResponseEntity.ok(productService.save(product));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        log.debug("Deleting product id: {}", id);
        productService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    // Performance test endpoints
    @GetMapping("/perf/cpu")
    public ResponseEntity<Map<String, Object>> cpuIntensiveTest(
            @RequestParam(defaultValue = "1000000") int iterations) {
        log.debug("CPU intensive test with {} iterations", iterations);
        long startTime = System.currentTimeMillis();
        long result = productService.cpuIntensiveOperation(iterations);
        long duration = System.currentTimeMillis() - startTime;

        return ResponseEntity.ok(Map.of(
            "result", result,
            "iterations", iterations,
            "durationMs", duration
        ));
    }

    @GetMapping("/perf/memory")
    public ResponseEntity<Map<String, Object>> memoryIntensiveTest(
            @RequestParam(defaultValue = "1000") int size) {
        log.debug("Memory intensive test with size: {}", size);
        long startTime = System.currentTimeMillis();
        int result = productService.memoryIntensiveOperation(size);
        long duration = System.currentTimeMillis() - startTime;

        Runtime runtime = Runtime.getRuntime();
        long usedMemory = (runtime.totalMemory() - runtime.freeMemory()) / (1024 * 1024);

        return ResponseEntity.ok(Map.of(
            "result", result,
            "matrixSize", size,
            "durationMs", duration,
            "usedMemoryMB", usedMemory
        ));
    }

    @GetMapping("/perf/slow")
    public ResponseEntity<Map<String, Object>> slowQueryTest() throws InterruptedException {
        log.debug("Slow query test");
        long startTime = System.currentTimeMillis();
        List<Product> products = productService.slowQuery();
        long duration = System.currentTimeMillis() - startTime;

        return ResponseEntity.ok(Map.of(
            "productCount", products.size(),
            "durationMs", duration
        ));
    }
}
