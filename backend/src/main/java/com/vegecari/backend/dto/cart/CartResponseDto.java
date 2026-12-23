package com.vegecari.backend.dto.cart;

import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CartResponseDto {

    // 장바구니 상품 목록
    private List<CartItemResponseDto> items;

    // 상품 합계: 할인 전
    private int itemsPrice;

    // 할인 금액 합계
    private int discountPrice;

    // 배송비
    private int shippingFee;

    // 총 결제 예정 금액
    private int totalPrice;
}