package com.vegecari.backend.repository;

import com.vegecari.backend.domain.Product;
import com.vegecari.backend.domain.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {

    // 상품 여러 개의 사진을 한 번에 (N+1 방지). 먼저 올린 사진이 앞 = 대표 사진
    List<ProductImage> findByProductInOrderByIdAsc(List<Product> products);
}
