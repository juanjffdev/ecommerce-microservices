package com.solenia.order_service.controller;


import com.solenia.order_service.dto.CartResponse;
import com.solenia.order_service.model.Cart;
import com.solenia.order_service.service.CartService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    @GetMapping
    public ResponseEntity<CartResponse> getCart(
            @AuthenticationPrincipal Long userId
    ){
       return ResponseEntity.ok(cartService.getCart(userId));
    }

    @PostMapping("/item/")
    public ResponseEntity<CartResponse> addItem (
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody CartItemRequest request
    ){
        return ResponseEntity.ok(cartService.addItem(
                userId,
                request.productId(),
                request.quantity())
        );
    }

    @PutMapping("/item/")
    public ResponseEntity<CartResponse> updateItem(
            @AuthenticationPrincipal Long userId,
            @Valid @RequestBody CartItemRequest request
    ){
        return ResponseEntity.ok(cartService.updateItem(
                userId,
                request.productId(),
                request.quantity()
        ));
    }

    @DeleteMapping("/item/")
    public  ResponseEntity<CartResponse> deleteItem(
            @AuthenticationPrincipal Long userId,
            @RequestBody @Positive Long productId
    ){
        return ResponseEntity.ok(cartService.deleteItem(
                userId,
                productId
        ));
    }

    @DeleteMapping("/empty/")
    public  ResponseEntity<Void> emptyCart(
            @AuthenticationPrincipal Long userId
    ){
        cartService.emptyCart(userId);
        return ResponseEntity.noContent().build();
    }



}
