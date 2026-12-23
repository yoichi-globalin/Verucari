package com.vegecari.backend.dto.common;

import java.util.List;
import lombok.Getter;
import org.springframework.data.domain.Page;

 // 여러 페이지의 자료 불러올 때 페이지 응답. 프론트 types.ts의 Page<T>와 같은 모양
@Getter
public class PageResponseDto<T> {

    private final List<T> content;     // 이번 페이지의 항목들 (예: 리뷰 5개)
    private final long totalElements;  // 전체 항목 수 (예: 숨김 빼고 리뷰 6개)
    private final int totalPages;      // 전체 페이지 수 (예: 6개를 5개씩 → 2페이지)
    private final int number;          // 현재 페이지 (0부터). 프론트 「もっと見る」는 number + 1 로 다음 페이지 요청
    private final int size;            // 한 페이지 크기 (요청한 size 그대로. 마지막 페이지에 항목이 적어도 5)
    private final boolean last;        // 마지막 페이지인지. 프론트는 true면 「もっと見る」 버튼을 숨김

    private PageResponseDto(Page<T> page) {
        this.content = page.getContent();
        this.totalElements = page.getTotalElements();
        this.totalPages = page.getTotalPages();
        this.number = page.getNumber();
        this.size = page.getSize();
        this.last = page.isLast();
    }

    // Page → PageResponseDto 변환 (정적 팩토리 메서드)
    public static <T> PageResponseDto<T> from(Page<T> page) {
        return new PageResponseDto<>(page);
    }
}
