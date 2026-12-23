package com.vegecari.backend.dto.review;

import com.vegecari.backend.domain.Review;
import com.vegecari.backend.service.MemberNameMasker;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

// 상품 상세의 리뷰 GET /api/v1/sellers/{sellerId}/reviews (Page로 응답)
@Getter
@Builder
public class ReviewResponseDto {

    private Long reviewId; // 리뷰 id
    private Long memberId; // 작성자 id - 본인이면 화면에 삭제 버튼 (로그인한 내 id와 비교)
    private String memberName; // 작성자 이름 - 이름 일부 가려서 표시 (「購入者 山田 ＊＊＊」)
    private int rating; // 별점 1~5
    private String content; // 리뷰 내용
    private List<String> imageUrls; // 리뷰 사진 0~5장 (없으면 빈 목록 [])
    private LocalDateTime createdAt; // 작성일

    public static ReviewResponseDto of(Review review, List<String> imageUrls) {
        return ReviewResponseDto.builder()
                .reviewId(review.getId())
                .memberId(review.getMember().getId())
                .memberName(MemberNameMasker.buyerName(review.getMember().getName()))
                .rating(review.getRating())
                .content(review.getContent())
                .imageUrls(imageUrls)
                .createdAt(review.getCreatedAt())
                .build();
    }
}
