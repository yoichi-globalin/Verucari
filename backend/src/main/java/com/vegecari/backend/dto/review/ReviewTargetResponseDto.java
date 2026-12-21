package com.vegecari.backend.dto.review;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

/** 화면 11 위쪽에 보여 줄 "리뷰를 쓸 주문 상품" 정보. */
@Getter
@Builder
public class ReviewTargetResponseDto {

    private Long orderItemId;
    private String productName; // 주문 당시 상품명
    private int weightGram;
    private String farmName; // 판매 농가 이름
    private LocalDateTime deliveredAt; // 거래 완료 시각
    private String thumbnailUrl; // 대표 사진, 없으면 null
}
