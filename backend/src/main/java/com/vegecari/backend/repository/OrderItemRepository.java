package com.vegecari.backend.repository;

import com.vegecari.backend.domain.OrderItem;
import com.vegecari.backend.domain.enums.OrderStatus;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    // 해당 회원의 주문 상품 중, 주문 상태가 status가 아닌 것을 주문과 함께 조회 (화면 09 구한 채소 계산)
    @EntityGraph(attributePaths = {"order"})
    List<OrderItem> findAllByOrder_Member_IdAndOrder_StatusNot(Long memberId, OrderStatus status);
}
