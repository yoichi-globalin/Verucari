package com.vegecari.backend.repository;

import com.vegecari.backend.domain.ProductReason;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductReasonRepository extends JpaRepository<ProductReason, Long> {
}
