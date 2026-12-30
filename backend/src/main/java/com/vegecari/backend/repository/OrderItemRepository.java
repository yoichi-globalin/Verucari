package com.vegecari.backend.repository;

import com.vegecari.backend.domain.OrderItem;
import com.vegecari.backend.domain.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    // 기간 안의 주문 상품 (status인 주문은 뺌). Order_ = OrderItem 안의 order로 들어가서 조건을 건다
    //  - Order_StatusNot                  : 주문 상태가 status가 아님
    //  - Order_CreatedAtGreaterThanEqual  : 주문 시각 >= from
    //  - Order_CreatedAtLessThan          : 주문 시각 <  to
    List<OrderItem> findByOrder_StatusNotAndOrder_CreatedAtGreaterThanEqualAndOrder_CreatedAtLessThan(
            OrderStatus status, LocalDateTime from, LocalDateTime to);
}
