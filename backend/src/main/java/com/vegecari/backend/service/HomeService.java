package com.vegecari.backend.service;

import com.vegecari.backend.domain.Product;
import com.vegecari.backend.domain.ProductImage;
import com.vegecari.backend.domain.ProductReason;
import com.vegecari.backend.domain.enums.OrderStatus;
import com.vegecari.backend.domain.enums.ProductStatus;
import com.vegecari.backend.domain.enums.Reason;
import com.vegecari.backend.dto.home.HomeResponseDto;
import com.vegecari.backend.dto.product.ProductSummaryResponseDto;
import com.vegecari.backend.repository.OrderItemRepository;
import com.vegecari.backend.repository.ProductImageRepository;
import com.vegecari.backend.repository.ProductReasonRepository;
import com.vegecari.backend.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class HomeService {

    private static final ZoneId JST = ZoneId.of("Asia/Tokyo");

    private final ProductRepository productRepository;
    private final ProductReasonRepository productReasonRepository;
    private final ProductImageRepository productImageRepository;
    private final OrderItemRepository orderItemRepository;

    public HomeResponseDto getHome() {
        LocalDate today = LocalDate.now(JST);

        // 1. 오늘 수확한 채소
        List<Product> todayHarvest = productRepository
                .findByHarvestDateAndStatusAndVisibleTrueOrderByIdDesc(today, ProductStatus.ON_SALE);

        // 2. 할인 중인 채소 = 자동 할인 중 + 고정 할인 중
        //  자동: 할인이 시작되는 날(수확 2일 후)이 지난 상품 = 수확일이 「오늘 - 2일」 이전
        List<Product> autoDiscounted = productRepository
                .findByAutoDiscountTrueAndHarvestDateLessThanEqualAndStatusAndVisibleTrueOrderByHarvestDateAscIdDesc(
                        today.minusDays(ProductPriceCalculator.FIRST_DISCOUNT_DAYS), ProductStatus.ON_SALE);
        //  고정: 고정 할인율이 0보다 큰 상품
        List<Product> fixedDiscounted = productRepository
                .findByFixedDiscountRateGreaterThanAndStatusAndVisibleTrue(0, ProductStatus.ON_SALE);
        //  두 목록을 합치고 → 겹치는 상품은 하나만 → 할인율 높은 순, 같으면 새로 올린 순
        List<Product> discounted = Stream.concat(autoDiscounted.stream(), fixedDiscounted.stream())
                .distinct() // 같은 상품은 같은 객체라서 하나만 남는다 (자동 ON + 고정 할인인 상품)
                .sorted(Comparator
                        .comparingInt((Product product) -> ProductPriceCalculator.discountRate(product, today))
                        .reversed()
                        .thenComparing(Product::getId, Comparator.reverseOrder()))
                .toList();

        return HomeResponseDto.builder()
                .rescuedMonthKg(rescuedMonthKg(today))
                .todayHarvestProducts(toSummaries(todayHarvest, today))
                .discountedProducts(toSummaries(discounted, today))
                .build();
    }

    // 상품 목록 → 카드 목록. 사유 · 사진은 상품 수와 상관없이 한 번씩만 조회한다 (N+1 방지)
    private List<ProductSummaryResponseDto> toSummaries(List<Product> products, LocalDate today) {
        if (products.isEmpty()) {
            return List.of(); // 찾을 상품이 없으면 사유 · 사진 조회도 하지 않는다
        }

        // 상품 ID → 사유 목록  예) 1 → [BENT], 2 → [SMALL, COLOR]
        Map<Long, List<Reason>> reasonsByProductId = productReasonRepository.findByProductIn(products).stream()
                .collect(Collectors.groupingBy(
                        productReason -> productReason.getProduct().getId(),
                        Collectors.mapping(ProductReason::getReason, Collectors.toList())));

        // 상품 ID → 대표 사진 주소. 사진이 여러 장이면 먼저 올린 것(first)을 남긴다
        Map<Long, String> thumbnailByProductId = productImageRepository.findByProductInOrderByIdAsc(products).stream()
                .collect(Collectors.toMap(
                        image -> image.getProduct().getId(),
                        ProductImage::getImageUrl,
                        (first, second) -> first));

        return products.stream()
                .map(product -> ProductSummaryResponseDto.from(
                        product,
                        today,
                        reasonsByProductId.getOrDefault(product.getId(), List.of()), // 사유가 없으면 빈 목록
                        thumbnailByProductId.get(product.getId())))                   // 사진이 없으면 null
                .toList();
    }

    // 이번 달(일본 시간) 1일 0시 ~ 다음 달 1일 0시 사이, 취소 빼고 주문된 채소의 총 kg
    private double rescuedMonthKg(LocalDate today) {
        LocalDateTime from = today.withDayOfMonth(1).atStartOfDay();
        LocalDateTime to = from.plusMonths(1);
        long gram = orderItemRepository
                .findByOrder_StatusNotAndOrder_CreatedAtGreaterThanEqualAndOrder_CreatedAtLessThan(
                        OrderStatus.CANCELED, from, to)
                .stream()
                .mapToLong(item -> (long) item.getWeightGram() * item.getQuantity()) // 상품마다 중량 × 수량
                .sum();                                                              // 전부 더하기
        return gram / 100 / 10.0; // g → kg, 소수점 둘째 자리부터 버림 (2550g → 2.5kg). long 나눗셈이라 25.5 → 25
    }
}
