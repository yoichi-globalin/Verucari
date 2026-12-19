package com.vegecari.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 주문 상품 한 줄. 주문 당시 값을 복사해 둬서, 상품이 바뀌어도 주문 내역은 그대로다. */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OrderItem extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false, length = 100)
    private String productName; // 주문 당시 상품명

    @Column(nullable = false)
    private int weightGram; // 주문 당시 중량

    @Column(nullable = false)
    private int price; // 주문 당시 가격 (할인 반영)

    @Column(nullable = false)
    private int quantity;

    @Builder
    private OrderItem(Order order, Product product, String productName, int weightGram, int price, int quantity) {
        this.order = order;
        this.product = product;
        this.productName = productName;
        this.weightGram = weightGram;
        this.price = price;
        this.quantity = quantity;
    }
}
