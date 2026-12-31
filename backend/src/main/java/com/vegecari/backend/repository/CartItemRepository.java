package com.vegecari.backend.repository;

import com.vegecari.backend.domain.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;


public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    // 해당 회원의 장바구니 항목들을 목록으로 조회
    List<CartItem> findAllByMember_Id(Long loggedInMemberId);
}