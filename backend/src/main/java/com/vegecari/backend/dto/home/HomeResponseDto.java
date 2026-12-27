package com.vegecari.backend.dto.home;

import com.vegecari.backend.dto.product.ProductSummaryResponseDto;
import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class HomeResponseDto {

    private List<ProductSummaryResponseDto> todayHarvestProducts; // 오늘 수확한 채소
}

