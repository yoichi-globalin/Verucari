package com.vegecari.backend.repository;

import com.vegecari.backend.domain.ProductReason;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductReasonRepository extends JpaRepository<ProductReason, Long> {
    // 여러 상품의 규격외 사유를 ID 오름차순으로 조회
    List<ProductReason> findAllByProduct_IdInOrderByIdAsc(
            List<Long> productIds
    );

}
