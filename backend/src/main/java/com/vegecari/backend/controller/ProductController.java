package com.vegecari.backend.controller;

import com.vegecari.backend.dto.product.ProductDetailResponseDto;
import com.vegecari.backend.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/*
 상품 API 창구 (공용)
 상품 API는 새 Controller를 만들지 말고 여기에 추가
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    /*
     * 상품 상세
     * 로그인 없이 누구나 볼 수 있는 API (나중에 주소를 막을 때 공개로 남겨야 함)
     */
    @GetMapping("/products/{productId}")
    public ResponseEntity<ProductDetailResponseDto> getProductDetail(@PathVariable Long productId) {
        return ResponseEntity.ok(productService.getProductDetail(productId));
    }
}
