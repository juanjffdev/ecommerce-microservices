package com.solenia.order_service.dto;

import java.math.BigDecimal;

public record CartItemResponse (

        Long cartId,

        Long productId,

        BigDecimal unitPrice,

        Integer quantity
){}
