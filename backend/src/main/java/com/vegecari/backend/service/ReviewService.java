package com.vegecari.backend.service;

import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.Review;
import com.vegecari.backend.domain.ReviewImage;
import com.vegecari.backend.domain.enums.Role;
import com.vegecari.backend.dto.common.PageResponseDto;
import com.vegecari.backend.dto.review.ReviewResponseDto;
import com.vegecari.backend.exception.BusinessException;
import com.vegecari.backend.exception.ErrorCode;
import com.vegecari.backend.repository.MemberRepository;
import com.vegecari.backend.repository.ReviewImageRepository;
import com.vegecari.backend.repository.ReviewRepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service

// final 필드 3개(Repository들) 받는 생성자를 자동 생성
@RequiredArgsConstructor

// 이 클래스의 public 메서드는 하나의 트랜잭션(DB 작업 묶음) 안에서 실행된다
@Transactional(readOnly = true) // 조회 기능이라 - 읽기 전용
public class ReviewService {

    // 한 페이지에 최대 몇 개까지 허용할지
    // 한 번에 너무 많이 요청하지 못하게 해 응답이 무거워지는 것을 막음. 화면은 5개씩이라 20으로 설정
    static final int MAX_PAGE_SIZE = 20;

    // 생성자 주입으로 들어오는 Repository들
    private final MemberRepository memberRepository;           // 회원 테이블 창고
    private final ReviewRepository reviewRepository;           // 리뷰 테이블 창고
    private final ReviewImageRepository reviewImageRepository; // 리뷰 사진 테이블 창고

    /**
     * 판매 농가 리뷰 목록
     * - 숨긴 리뷰 제외, 최신순
     * - 없는 회원이거나 판매자가 아니면 NOT_FOUND(404)
     * - page가 음수이거나 size가 1~20 밖이면 INVALID_INPUT(400)
     */
    public PageResponseDto<ReviewResponseDto> getSellerReviews(Long sellerId, int page, int size) {

        // 입력 검사
        // page는 0 이상, size는 1~20만 허용. 어기면 400 INVALID_INPUT
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        // 판매자 확인
        // 결과가 없을 수도 있어서 Optional<Member>로 돌려줌
        // 비어 있으면 괄호 안의 예외를 던지고, 있으면 Member를 꺼내 줌
        Member seller = memberRepository.findById(sellerId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND));

        // 회원은 있지만 판매자(SELLER)가 아니면(구매자 · 관리자) 역시 404
        // 확인을 안 하면 없는 농가 주소도 리뷰 0개 농가로 응답
        if (seller.getRole() != Role.SELLER) {
            throw new BusinessException(ErrorCode.NOT_FOUND);
        }

        // 리뷰 페이지 조회
        // 농가 + visible=true + 최신순(같으면 id 큰 순)
        Page<Review> reviews = reviewRepository.findBySeller_IdAndVisibleTrueOrderByCreatedAtDescIdDesc(
                sellerId, PageRequest.of(page, size));

        // 사진 조회
        // 이번 페이지 리뷰들의 사진을 한 번에 조회 후 리뷰 id별로 묶기
        // 사진이 없는 리뷰의 id는 Map에 아예 없음 → 아래 getOrDefault로 처리
        Map<Long, List<String>> imageUrlsByReviewId = loadImageUrls(reviews.getContent());

        // 화면용 DTO 변환
        // Map에 그 리뷰 id가 없으면(사진 없음) 빈 목록 []
        // ReviewResponseDto.of() 안에서 작성자 이름을 「購入者 山田 ＊＊＊」로 가림
        Page<ReviewResponseDto> dtoPage = reviews.map(review ->
                ReviewResponseDto.of(review, imageUrlsByReviewId.getOrDefault(review.getId(), List.of())));

        return PageResponseDto.from(dtoPage);
    }

    // 리뷰 id
    // 사진 주소 목록 (등록 순). 리뷰가 없으면 쿼리를 보내지 않음

    private Map<Long, List<String>> loadImageUrls(List<Review> reviews) {

        // 리뷰가 0개면 DB에 갈 필요가 없음
        // 빈 목록으로 IN () 조회를 하면 DB 종류에 따라 문법 오류가 날 수도 있어서 미리 막음
        if (reviews.isEmpty()) {
            return Map.of();
        }

        // 리뷰 목록
        List<Long> reviewIds = reviews.stream().map(Review::getId).toList();

        // 한 번만 조회
        // 리뷰 id별로 나눠 담기
        //  - Collectors.groupingBy: 기준이 같은 것끼리 묶어서 Map을 만든다
        // 조회 결과가 id 오름차순(등록 순)이라 각 목록 안의 사진 순서도 등록 순으로 유지됨
        return reviewImageRepository.findAllByReview_IdInOrderByIdAsc(reviewIds).stream()
                .collect(Collectors.groupingBy(
                        image -> image.getReview().getId(),
                        Collectors.mapping(ReviewImage::getImageUrl, Collectors.toList())));
    }
}
