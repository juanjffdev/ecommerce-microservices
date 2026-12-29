package com.solenia.order_service.service;

import com.solenia.order_service.dto.CartItemResponse;
import com.solenia.order_service.dto.CartResponse;
import com.solenia.order_service.repository.CartRepository;

import java.util.List;

public interface CartService {

    CartResponse getCart(Long userId);

    CartResponse addItem(Long userId, Long productId, Integer quantity);

    CartResponse updateItem(Long userId,Long productId, Integer quantity);

    CartResponse deleteItem(Long userId,Long productId);

    void emptyCart(Long Cartid);

}
