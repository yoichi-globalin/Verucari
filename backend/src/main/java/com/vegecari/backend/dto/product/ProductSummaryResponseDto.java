package com.vegecari.backend.dto.product;

import com.vegecari.backend.domain.Product;
import com.vegecari.backend.service.ProductPriceCalculator;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;

@Getter
@Builder
public class ProductSummaryResponseDto {

    private Long productId;
    private String name;
    private int weightGram;
    private int stock;
    private LocalDate harvestDate;
    
    private Integer originalPrice; //할인 중 아니면 null 값 사용
    private int discountRate;
    private int price;

    private String categoryName;
    private String sellerName;

    public static ProductSummaryResponseDto from(Product product, LocalDate today){

        int rate = ProductPriceCalculator.discountRate(product, today);


        return ProductSummaryResponseDto.builder()
                .productId(product.getId())
                .name(product.getName())
                .weightGram(product.getWeightGram())
                .stock(product.getStock())
                .harvestDate(product.getHarvestDate())
                .price(ProductPriceCalculator.currentPrice(product, today))
                .originalPrice(rate > 0 ? product.getBasePrice() : null)
                .discountRate(rate)
                .categoryName(product.getCategory().getName())
                .sellerName(product.getSeller().getFarmName())
                .build();
    }
    
}
