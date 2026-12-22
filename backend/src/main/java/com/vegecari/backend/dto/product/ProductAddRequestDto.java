package com.vegecari.backend.dto.product;

import com.vegecari.backend.domain.Category;
import com.vegecari.backend.domain.Member;
import com.vegecari.backend.domain.Product;
import com.vegecari.backend.domain.enums.HarvestTiming;
import com.vegecari.backend.domain.enums.Reason;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 화면 12 상품 등록 요청. POST /api/v1/products (multipart)의 request 파트(JSON).
 * 사진은 images 파트로 따로 받음 (1~5장, 서비스에서 검사)
 */
@Getter
@NoArgsConstructor
public class ProductAddRequestDto {

    @NotNull(message = "品目を選択してください。") // 품목 선택
    private Long categoryId;

    @NotBlank(message = "商品名を入力してください。") // 상품명 입력
    @Size(max = 100, message = "商品名は100文字以内で入力してください。")
    private String name;

    @NotEmpty(message = "規格外の理由を1つ以上選択してください。") // 규격외 이유 선택
    private List<Reason> reasons; // 여러 개 선택

    @NotNull(message = "収穫日を選択してください。") // 수확일 선택
    private HarvestTiming harvest; // 저장할 때 harvest_date(날짜)로 바꿈

    @NotNull(message = "重さを入力してください。") // 중량 입력
    @Min(value = 1, message = "重さは1g以上で入力してください。")
    private Integer weightGram; // 한 팩 중량 (g). 입력이 없을 경우 검사를 위해 Integer

    @NotNull(message = "価格を入力してください。") // 가격 입력
    @Min(value = 1, message = "価格は1円以上で入力してください。")
    private Integer basePrice; // 판매자가 정한 가격 (円). 입력이 없을 경우 검사를 위해 Integer

    @NotNull(message = "在庫を入力してください。") // 재고 입력
    @Min(value = 1, message = "在庫は1点以上で入力してください。")
    private Integer stock; // 재고 (팩 수). 입력이 없을 경우 검사를 위해 Integer

    @NotNull(message = "自動値下げの使用有無を選択してください。") // 자동 할인 여부 선택
    private Boolean autoDiscount; // 수확일과 현재 날짜 차이에 따라 할인율 변동

    @Size(max = 300, message = "ひとことは300文字以内で入力してください。") // 상품 설명
    private String description; // 선택 입력, null 가능

    /**
     * 요청 값 + 서비스에서 준비한 값으로 Product 엔티티를 만듦
     * harvestDate는 서비스에서 harvest(TODAY 등)를 일본 시간 기준 날짜로 바꿔서 넘김 (AFTER_ORDER면 null)
     * 사유(ProductReason) · 사진(ProductImage)은 Product 저장 후 서비스에서 따로 만듦
     */
    public Product toEntity(Member seller, Category category, LocalDate harvestDate) {
        return Product.builder()
                .seller(seller)
                .category(category)
                .name(name)
                .weightGram(weightGram)
                .basePrice(basePrice)
                .stock(stock)
                .harvestDate(harvestDate)
                .autoDiscount(autoDiscount)
                .description(description)
                .build();
    }
}
