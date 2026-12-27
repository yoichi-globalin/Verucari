package com.vegecari.backend.service;

import com.vegecari.backend.domain.enums.ProductStatus;
import com.vegecari.backend.dto.home.HomeResponseDto;
import com.vegecari.backend.dto.product.ProductSummaryResponseDto;
import com.vegecari.backend.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HomeService {

    private final ProductRepository productRepository;

    public HomeResponseDto getHome() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Tokyo"));

        List<ProductSummaryResponseDto> todayHarvestProducts = productRepository
                .findByHarvestDateAndStatusAndVisibleTrue(today, ProductStatus.ON_SALE).stream()
                .map(product -> ProductSummaryResponseDto.from(product, today))
                .toList();

        return HomeResponseDto.builder()
                .todayHarvestProducts(todayHarvestProducts)
                .build();
    }
}
