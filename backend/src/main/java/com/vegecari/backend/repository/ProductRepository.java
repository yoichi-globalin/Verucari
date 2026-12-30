package com.vegecari.backend.repository;

import com.vegecari.backend.domain.Product;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {

    // (#30 추가) 상품 상세: 상품 + 판매 농가 + 품목을 한 번에 조회
    @EntityGraph(attributePaths = {"seller", "category"})
    Optional<Product> findWithSellerAndCategoryById(Long productId);
}
