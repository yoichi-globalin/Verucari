package com.vegecari.backend.service;

import com.vegecari.backend.domain.Product;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

class ProductPriceCalculatorTest {

    @Test
    void discount_10(){
        LocalDate today = LocalDate.of(2026, 12, 26);
        Product product = Product.builder()
                .basePrice(240)
                .autoDiscount(true)
                .harvestDate(today.minusDays(2))
                .build();

        assertThat(ProductPriceCalculator.discountRate(product, today)).isEqualTo(10);
        assertThat(ProductPriceCalculator.currentPrice(product, today)).isEqualTo(216);
    }

    @Test
    void discount_20(){
        LocalDate today = LocalDate.of(2026, 12, 26);
        Product product = Product.builder()
                .basePrice(400)
                .autoDiscount(true)
                .harvestDate(today.minusDays(3))
                .build();

        assertThat(ProductPriceCalculator.discountRate(product, today)).isEqualTo(20);
        assertThat(ProductPriceCalculator.currentPrice(product, today)).isEqualTo(320);
    }

    // 고정 할인이 있으면 자동 할인(3일 → 20%)보다 작아도 고정 15%만 적용
    @Test
    void fixed_discount_over_auto() {
        LocalDate today = LocalDate.of(2026, 12, 26);
        Product product = Product.builder()
                .basePrice(400)
                .autoDiscount(true)
                .fixedDiscountRate(15)
                .harvestDate(today.minusDays(3))
                .build();

        assertThat(ProductPriceCalculator.discountRate(product, today)).isEqualTo(15);
        assertThat(ProductPriceCalculator.currentPrice(product, today)).isEqualTo(340);
    }

    // 주문 후 수확(수확일 null)이라 자동 할인은 안 되지만 고정 할인은 된다
    @Test
    void fixed_discount_without_harvest_date() {
        LocalDate today = LocalDate.of(2026, 12, 26);
        Product product = Product.builder()
                .basePrice(500)
                .fixedDiscountRate(15)
                .build();

        assertThat(ProductPriceCalculator.discountRate(product, today)).isEqualTo(15);
        assertThat(ProductPriceCalculator.currentPrice(product, today)).isEqualTo(425);
    }

}