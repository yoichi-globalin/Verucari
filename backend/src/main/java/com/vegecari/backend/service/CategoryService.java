package com.vegecari.backend.service;

import com.vegecari.backend.dto.category.CategoryResponseDto;
import com.vegecari.backend.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {
    private final CategoryRepository categoryRepository;

    public List<CategoryResponseDto> getCategories(){
        return categoryRepository.findAllByOrderBySortOrderAsc().stream()
                .map(CategoryResponseDto::from)
                .toList();
    }
}
