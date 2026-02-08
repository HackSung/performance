package com.skplanet.performance.repository;

import com.skplanet.performance.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByCategory(String category);

    Page<Product> findByCategory(String category, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.price BETWEEN :minPrice AND :maxPrice")
    List<Product> findByPriceRange(@Param("minPrice") BigDecimal minPrice,
                                    @Param("maxPrice") BigDecimal maxPrice);

    @Query("SELECT p FROM Product p WHERE p.stock > 0 ORDER BY p.price ASC")
    List<Product> findAvailableProducts();

    List<Product> findByNameContainingIgnoreCase(String name);

    /**
     * 조회수 1 증가 (DB 직접 방식 - Row Lock 발생)
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Product p SET p.viewCount = p.viewCount + 1, p.updatedAt = CURRENT_TIMESTAMP WHERE p.id = :productId")
    int incrementViewCount(@Param("productId") Long productId);

    /**
     * 조회수 배치 증가 (Redis Write-Back 동기화용)
     */
    @Modifying
    @Query("UPDATE Product p SET p.viewCount = p.viewCount + :count, p.updatedAt = CURRENT_TIMESTAMP WHERE p.id = :productId")
    int incrementViewCountByAmount(@Param("productId") Long productId, @Param("count") Long count);
}
