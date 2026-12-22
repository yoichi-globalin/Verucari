package com.vegecari.backend.dto.review;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

/** 화면 05 상품 상세의 판매 농가 리뷰 한 줄. GET /api/v1/sellers/{sellerId}/reviews (Page로 응답) */
@Getter
@Builder
public class ReviewResponseDto {

    private Long reviewId; // 리뷰 id
    private Long memberId; // 작성자 id - 본인이면 화면에 삭제 버튼
    private String memberName; // 작성자 이름 - 이름 일부 가려서 표시
    private int rating; // 별점 1~5
    private String content; // 리뷰 내용
    private List<String> imageUrls; // 리뷰 사진 0~5장
    private LocalDateTime createdAt; // 작성일
}
