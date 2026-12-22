package com.vegecari.backend.repository;

import com.vegecari.backend.domain.CartItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    // 해당 회원의 장바구니와 연결된 상품·판매자를 함께 조회
    @EntityGraph(attributePaths = {"product", "product.seller"})


    // 해당 회원의 장바구니 전체 조회
    List<CartItem> findAllByMember_Id(Long memberId);

    // 해당 회원의 장바구니에 같은 상품이 있는지 조회
    Optional<CartItem> findByMember_IdAndProduct_Id(
            Long memberId,
            Long productId
    );

    // 장바구니 항목 ID와 회원 ID가 모두 일치하는 항목 조회
    Optional<CartItem> findByIdAndMember_Id(
            Long cartItemId,
            Long memberId
    );
}