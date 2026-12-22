package com.vegecari.backend.repository;

import com.vegecari.backend.domain.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {

    // 여러 상품의 이미지를 이미지 ID 오름차순으로 조회
    List<ProductImage> findAllByProduct_IdInOrderByIdAsc(
            List<Long> productIds
    );
}
