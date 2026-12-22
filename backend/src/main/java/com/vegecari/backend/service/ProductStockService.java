package com.vegecari.backend.service;

import com.vegecari.backend.exception.BusinessException;
import com.vegecari.backend.exception.ErrorCode;
import com.vegecari.backend.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

        // 상품 ID의 필수값·양수 여부 검사
        if (productId == null || productId < 1) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        // DB에서 재고를 조회하고, 상품이 없으면 공통 예외 발생
        return productRepository.findStockByProductId(productId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.NOT_FOUND));
    }
}