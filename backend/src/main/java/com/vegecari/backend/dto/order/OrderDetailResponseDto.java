package com.vegecari.backend.dto.order;

import com.vegecari.backend.domain.enums.OrderStatus;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

/** 화면 10 주문 상세. 주문 1건 = 농가 1곳. */
@Getter
@Builder
public class OrderDetailResponseDto {

    private Long orderId;
    private String orderNumber;
    private OrderStatus status;
    private Long sellerId;
    private String sellerName;
    private LocalDateTime orderedAt; // 주문 시각 (Order의 createdAt)
    private LocalDateTime deliveredAt; // 거래 완료 전이면 null

    private List<OrderItemResponseDto> items; // 주문 상품 목록

    private int itemsPrice; // 상품 합계 (할인 전)
    private int discountPrice; // 할인 합계
    private int shippingFee; // 송료
    private int totalPrice; // 결제 금액

    private String receiverName;
    private String receiverPhone;
    private String address;
    private String addressDetail;
}
