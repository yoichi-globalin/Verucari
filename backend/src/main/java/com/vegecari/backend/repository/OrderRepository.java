package com.vegecari.backend.repository;

import com.vegecari.backend.domain.Order;
import com.vegecari.backend.domain.enums.OrderStatus;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

    /**
     * 화면 09: 주문한 날이 start 이상 end 미만인 주문 수. excluded 상태(취소)인 주문은 뺀다.
     * 주문은 농가별로 나뉘어 저장되므로, 한 번에 두 농가 상품을 사면 2건으로 센다.
     */
    @Query("""
            select count(o)
            from Order o
            where o.member.id = :memberId
              and o.status <> :excluded
              and o.createdAt >= :start
              and o.createdAt < :end
            """)
    long countOrdersBetween(@Param("memberId") Long memberId, @Param("excluded") OrderStatus excluded,
                            @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
