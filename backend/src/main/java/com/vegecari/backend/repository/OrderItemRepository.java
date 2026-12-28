package com.vegecari.backend.repository;

import com.vegecari.backend.domain.OrderItem;
import com.vegecari.backend.domain.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    // 기간 안에 주문된 채소의 총 중량(g). 취소된 주문은 빼고, 주문이 없으면 0
    // 합계(sum)는 메서드 이름으로 만들 수 없어서 @Query로 JPQL(엔티티 기준 SQL)을 직접 쓴다
    @Query("""
            select coalesce(sum(oi.weightGram * oi.quantity), 0L)
            from OrderItem oi
            where oi.order.status <> :excludedStatus
              and oi.order.createdAt >= :from
              and oi.order.createdAt < :to
            """)
    long sumOrderedWeightGram(@Param("excludedStatus") OrderStatus excludedStatus,
                              @Param("from") LocalDateTime from,
                              @Param("to") LocalDateTime to);
}
