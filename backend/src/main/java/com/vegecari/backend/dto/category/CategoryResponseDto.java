package com.vegecari.backend.dto.category;

import lombok.Builder;
import lombok.Getter;
import com.vegecari.backend.domain.Category;

@Getter
@Builder
public class CategoryResponseDto {

    private Long categoryId; // 품목 id 값
    private String name; //카테고리 네임

    public static CategoryResponseDto from(Category category){

        return  CategoryResponseDto.builder()
                .categoryId(category.getId())
                .name(category.getName())
                .build();
    }

}