package com.solenia.order_service.dto;

import java.math.BigDecimal;

public record ProductResponse(
        Long idProduct,
        String nombreProducto,
        BigDecimal precio,
        Integer cantidad
) {}
