package com.solenia.order_service.service.imp;

import com.solenia.order_service.client.ProductClient;
import com.solenia.order_service.dto.CartItemResponse;
import com.solenia.order_service.dto.CartResponse;
import com.solenia.order_service.dto.ProductResponse;
import com.solenia.order_service.mapper.CartItemMapper;
import com.solenia.order_service.model.Cart;
import com.solenia.order_service.model.CartItem;
import com.solenia.order_service.repository.CartRepository;
import com.solenia.order_service.service.CartService;
import jakarta.validation.constraints.Null;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CartServiceImp implements CartService {

    private final CartRepository cartRepository;

    private final CartItemMapper cartItemMapper;

    private final ProductClient productClient;

    @Override
    /*Recibe el cartId del usuario y busca el carrito asociado en la tabla carts
    con el cartId del carrito devuelve una lista de todos los items asociados.
    Si no existe carrito devuelve una lista vacia.*/
    public CartResponse getCart(Long userId) {

        Optional<Cart> cart = cartRepository.findCartByUserId(userId);

        if (cart.isEmpty()){
            return new CartResponse(
                    null,
                    0,
                    BigDecimal.ZERO,
                    List.of()
            );
        }
        return cartResponse(cart.get().getCartId());
    }


    @Override
    @Transactional
    //Agrega un item a un carrito, si el carrito no existe crea uno
    public CartResponse addItem(Long userId,Long productId, Integer quantity) {

        //1 Obtenemos los datos del producto de la tabla producto con idProducto
        //Si falla la peticion http el metodo lanza una excepcion
        ProductResponse product = productClient.getProductById(productId);

        //Validación cantidad disponible
        if (quantity > product.cantidad()) {
            throw new RuntimeException("Cantidad no disponble");
        }

        //2 Obtenemos el cartId del carrito de la tabla cart con el cartId del usuario
        Long cartId;
        Optional<Cart> cart = cartRepository.findCartByUserId(userId);

        // Si no existe un carrito asociado al usuario se crea un nuevo carrito y se guarda el cartId
        if (cart.isEmpty()) {
            cartId = cartRepository.create(userId);
        } else {
            cartId = cart.get().getCartId();
        }


        //3 Verificamos si ya existe el producto en el carrito o no
        Optional<CartItem> item = cartRepository.findCartItem(cartId, productId);

        //4 Si no existe se crea newitem y se agrega a la tabla cart_items
        if (item.isEmpty()) {
            CartItem newItem = CartItem.builder()
                    .cartId(cartId)
                    .productId(productId)
                    .productName(product.nombreProducto())
                    .unitPrice(product.precio())
                    .quantity(quantity)
                    .build();

            // Agregamos el producto al carrito
            if (cartRepository.addItem(newItem)==0){
                throw new RuntimeException("No se pudo agregar el producto al carrito");
            }

        }else {
        // Si ya existe el item se debe modificar la cantidad en cart_items
            int newQuantity = item.get().getQuantity() + quantity;
            if( newQuantity > product.cantidad()){
                throw new RuntimeException("Cantidad no disponble");
            }

            // Actualizamos la cantidad en la tabla cart_item
            if(cartRepository.updateItem(cartId,productId,newQuantity)==0){
                throw new RuntimeException("No se pudo agregar el producto al carrito");
            }
        }

        //5 Devolvermos un cartResponse con el carrito actualizado.
        return cartResponse(cartId);
    }


    @Override
    // Actualiza la cantidad de un producto del carrito
    public CartResponse updateItem(Long userId,Long productId, Integer quantity) {

        Optional<Cart> cart = cartRepository.findCartByUserId(userId);

        if (cart.isEmpty()){
            throw new RuntimeException("No existe un carrito asociado a este usuario");
        }
        long cartId = cart.get().getCartId();
        Optional<CartItem> item = cartRepository.findCartItem(cartId,productId);

        if (item.isEmpty()){
            throw new RuntimeException("Este producto no existe en el carrito");
        }

        ProductResponse product = productClient.getProductById(productId);

        if (quantity > product.cantidad()){
            throw new RuntimeException("Stock no disponible");
        }
        if (cartRepository.updateItem(cartId,productId,quantity)==0){
            throw new RuntimeException("No se pudo actualizar el producto en la base de datos");
        }
        return cartResponse(cartId);
    }

    @Override
    // Elimina un producto del carrito
    public CartResponse deleteItem(Long userId,Long productId) {
        Optional<Cart> cart = cartRepository.findCartByUserId(userId);

        if(cart.isEmpty()){
            throw new RuntimeException("No existe carrito asociado a este usuario");
        }
        long cartId = cart.get().getCartId();

        Optional<CartItem> item = cartRepository.findCartItem(cartId,productId);

        if (item.isEmpty()){
            throw new RuntimeException("No existe el producto en el carrito o ya ha sido eliminado");
        }

        if (cartRepository.deleteItem(cartId,productId)==0){
            throw new RuntimeException("No se pudo eliminar el producto del carrito");
        }
        return cartResponse(cartId);
    }

    @Override
    public void emptyCart(Long userId) {

        Optional<Cart> cart = cartRepository.findCartByUserId(userId);

        if(cart.isEmpty()){
            throw new RuntimeException("No existe carrito asociado a este usuario");
        }
        long cartId = cart.get().getCartId();

        cartRepository.emptyCart(cartId);
    }

    public CartResponse cartResponse (Long cartId){

        List<CartItem> items = cartRepository.findAllByCartId(cartId);

        BigDecimal subtotal = items.stream()
                .map(item1 -> item1.getUnitPrice().multiply(BigDecimal.valueOf(item1.getQuantity())))
                .reduce(BigDecimal.ZERO,BigDecimal::add);

        return new CartResponse(
                cartId,
                items.size(),
                subtotal,
                cartItemMapper.toResponseList(items)
        );
    }
}
