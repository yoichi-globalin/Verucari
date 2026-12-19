package com.vegecari.backend.domain;

import com.vegecari.backend.domain.enums.OrderStatus;
import com.vegecari.backend.domain.enums.TradeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * 주문. 장바구니에서 한 번에 주문해도 농가(seller)별로 나눠 저장한다.
 * 배송 · 취소는 주문 단위. ORDER는 MySQL 예약어라 테이블 이름은 orders.
 */
@Entity
@Table(name = "orders")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Order extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member; // 구매자

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_id", nullable = false)
    private Member seller; // 판매 농가

    @Column(nullable = false, unique = true, length = 20)
    private String orderNumber; // YYYYMMDD-NNNN

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private TradeType tradeType;

    @Column(nullable = false)
    private int itemsPrice; // 상품 합계 (할인 전)

    @Column(nullable = false)
    private int discountPrice; // 할인 합계

    @Column(nullable = false)
    private int shippingFee; // 송료

    @Column(nullable = false)
    private int totalPrice; // 결제 금액

    @Column(nullable = false, length = 50)
    private String receiverName; // 받는 사람

    @Column(nullable = false, length = 20)
    private String receiverPhone;

    @Column(nullable = false)
    private String address;

    @Column(nullable = false)
    private String addressDetail;

    private LocalDateTime shippedAt; // 발송 처리 시각, null 가능

    private LocalDateTime deliveredAt; // 거래 완료 시각, null 가능

    private LocalDateTime canceledAt; // 취소 시각, null 가능

    @Builder
    private Order(Member member, Member seller, String orderNumber, TradeType tradeType,
                  int itemsPrice, int discountPrice, int shippingFee, int totalPrice,
                  String receiverName, String receiverPhone, String address, String addressDetail) {
        this.member = member;
        this.seller = seller;
        this.orderNumber = orderNumber;
        this.tradeType = tradeType;
        this.itemsPrice = itemsPrice;
        this.discountPrice = discountPrice;
        this.shippingFee = shippingFee;
        this.totalPrice = totalPrice;
        this.receiverName = receiverName;
        this.receiverPhone = receiverPhone;
        this.address = address;
        this.addressDetail = addressDetail;
        this.status = OrderStatus.ORDERED; // 처음에는 주문 완료
    }
}
