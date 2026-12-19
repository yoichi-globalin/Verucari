package com.vegecari.backend.domain.enums;

/** 상품 판매 상태. 품절은 저장하지 않고 stock = 0으로 계산한다. */
public enum ProductStatus {
    ON_SALE, // 판매 중
    STOPPED  // 판매 중지
}
