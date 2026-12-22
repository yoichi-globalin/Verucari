package com.vegecari.backend.repository;

import com.vegecari.backend.domain.OrderItem;
import com.vegecari.backend.domain.enums.OrderStatus;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    /**
     * 화면 09: 회원이 지금까지 구한 채소 (그램) = Σ(무게 × 수량).
     * excluded 상태(취소)인 주문은 뺀다. 주문이 하나도 없으면 0.
     */
    @Query("""
            select coalesce(sum(cast(oi.weightGram as long) * oi.quantity), 0L)
            from OrderItem oi
            join oi.order o
            where o.member.id = :memberId
              and o.status <> :excluded
            """)
    long sumRescuedGram(@Param("memberId") Long memberId, @Param("excluded") OrderStatus excluded);

    /**
     * 화면 09: 주문한 날이 start 이상 end 미만인 주문만 골라 구한 채소 (그램) 합계.
     * "이번 달"처럼 기간을 정해서 셀 때 쓴다.
     */
    @Query("""
            select coalesce(sum(cast(oi.weightGram as long) * oi.quantity), 0L)
            from OrderItem oi
            join oi.order o
            where o.member.id = :memberId
              and o.status <> :excluded
              and o.createdAt >= :start
              and o.createdAt < :end
            """)
    long sumRescuedGramBetween(@Param("memberId") Long memberId, @Param("excluded") OrderStatus excluded,
                               @Param("start") LocalDateTime start, @Param("end") LocalDateTime end);
}
