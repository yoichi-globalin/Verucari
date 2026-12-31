package com.vegecari.backend.repository;

import com.vegecari.backend.domain.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// 장바구니 화면에 보여 줄 상품 사진 조회용
public interface CartProductImageRepository extends JpaRepository<ProductImage, Long> {

    // 여러 상품의 사진을 한 번에 조회 (등록 순)
    List<ProductImage> findAllByProduct_IdInOrderByIdAsc(List<Long> productIds);
}