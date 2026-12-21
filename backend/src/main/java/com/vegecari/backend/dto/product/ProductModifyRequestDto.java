package com.vegecari.backend.dto.product;

import com.vegecari.backend.domain.enums.Reason;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 화면 12 상품 수정 요청. PATCH /api/v1/products/{productId} (multipart)의 request 파트(JSON).
 * 수확일은 수정하지 않는다. 사진은 keepImageUrls(남길 기존 사진) + images 파트(새 사진)를 합쳐 1~5장 (서비스에서 검사).
 */
@Getter
@NoArgsConstructor
public class ProductModifyRequestDto {

    @NotNull(message = "品目を選択してください。") // 품목 선택
    private Long categoryId;

    @NotBlank(message = "商品名を入力してください。") // 상품명 입력
    @Size(max = 100, message = "商品名は100文字以内で入力してください。")
    private String name;

    @NotEmpty(message = "規格外の理由を1つ以上選択してください。") // 규격외 이유 선택
    private List<Reason> reasons;

    @NotNull(message = "重さを入力してください。") // 중량 입력
    @Min(value = 1, message = "重さは1g以上で入力してください。")
    private Integer weightGram;

    @NotNull(message = "価格を入力してください。") // 가격 입력
    @Min(value = 1, message = "価格は1円以上で入力してください。")
    private Integer basePrice;

    @NotNull(message = "在庫を入力してください。") // 수량 입력
    @Min(value = 0, message = "在庫は0点以上で入力してください。")
    private Integer stock; // 수정할 때는 0(품절)도 허용

    @NotNull(message = "自動値下げの使用有無を選択してください。") // 자동 할인 기능 여부
    private Boolean autoDiscount;

    @Size(max = 300, message = "ひとことは300文字以内で入力してください。") // 상품 설명
    private String description;

    private List<String> keepImageUrls = new ArrayList<>(); // 남겨 둘 기존 사진 주소. 안 보내면 빈 목록
}
