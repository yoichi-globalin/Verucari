package com.vegecari.backend.domain.enums;

/** 주문 상태. ORDERED → SHIPPING → DELIVERED, 발송 전에만 CANCELED 가능 */
public enum OrderStatus {
    ORDERED,   // 주문 완료
    SHIPPING,  // 배송 중
    DELIVERED, // 거래 완료
    CANCELED   // 취소
}
