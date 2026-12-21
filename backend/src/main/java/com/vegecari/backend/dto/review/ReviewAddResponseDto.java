package com.vegecari.backend.dto.review;

import lombok.Builder;
import lombok.Getter;

/** 리뷰 작성 응답. 새로 만들어진 리뷰의 번호만 돌려준다. */
@Getter
@Builder
public class ReviewAddResponseDto {

    private Long reviewId;
}
