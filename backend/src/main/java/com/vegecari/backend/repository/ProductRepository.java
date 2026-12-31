package com.vegecari.backend.repository;

import com.vegecari.backend.domain.Product;
import com.vegecari.backend.domain.enums.ProductStatus;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    // (#30 추가) 상품 상세: 상품 + 판매 농가 + 품목을 한 번에 조회
    @EntityGraph(attributePaths = {"seller", "category"})
    Optional<Product> findWithSellerAndCategoryById(Long productId);

    // 오늘 수확한 채소: 수확일 = 오늘 + 판매 중 + 숨기지 않음, 새로 올린 순
    @EntityGraph(attributePaths = {"category", "seller"})
    List<Product> findByHarvestDateAndStatusAndVisibleTrueOrderByIdDesc(LocalDate harvestDate, ProductStatus status);

    // 할인 중인 채소: 자동 할인 ON + 수확일이 기준일 이전(그날 포함) + 판매 중 + 숨기지 않음
    // 수확이 오래된 순(= 할인율이 높은 순), 같으면 새로 올린 순
    @EntityGraph(attributePaths = {"category", "seller"})
    List<Product> findByAutoDiscountTrueAndHarvestDateLessThanEqualAndStatusAndVisibleTrueOrderByHarvestDateAscIdDesc(
            LocalDate harvestDate, ProductStatus status);

    // 고정 할인 중인 채소: 고정 할인율 > 0 + 판매 중 + 숨기지 않음 (수확일과 상관없음)
    @EntityGraph(attributePaths = {"category", "seller"})
    List<Product> findByFixedDiscountRateGreaterThanAndStatusAndVisibleTrue(int fixedDiscountRate, ProductStatus status);
}
