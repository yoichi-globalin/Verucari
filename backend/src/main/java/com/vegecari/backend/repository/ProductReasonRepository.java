package com.vegecari.backend.repository;

import com.vegecari.backend.domain.Product;
import com.vegecari.backend.domain.ProductReason;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductReasonRepository extends JpaRepository<ProductReason, Long> {

    List<ProductReason> findByProductIn(List<Product> products);
}
