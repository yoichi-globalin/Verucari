package com.vegecari.backend.repository;

import com.vegecari.backend.domain.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    // (#30 추가) 농가 평균 별점, 숨긴 리뷰 제외. 리뷰가 없으면 null
    @Query("select avg(r.rating) from Review r where r.seller.id = :sellerId and r.visible = true")
    Double findAverageRatingBySellerId(@Param("sellerId") Long sellerId);

    // (#30 추가) 농가 리뷰 수, 숨긴 리뷰 제외
    long countBySeller_IdAndVisibleTrue(Long sellerId);

    /*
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
