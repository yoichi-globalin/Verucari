package com.vegecari.backend.repository;

import com.vegecari.backend.domain.OrderItem;
import java.util.Optional;
import com.vegecari.backend.domain.enums.OrderStatus;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    // 주문 상품 ID와 주문한 회원 ID가 모두 일치하는 주문 상품을 주문 · 판매 농가와 함께 조회 (화면 11 리뷰)
    @EntityGraph(attributePaths = {"order", "order.seller"})
    Optional<OrderItem> findByIdAndOrder_Member_Id(Long orderItemId, Long memberId);
    // 해당 회원의 주문 상품 중, 주문 상태가 status가 아닌 것을 주문과 함께 조회 (화면 09 구한 채소 계산)
    @EntityGraph(attributePaths = {"order"})
    List<OrderItem> findAllByOrder_Member_IdAndOrder_StatusNot(Long memberId, OrderStatus status);
    // 기간 안의 주문 상품 (status인 주문은 뺌). Order_ = OrderItem 안의 order로 들어가서 조건을 건다
    //  - Order_StatusNot                  : 주문 상태가 status가 아님
    //  - Order_CreatedAtGreaterThanEqual  : 주문 시각 >= from
    //  - Order_CreatedAtLessThan          : 주문 시각 <  to
    List<OrderItem> findByOrder_StatusNotAndOrder_CreatedAtGreaterThanEqualAndOrder_CreatedAtLessThan(
            OrderStatus status, LocalDateTime from, LocalDateTime to);
}
