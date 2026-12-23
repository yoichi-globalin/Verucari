package com.vegecari.backend.repository;

import com.vegecari.backend.domain.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    /**
     * 판매 농가별 리뷰 페이지
     * 숨긴 리뷰(visible = false) 제외
     * 최신순, 작성 시각이 같으면 id 큰 것 먼저
     * 작성자(member)를 같이 가져와서 이름 가리기 때 쿼리가 추가로 나가지 않게 함
    */
    @EntityGraph(attributePaths = "member")
    Page<Review> findBySeller_IdAndVisibleTrueOrderByCreatedAtDescIdDesc(Long sellerId, Pageable pageable);

    // 그 주문 상품에 리뷰가 이미 있는지 (화면 11: 주문 상품 1건당 1번만)
    boolean existsByOrderItem_Id(Long orderItemId);
}
