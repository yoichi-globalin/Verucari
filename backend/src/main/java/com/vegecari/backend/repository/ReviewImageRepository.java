package com.vegecari.backend.repository;

import com.vegecari.backend.domain.ReviewImage;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewImageRepository extends JpaRepository<ReviewImage, Long> {

    // 여러 리뷰의 사진을 한 번에 조회 (등록 순)
    List<ReviewImage> findAllByReview_IdInOrderByIdAsc(List<Long> reviewIds);
}
