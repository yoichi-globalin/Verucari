package com.vegecari.backend.dto.order;

import lombok.Builder;
import lombok.Getter;

/** 주문 상세 안의 주문 상품 한 줄. */
@Getter
@Builder
public class OrderItemResponseDto {

    private Long orderItemId;
    private Long productId;
    private String name; // 주문 당시 상품명
    private String thumbnailUrl; // 대표 사진, 없으면 null
    private int weightGram;
    private int price; // 주문 당시 가격 (할인 반영)
    private int quantity;
    private String sellerName; // 판매 농가 이름
    private boolean reviewed; // 이미 리뷰를 썼으면 true → 화면에서 버튼을 바꾼다
}
