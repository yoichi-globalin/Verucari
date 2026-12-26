package com.vegecari.backend.service;

import com.vegecari.backend.domain.Product;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class ProductPriceCalculator {

    private ProductPriceCalculator() {

    }

    public static int discountRate(Product product, LocalDate today) {
        if (!product.isAutoDiscount() || product.getHarvestDate() == null) {
            return 0;
        }

        long days = ChronoUnit.DAYS.between(product.getHarvestDate(), today);
        if (days >= 3) {  //할인율은 임시로 해둠 후에 수정 필요
            return 20;
        }
        if (days == 2) {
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
