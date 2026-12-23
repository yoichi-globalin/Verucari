package com.vegecari.backend.repository;

import com.vegecari.backend.domain.OrderItem;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    // 주문 상품 ID와 주문한 회원 ID가 모두 일치하는 주문 상품을 주문 · 판매 농가와 함께 조회 (화면 11 리뷰)
    @EntityGraph(attributePaths = {"order", "order.seller"})
    Optional<OrderItem> findByIdAndOrder_Member_Id(Long orderItemId, Long memberId);
}
