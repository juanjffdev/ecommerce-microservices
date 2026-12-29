package com.solenia.order_service.dto;

import java.math.BigDecimal;
import java.util.List;

public record CartResponse(

        Long cartId,

        Integer quantity,

        BigDecimal subtotal,

        List<CartItemResponse> items

) {}
