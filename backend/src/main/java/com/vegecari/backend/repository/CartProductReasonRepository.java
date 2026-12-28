package com.vegecari.backend.repository;

import com.vegecari.backend.domain.ProductReason;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

// 장바구니 화면에 보여 줄 규격외 사유 조회용
public interface CartProductReasonRepository extends JpaRepository<ProductReason, Long> {

    // 여러 상품의 규격외 사유를 한 번에 조회 (등록 순)
    List<ProductReason> findAllByProduct_IdInOrderByIdAsc(List<Long> productIds);
}