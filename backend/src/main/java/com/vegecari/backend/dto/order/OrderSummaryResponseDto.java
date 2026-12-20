package com.vegecari.backend.dto.order;

import com.vegecari.backend.domain.enums.OrderStatus;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

/** 화면 10 주문 내역 목록의 카드 한 장. */
@Getter
@Builder
public class OrderSummaryResponseDto {

    private Long orderId;
    private String orderNumber; // YYYYMMDD-NNNN
    private LocalDateTime orderedAt; // 주문 시각 (Order의 createdAt)
    private OrderStatus status;
    private String sellerName; // 판매 농가 이름
    private String mainProductName; // 대표 상품명
    private int otherItemCount; // 대표 상품 말고 몇 개 더 있는지 ("他2点")
    private String thumbnailUrl; // 대표 상품 사진, 없으면 null
    private int totalPrice; // 결제 금액
}
