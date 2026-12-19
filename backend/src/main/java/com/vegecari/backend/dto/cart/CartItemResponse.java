package com.vegecari.backend.dto.cart;

import com.vegecari.backend.domain.enums.Reason;
import java.time.LocalDate;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CartItemResponse {

    private Long id;
    private Long productId;
    private String name;
    private String categoryName;
    private int weightGram;
    private int price;
    private Integer originalPrice;
    private int stock;
    private LocalDate harvestedAt;
    private List<Reason> reasons;
    private String thumbnailUrl;
    private String sellerName;
    private int quantity;
}