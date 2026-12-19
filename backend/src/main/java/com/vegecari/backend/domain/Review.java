package com.vegecari.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 리뷰. 주문 상품(order_item) 1건당 1번만 쓸 수 있다. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Review extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member; // 작성자

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_item_id", nullable = false, unique = true)
    private OrderItem orderItem; // 1건당 1번 (UK)

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_id", nullable = false)
    private Member seller; // 농가별 리뷰 조회용

    @JdbcTypeCode(SqlTypes.TINYINT)
    @Column(nullable = false)
    private int rating; // 1~5

    @Column(nullable = false, length = 500)
    private String content;

    @Column(nullable = false)
    private boolean visible; // 관리자가 숨기면 false

    @Builder
    private Review(Member member, OrderItem orderItem, Member seller, int rating, String content) {
        this.member = member;
        this.orderItem = orderItem;
        this.seller = seller;
        this.rating = rating;
        this.content = content;
        this.visible = true; // 처음에는 보이게
    }
}
