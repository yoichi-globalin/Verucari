package com.vegecari.backend.dto.product;

import com.vegecari.backend.domain.enums.Reason;
import java.time.LocalDate;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

/** 화면 05 상품 상세. GET /api/v1/products/{productId} */
@Getter
@Builder
public class ProductDetailResponseDto {

    // ---------- 목록(ProductSummaryResponseDto)과 같은 필드 ----------
    private Long productId; // 상품 id
    private String name; // 상품명
    private String categoryName; // 품목
    private int weightGram; // 한 팩 중량 (g)
    private int price; // 현재가 (자동 할인 반영, 조회할 때 계산)
    private Integer originalPrice; // 할인 전 가격. 할인 중일 때만, 아니면 null
    private int stock; // 재고 (팩 수). 0이면 품절
    private LocalDate harvestDate; // null = 주문 후 수확
    private List<Reason> reasons; // 규격외 사유
    private String thumbnailUrl; // 대표 사진, 없으면 null
    private String sellerName; // 판매 농가 이름

    // ---------- 상세에만 있는 필드 ----------
    private Long sellerId; // 판매 농가 id - 리뷰 목록 조회에 사용
    private String sellerArea; // 농가 활동 지역
    private Double sellerRating; // 농가 평균 별점 (소수 1자리), 리뷰가 없으면 null
    private int sellerReviewCount; // 농가 리뷰 수
    private String description; // 상품 설명, 없으면 null
    private List<String> imageUrls; // 사진 1~5장, 저장된 순서
    private Integer daysAfterHarvest; // 수확 후 경과일, 주문 후 수확이면 null
    private Integer nextDiscountRate; // 내일 적용될 할인율(%), 더 내려가지 않으면 null
}
