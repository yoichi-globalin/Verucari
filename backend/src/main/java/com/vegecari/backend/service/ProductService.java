package com.vegecari.backend.service;

import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.enums.ProductStatus;
import com.vegecari.backend.dto.product.ProductDetailResponseDto;
import com.vegecari.backend.exception.BusinessException;
import com.vegecari.backend.exception.ErrorCode;
import com.vegecari.backend.repository.ProductRepository;
import com.vegecari.backend.repository.ReviewRepository;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.vegecari.backend.domain.Product;
// 다른 서비스에서 주입받아 사용할 공통 서비스로 등록
@Service

// ProductRepository를 주입받는 생성자 자동 생성
@RequiredArgsConstructor

// 재고를 변경하지 않는 조회용 트랜잭션
@Transactional(readOnly = true)
public class ProductService {

    // (#30 추가) 수확 후 경과일 계산 기준 = 일본 날짜
    private static final ZoneId JST = ZoneId.of("Asia/Tokyo");

    private final ProductRepository productRepository;
    private final ReviewRepository reviewRepository; // (#30 추가) 농가 평균 별점 · 리뷰 수

    /**
     * 상품 ID로 DB의 재고 수량을 조회한다.
     *
     * 잘못된 상품 ID이면 INVALID_INPUT,
     * 상품이 존재하지 않으면 NOT_FOUND 예외를 발생시킨다.
     * 재고가 0인 상품은 정상적으로 0을 반환한다.
     */
    public int getStock(Long productId) {
        // JPA 기본 메서드로 상품 조회
        Product product = productRepository.findById(productId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.NOT_FOUND));

        // 조회한 상품의 재고 반환
        return product.getStock();
    }

    /*
     * (#30 추가) 상품 상세
     * - 없는 상품 · 숨긴 상품 · 판매 중지 상품은 NOT_FOUND (장바구니 #20과 같은 기준)
     * - 가격은 자동 할인 전까지 기본 가격 그대로
     * - 사진 · 규격외 사유는 #20 머지 후 연결 (지금은 빈 목록)
     */
    public ProductDetailResponseDto getProductDetail(Long productId) {
        // 상품 + 판매 농가 + 품목 한 번에 조회
        Product product = productRepository.findWithSellerAndCategoryById(productId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        // 숨김 · 판매 중지 상품은 없는 상품으로 처리
        if (!product.isVisible() || product.getStatus() != ProductStatus.ON_SALE) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }

        // 농가 평균 별점 · 리뷰 수 (숨긴 리뷰 제외)
        Member seller = product.getSeller();
        Double averageRating = reviewRepository.findAverageRatingBySellerId(seller.getId());
        long reviewCount = reviewRepository.countBySeller_IdAndVisibleTrue(seller.getId());

        // 수확 후 경과일. 주문 후 수확이면 null
        Integer daysAfterHarvest = product.getHarvestDate() == null
                ? null
                : (int) ChronoUnit.DAYS.between(product.getHarvestDate(), LocalDate.now(JST));

        // TODO(#20 머지 후): 사진 조회 연결
        List<String> imageUrls = List.of();

        return ProductDetailResponseDto.builder()
                .productId(product.getId())
                .name(product.getName())
                .categoryName(product.getCategory().getName())
                .weightGram(product.getWeightGram())
                .price(product.getBasePrice())  // 임시: 자동 할인 미적용
                .originalPrice(null)            // 임시: 자동 할인 미적용
                .stock(product.getStock())
                .harvestDate(product.getHarvestDate())
                .reasons(List.of())             // TODO(#20 머지 후): 규격외 사유 연결
                .thumbnailUrl(imageUrls.isEmpty() ? null : imageUrls.get(0)) // 첫 번째 사진
                .sellerName(sellerName(seller))
                .sellerId(seller.getId())
                .sellerArea(seller.getActivityArea())
                .sellerRating(roundToOneDecimal(averageRating))
                .sellerReviewCount(Math.toIntExact(reviewCount))
                .description(product.getDescription())
                .imageUrls(imageUrls)
                .daysAfterHarvest(daysAfterHarvest)
                .nextDiscountRate(null)         // 임시: 자동 할인 미적용
                .build();
    }

    // (#30 추가) 농가 이름, 없으면 회원 이름
    private String sellerName(Member seller) {
        String farmName = seller.getFarmName();
        return farmName != null && !farmName.isBlank() ? farmName : seller.getName();
    }

    // (#30 추가) 소수 1자리 반올림. 리뷰가 없으면 null
    private Double roundToOneDecimal(Double value) {
        return value == null ? null : Math.round(value * 10) / 10.0;
    }
}
