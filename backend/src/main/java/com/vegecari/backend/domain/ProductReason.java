package com.vegecari.backend.domain;

import com.vegecari.backend.domain.enums.Reason;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** 규격외 사유 (상품 하나에 여러 개, 같은 사유는 한 번만) */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(
        name = "uk_product_reason_product_reason", columnNames = {"product_id", "reason"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ProductReason extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private Reason reason;

    @Builder
    private ProductReason(Product product, Reason reason) {
        this.product = product;
        this.reason = reason;
    }
}
