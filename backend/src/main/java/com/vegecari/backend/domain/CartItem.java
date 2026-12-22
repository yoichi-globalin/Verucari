package com.vegecari.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
//수량 검증 실패 시 사용할 공통 예외와 오류코드
import com.vegecari.backend.exception.BusinessException;
import com.vegecari.backend.exception.ErrorCode;

/** 장바구니 한 줄. 같은 회원 · 같은 상품은 한 줄만 두고 수량을 더한다. */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(
        name = "uk_cart_item_member_product", columnNames = {"member_id", "product_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CartItem extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private int quantity; // 1 이상

    @Builder
    private CartItem(Member member, Product product, int quantity) {
        this.member = member;
        this.product = product;
        this.quantity = quantity;
    }

    /**
     * 장바구니 항목의 수량을 전달받은 값으로 변경한다.
     * 수량이 1 미만이면 잘못된 입력 예외를 발생시킨다.
     */
    public void changeQuantity(int quantity) {

        if (quantity < 1) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT,
                    "수량은 1 이상이어야 합니다"
            );
        }

        this.quantity = quantity;
    }

}
