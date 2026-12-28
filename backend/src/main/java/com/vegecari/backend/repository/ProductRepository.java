package com.vegecari.backend.repository;

import com.vegecari.backend.domain.Product;
import com.vegecari.backend.domain.enums.ProductStatus;
import com.vegecari.backend.dto.home.HomeResponseDto;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    @EntityGraph(attributePaths = {"category", "seller"})
    List<Product> findByHarvestDateAndStatusAndVisibleTrue(LocalDate harvestDate, ProductStatus status);


}
