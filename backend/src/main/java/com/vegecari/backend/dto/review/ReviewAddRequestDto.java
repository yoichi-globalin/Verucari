package com.vegecari.backend.dto.review;

import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.OrderItem;
import com.vegecari.backend.domain.Review;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** 화면 11 리뷰 작성 요청. POST /api/v1/reviews 의 본문(JSON). */
@Getter
@NoArgsConstructor
public class ReviewAddRequestDto {

    @NotNull(message = "注文商品を選択してください。")
    private Long orderItemId; // 어떤 주문 상품에 대한 리뷰인지

    @NotNull(message = "評価は1〜5で選択してください。")
    @Min(value = 1, message = "評価は1〜5で選択してください。")
    @Max(value = 5, message = "評価は1〜5で選択してください。")
    private Integer rating; // 별점. 안 보냈을 때를 잡으려고 int가 아니라 Integer

    @NotBlank(message = "レビュー内容を入力してください。")
    @Size(max = 500, message = "レビューは500文字以内で入力してください。")
    private String content;

    /** 요청 값 + 서비스에서 찾아 온 엔티티들로 Review 엔티티를 만든다. */
    public Review toEntity(Member member, OrderItem orderItem, Member seller) {
        return Review.builder()
                .member(member)
                .orderItem(orderItem)
                .seller(seller)
                .rating(rating)
                .content(content)
                .build();
    }
}
