package com.vegecari.backend.service;

import com.vegecari.backend.exception.BusinessException;
import com.vegecari.backend.exception.ErrorCode;
import com.vegecari.backend.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.vegecari.backend.domain.Product;

// 다른 서비스에서 주입받아 사용할 공통 서비스로 등록
@Service

// ProductRepository를 주입받는 생성자 자동 생성
@RequiredArgsConstructor

// 재고를 변경하지 않는 조회용 트랜잭션
@Transactional(readOnly = true)
public class ProductStockService {

    private final ProductRepository productRepository;

    /**
     * 상품 ID로 DB의 재고 수량을 조회한다.
     *
     * 잘못된 상품 ID이면 INVALID_INPUT,
     * 상품이 존재하지 않으면 NOT_FOUND 예외를 발생시킨다.
     * 재고가 0인 상품은 정상적으로 0을 반환한다.
     */
    public int getStock(Long productId) {
        // JPA 기본 메서드로 상품 조회
        Product product = productRepository.findById(productId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.NOT_FOUND));

        // 조회한 상품의 재고 반환
        return product.getStock();
    }
}