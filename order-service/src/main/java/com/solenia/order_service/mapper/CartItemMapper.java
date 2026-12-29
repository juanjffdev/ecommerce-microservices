package com.solenia.order_service.mapper;

import com.solenia.order_service.dto.CartItemResponse;
import com.solenia.order_service.model.CartItem;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class CartItemMapper {

    public CartItemResponse toResponse (CartItem item){
        return new CartItemResponse(
                item.getCartId(),
                item.getProductId(),
                item.getUnitPrice(),
                item.getQuantity()
        );
    }

    public List<CartItemResponse> toResponseList (List<CartItem> items){

        return items
                .stream()
                .map(this::toResponse)
                .toList();
    }
}
