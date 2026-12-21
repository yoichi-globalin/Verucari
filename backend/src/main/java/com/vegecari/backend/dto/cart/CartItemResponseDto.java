package com.vegecari.backend.dto.cart;

import com.vegecari.backend.domain.enums.Reason;
import java.time.LocalDate;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CartItemResponseDto {

    private Long cartItemId; //장바구니 항목 ID
    private Long productId; //상품 ID

    private String name;
    private String thumbnailUrl;
    private int weightGram;

    private int price; //현재 판매 가격
    private Integer originalPrice; // 할인 전 가격: 할인하지 않으면 null
    private LocalDate harvestDate; //수확일: 주문 후 수확이면 null
    private List<Reason> reasons; //규격외 사유 목록

    private int stock;
    private String sellerName;
    private int quantity;
}