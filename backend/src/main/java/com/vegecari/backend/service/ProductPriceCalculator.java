package com.vegecari.backend.service;

import com.vegecari.backend.domain.Product;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class ProductPriceCalculator {

    // 수확 후 며칠째부터 할인이 시작되는지. 할인 목록 조회(HomeService)도 이 값을 같이 쓴다
    public static final int FIRST_DISCOUNT_DAYS = 2;

    private ProductPriceCalculator() {

    }

    public static int discountRate(Product product, LocalDate today) {
        // 판매자가 고정 할인을 정했으면 날짜와 상관없이 그 값만 쓴다 (자동 할인은 무시)
        if (product.getFixedDiscountRate() > 0) {
            return product.getFixedDiscountRate();
        }

        if (!product.isAutoDiscount() || product.getHarvestDate() == null) {
            return 0;
        }

        long days = ChronoUnit.DAYS.between(product.getHarvestDate(), today);
        if (days >= 3) {  //할인율은 임시로 해둠 후에 수정 필요
            return 20;
        }
        if (days == FIRST_DISCOUNT_DAYS) {
            return 10;
        }

        return 0;
    }

    // 할인을 적용한 현재가 반환 메서드
    public static int currentPrice(Product product, LocalDate today) {
        int rate = discountRate(product, today);

        return product.getBasePrice() * (100 - rate) / 100;
    }
}
