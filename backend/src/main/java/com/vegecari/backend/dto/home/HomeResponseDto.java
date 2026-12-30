package com.vegecari.backend.dto.home;

import com.vegecari.backend.dto.product.ProductSummaryResponseDto;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class HomeResponseDto {

    private double rescuedMonthKg; // 이번 달 함께 구한 채소 (kg, 소수점 한 자리)
    private List<ProductSummaryResponseDto> todayHarvestProducts; // 오늘 수확한 채소
    private List<ProductSummaryResponseDto> discountedProducts;   // 값이 내려간 채소 (자동 할인 중)
}
