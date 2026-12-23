package com.vegecari.backend.controller;

import com.vegecari.backend.domain.Member;
import com.vegecari.backend.dto.common.PageResponseDto;
import com.vegecari.backend.dto.review.ReviewAddRequestDto;
import com.vegecari.backend.dto.review.ReviewAddResponseDto;
import com.vegecari.backend.dto.review.ReviewResponseDto;
import com.vegecari.backend.dto.review.ReviewTargetResponseDto;
import com.vegecari.backend.service.ReviewService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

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

    /**
     * 리뷰를 쓸 주문 상품 정보 (화면 11 위쪽)
     *
     * 요청 예: GET /api/v1/order-items/12/review-target
     * 응답 예: 200 OK
     * 로그인한 회원의 주문 상품만 볼 수 있다
     */
    @GetMapping("/order-items/{orderItemId}/review-target")
    public ResponseEntity<ReviewTargetResponseDto> getReviewTarget(
            // 로그인한 회원. 로그인하지 않았으면 null
            @AuthenticationPrincipal Member member,
            @PathVariable Long orderItemId) {
        // 로그인 정보가 없으면 Service에서 401로 처리
        Long memberId = member == null ? null : member.getId();

        return ResponseEntity.ok(reviewService.getReviewTarget(memberId, orderItemId));
    }

    /**
     * 리뷰 작성 (화면 11)
     *
     * 요청 예: POST /api/v1/reviews (multipart/form-data)
     *   - request 파트: JSON { "orderItemId": 12, "rating": 5, "content": "おいしかったです" }
     *   - images 파트: 사진 0~5장 (지금은 받지 않는다. 같이 오면 400)
     * 응답 예: 201 Created { "reviewId": 1 }
     */
    @PostMapping(value = "/reviews", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ReviewAddResponseDto> addReview(
            @AuthenticationPrincipal Member member,
            // @RequestPart: multipart 요청에서 이름이 request인 파트를 꺼내 JSON → DTO로 바꾼다
            // @Valid: DTO에 적어 둔 검사(별점 1~5, 내용 필수 등)를 실행. 어기면 400
            // required = false: 파트가 아예 없을 때는 Service에서 400으로 처리
            @Valid @RequestPart(value = "request", required = false) ReviewAddRequestDto request,
            @RequestPart(value = "images", required = false) List<MultipartFile> images) {
        Long memberId = member == null ? null : member.getId();

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reviewService.addReview(memberId, request, images));
    }
}
