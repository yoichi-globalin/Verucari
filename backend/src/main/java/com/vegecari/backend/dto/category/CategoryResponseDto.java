package com.vegecari.backend.dto.category;

import lombok.Builder;
import lombok.Getter;

/** 품목 한 줄 (화면 12 상품 등록의 품목 선택). GET /api/v1/categories */
@Getter
@Builder
public class CategoryResponseDto {

    private Long categoryId;
    private String name; // 품목 이름
}
