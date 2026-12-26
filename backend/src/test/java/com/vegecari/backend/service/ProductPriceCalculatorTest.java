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

}