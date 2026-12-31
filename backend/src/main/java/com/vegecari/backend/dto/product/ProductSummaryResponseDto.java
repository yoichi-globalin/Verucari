package com.vegecari.backend.dto.product;

import com.vegecari.backend.domain.Product;
import com.vegecari.backend.domain.enums.Reason;
import com.vegecari.backend.service.ProductPriceCalculator;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;
import java.util.List;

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
    private List<Reason> reasons; // 규격외 사유 (BENT 등), 없으면 빈 목록
    private String thumbnailUrl;  // 대표 사진, 없으면 null

    // reasons · thumbnailUrl은 다른 테이블에 있어서 Service가 따로 찾아서 넘겨준다
    public static ProductSummaryResponseDto from(Product product, LocalDate today,
                                                 List<Reason> reasons, String thumbnailUrl) {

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
                .reasons(reasons)
                .thumbnailUrl(thumbnailUrl)
                .build();
    }
}
