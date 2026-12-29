package com.solenia.order_service.model;

import lombok.*;

import java.math.BigDecimal;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CartItem {

    private Long id;

    private Long cartId;

    private Long productId;

    private String productName;

    private BigDecimal unitPrice;

    private Integer quantity;
}