package com.vegecari.backend.repository;

import java.util.Optional;

import com.vegecari.backend.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

    /**
     * 상품 ID로 DB에서 재고 수량만 조회한다.
     * 상품이 없으면 Optional.empty()를 반환한다.
     */
    @Query("select p.stock from Product p where p.id = :productId")
    Optional<Integer> findStockByProductId(
            @Param("productId") Long productId
    );
}
