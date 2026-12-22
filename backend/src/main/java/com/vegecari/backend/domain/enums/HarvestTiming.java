package com.vegecari.backend.domain.enums;

/** 수확 시점. 상품 등록 요청에서만 쓰고, DB에는 product.harvest_date(날짜)로 바꿔 저장한다. */
public enum HarvestTiming {
    TODAY,      // 오늘 수확
    YESTERDAY,  // 어제 수확
    AFTER_ORDER // 주문 후 수확 (harvest_date = null)
}
