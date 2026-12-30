package com.vegecari.backend.domain;

import com.vegecari.backend.domain.enums.ProductStatus;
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
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * 상품 (판매자가 출품한 규격외 채소 한 팩).
 * 저장하지 않고 조회할 때 계산하는 값: 수확 후 경과일, 현재가, 할인율, 품절(stock = 0)
 */
@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seller_id", nullable = false)
    private Member seller; // 판매자

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false, length = 100)
    private String name; // 상품명

    @Column(nullable = false)
    private int weightGram; // 한 팩 중량 (g)

    @Column(nullable = false)
    private int basePrice; // 판매자가 정한 가격 (円)

    @Column(nullable = false)
    private int stock; // 재고 (팩 수)

    private LocalDate harvestDate; // null = 주문 후 수확

    @Column(nullable = false)
    private boolean autoDiscount; // 자동 할인 사용

    @Column(nullable = false)
    private int fixedDiscountRate; // 고정 할인율 (%). 0 = 없음, 0보다 크면 자동 할인 대신 이 값만 적용

    @Column(length = 300)
    private String description; // 설명, null 가능

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 20)
    private ProductStatus status;

    @Column(nullable = false)
    private boolean visible; // 관리자가 숨기면 false

    @Builder
    private Product(Member seller, Category category, String name, int weightGram, int basePrice, int stock,
                    LocalDate harvestDate, boolean autoDiscount, int fixedDiscountRate, String description) {
        this.seller = seller;
        this.category = category;
        this.name = name;
        this.weightGram = weightGram;
        this.basePrice = basePrice;
        this.stock = stock;
        this.harvestDate = harvestDate;
        this.autoDiscount = autoDiscount;
        this.fixedDiscountRate = fixedDiscountRate; // 빌더에서 안 넣으면 0 (할인 없음)
        this.description = description;
        this.status = ProductStatus.ON_SALE; // 처음 출품하면 판매 중
        this.visible = true;                 // 처음에는 보이게
    }
}
