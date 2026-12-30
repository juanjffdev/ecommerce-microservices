package com.solenia.order_service.service;

import com.solenia.order_service.client.ProductClient;
import com.solenia.order_service.dto.CartItemResponse;
import com.solenia.order_service.dto.CartResponse;
import com.solenia.order_service.dto.ProductResponse;
import com.solenia.order_service.mapper.CartItemMapper;
import com.solenia.order_service.model.Cart;
import com.solenia.order_service.model.CartItem;
import com.solenia.order_service.repository.CartRepository;
import com.solenia.order_service.service.imp.CartServiceImp;
import lombok.RequiredArgsConstructor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CartServiceImplTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private CartItemMapper cartItemMapper;

    @Mock
    private ProductClient productClient;

    @InjectMocks
        private CartServiceImp cartService;


    private Long USER_ID_1 = 1L;

    private Long CART_ID_1 = 1L;

    private Long PRODUCT_ID_1 = 5L;

    private Long PRODUCT_ID_2 = 25L;

    private Cart CART_1 = Cart.builder()
                .cartId(CART_ID_1)
                .userId(USER_ID_1)
                .build();

    private CartItem ITEM_1 = CartItem.builder()
            .cartId(CART_ID_1)
            .productId(PRODUCT_ID_1)
            .productName("Mouse")
            .unitPrice(new BigDecimal(50000))
            .quantity(2)
            .build();

    private CartItem ITEM_1_ACTUALIZADO = CartItem.builder()
            .cartId(CART_ID_1)
            .productId(PRODUCT_ID_1)
            .productName("Mouse")
            .unitPrice(new BigDecimal(50000))
            .quantity(5)
            .build();

    private CartItem ITEM_2 = CartItem.builder()
            .cartId(CART_ID_1)
            .productId(PRODUCT_ID_2)
            .productName("Teclado")
            .unitPrice(new BigDecimal(100000))
            .quantity(2)
            .build();

    private ProductResponse PRODUCT_1 = new  ProductResponse(
            PRODUCT_ID_1,
            "Mouse",
            BigDecimal.valueOf(50000),
            100
    );

    private CartItemResponse mapper(CartItem item){
        return new CartItemResponse(
                item.getCartId(),
                item.getProductId(),
                item.getUnitPrice(),
                item.getQuantity()
        );
    }


    @Test //01 - getCart
    void getCart_cuandoNoexisteCarrito_devuelveCarritoVacio(){

        //Arrange
        Long userId = 1L;

        when(cartRepository.findCartByUserId(userId))
                .thenReturn(Optional.empty());

        //Act
        CartResponse response = cartService.getCart(userId);

        //Assert
        assertNotNull(response);
        assertNull(response.cartId());
        assertEquals(0, response.quantity());
        assertEquals(BigDecimal.ZERO, response.subtotal());
        assertTrue(response.items().isEmpty());

        verify(cartRepository, never()).create(anyLong());
        verify(cartRepository, never()).findAllByCartId(anyLong());
    }

    void getCart_cuandoHayCarrito_devuelveCarritoConItems(){

    }


    @Test //01 - getCart
    void getCart_conProductos_devuelveCarritoCalculado() {

        //Arrange
        when(cartRepository.findCartByUserId(USER_ID_1))
                .thenReturn(Optional.of(CART_1));

        when(cartRepository.findAllByCartId(CART_ID_1))
                .thenReturn(List.of(ITEM_1, ITEM_2));

        // ACT
        CartResponse response = cartService.getCart(USER_ID_1);

        // ASSERT
        assertEquals(CART_ID_1, response.cartId());
        assertEquals(Integer.valueOf(2), response.quantity());
        assertEquals(
                0,
                new BigDecimal("300000").compareTo(response.subtotal())
        );

        verify(cartRepository).findAllByCartId(CART_ID_1);
        verifyNoInteractions(productClient);
    }

    @Test //02 - AddItem
    void addItem_sinCarrito_creaCarritoYAgregaProducto() {
        // ARRANGE

        when(productClient.getProductById(PRODUCT_ID_1))
                .thenReturn(PRODUCT_1);

        when(cartRepository.findCartByUserId(USER_ID_1))
                .thenReturn(Optional.empty());

        when(cartRepository.create(USER_ID_1))
                .thenReturn(CART_ID_1);

        when(cartRepository.findCartItem(CART_ID_1, PRODUCT_ID_1))
                .thenReturn(Optional.empty());

        when(cartRepository.addItem(any(CartItem.class)))
                .thenReturn(1);

        when(cartRepository.findAllByCartId(CART_ID_1))
                .thenReturn(List.of(ITEM_1));

        // ACT
        CartResponse response = cartService.addItem(USER_ID_1, PRODUCT_ID_1, 2);

        // ASSERT
        assertEquals(Long.valueOf(CART_ID_1), response.cartId());
        assertEquals(Integer.valueOf(1), response.quantity());
        assertEquals(
                0,
                new BigDecimal("100000").compareTo(response.subtotal())
        );

        verify(cartRepository).create(USER_ID_1);
        verify(cartRepository).addItem(ITEM_1);
    }

    @Test // 03 - updateItem
    void updateItem_conCantidadDisponible_reemplazaCantidad() {

        // ARRANGE
        when(cartRepository.findCartByUserId(USER_ID_1))
                .thenReturn(Optional.of(CART_1));

        when(cartRepository.findCartItem(CART_ID_1, PRODUCT_ID_1))
                .thenReturn(Optional.of(ITEM_1));

        when(productClient.getProductById(PRODUCT_ID_1))
                .thenReturn(PRODUCT_1);

        when(cartRepository.updateItem(CART_ID_1, PRODUCT_ID_1, 5))
                .thenReturn(1);

        when(cartRepository.findAllByCartId(CART_ID_1))
                .thenReturn(List.of(ITEM_1_ACTUALIZADO));

        when(cartItemMapper.toResponseList(List.of(ITEM_1_ACTUALIZADO)))
                .thenReturn(List.of(mapper(ITEM_1_ACTUALIZADO)));

        // ACT
        CartResponse response = cartService.updateItem(USER_ID_1, PRODUCT_ID_1, 5);

        // ASSERT
        assertEquals(Integer.valueOf(1), response.quantity());
        assertEquals(
                Integer.valueOf(5),
                response.items().getFirst().quantity()
        );
        assertEquals(
                0,
                new BigDecimal("250000").compareTo(response.subtotal())
        );

        verify(cartRepository).updateItem(CART_ID_1, PRODUCT_ID_1, 5);
    }

    @Test // 04 - deleteItem
    void deleteItem_conProductoExistente_devuelveCarritoSinEseProducto() {

        // ARRANGE
        when(cartRepository.findCartByUserId(USER_ID_1))
                .thenReturn(Optional.of(CART_1));

        when(cartRepository.findCartItem(CART_ID_1, PRODUCT_ID_1))
                .thenReturn(Optional.of(ITEM_1));

        when(cartRepository.deleteItem(CART_ID_1, PRODUCT_ID_1))
                .thenReturn(1);

        when(cartRepository.findAllByCartId(CART_ID_1))
                .thenReturn(List.of(ITEM_2));

        when(cartItemMapper.toResponseList(List.of(ITEM_2)))
                .thenReturn(List.of(mapper(ITEM_2)));
        // ACT
        CartResponse response = cartService.deleteItem(USER_ID_1, PRODUCT_ID_1);

        // ASSERT
        assertEquals(Integer.valueOf(1), response.quantity());
        assertEquals(
                Long.valueOf(PRODUCT_ID_2),
                response.items().getFirst().productId()
        );
        assertEquals(
                0,
                new BigDecimal("200000").compareTo(response.subtotal())
        );

        verify(cartRepository).deleteItem(CART_ID_1, PRODUCT_ID_1);
        verifyNoInteractions(productClient);
    }

    @Test // 05 - emptyCart
    void emptyCart_conCarritoExistente_solicitaEliminarTodosLosItems() {

        // ARRANGE
        when(cartRepository.findCartByUserId(USER_ID_1))
                .thenReturn(Optional.of(CART_1));

        // ACT
        cartService.emptyCart(USER_ID_1);

        // ASSERT
        verify(cartRepository).emptyCart(CART_ID_1);
        verifyNoInteractions(productClient);
    }

}
