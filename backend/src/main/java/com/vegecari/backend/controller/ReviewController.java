package com.vegecari.backend.controller;

import com.vegecari.backend.dto.common.PageResponseDto;
import com.vegecari.backend.dto.review.ReviewResponseDto;
import com.vegecari.backend.service.ReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;
    /**
     * 판매 농가 리뷰 목록
     *
     * 요청 예: GET /api/v1/sellers/3/reviews?page=0&size=5
     * 응답 예: 200 OK
     * 로그인 없이 누구나 볼 수 있는 API
     * (지금은 SecurityConfig가 전부 허용. 나중에 로그인 담당이 주소를 막을 때 이 주소는 공개로 남겨야 함)
     */
    @GetMapping("/sellers/{sellerId}/reviews")
    public ResponseEntity<PageResponseDto<ReviewResponseDto>> getSellerReviews(
            // @PathVariable: 주소의 {sellerId} 자리 값을 꺼내서 Long으로 바꿔 넣는다
            @PathVariable Long sellerId,

            // @RequestParam: 주소 뒤 ?page=0&size=5 부분에서 값을 꺼낸다
            // defaultValue: 요청에 없으면 쓸 기본값 (문자열로 적지만 int로 바뀌어 들어감)
            // page: 몇 번째 페이지인지 (0부터 시작). 안 보내면 0 = 첫 페이지
            // size: 한 페이지에 몇 개인지. 안 보내면 5 (화면 설계: 리뷰 5개씩)
            // 범위 검사(page 음수, size 1~20 밖)는 Service에서 한다
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size) {

        return ResponseEntity.ok(reviewService.getSellerReviews(sellerId, page, size));
    }
}
