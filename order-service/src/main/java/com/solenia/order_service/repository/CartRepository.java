package com.solenia.order_service.repository;

import com.solenia.order_service.model.Cart;
import com.solenia.order_service.model.CartItem;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.BeanPropertySqlParameterSource;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class CartRepository {

    private final JdbcTemplate jdbcTemplate;
    //No hace falta injectar jdbcTemplate porque namedParemeterJdcbTemplate
    // envuelve a una instancia de jdbcTemplate y tiene un método para acceder a ella directamente
    private final NamedParameterJdbcTemplate namedJdbc;

    //De esta manera se genera una sola vez la instancia CART_ROW_MAPPER y puede ser utilizada en
    //toda la clase en vez de estar instanciando en cada llamada.
    private static final RowMapper<Cart> CART_ROW_MAPPER = new BeanPropertyRowMapper<>(Cart.class);

    private static final RowMapper<CartItem> CART_ITEM_ROW_MAPPER = new BeanPropertyRowMapper<>(CartItem.class);



    public Optional<Cart> findCartByUserId(Long userId){
        var sql = """
                SELECT cart_id, user_id, created_at
                FROM carts
                WHERE user_id = :userId
                """;
        return namedJdbc.query(sql,Map.of("userId",userId),CART_ROW_MAPPER).stream().findFirst();
    }

    public Optional<CartItem> findCartItem(Long cartId, Long productId){

        var sql = """
                SELECT id, cart_id,product_id,product_name,unit_price,quantity
                FROM cart_items
                WHERE cart_id = :cartId AND product_id = :productId
                """;
        return namedJdbc.query(sql,
                        Map.of("cartId",cartId,"productId",productId),
                        CART_ITEM_ROW_MAPPER)
                .stream()
                .findFirst();
    }

    public List<CartItem> findAllByCartId(Long cartId){

        var sql = """
                SELECT id, cart_id, product_id, product_name, unit_price, quantity
                FROM cart_items
                WHERE cart_id = :cartId
                """;

        return namedJdbc.query(sql,Map.of("cartId",cartId),CART_ITEM_ROW_MAPPER);
    }


    public Long create(Long userId) {

        var params = new MapSqlParameterSource("userId", userId);

        var keys = new GeneratedKeyHolder();

        int rows = namedJdbc.update(
                "INSERT INTO carts (user_id) VALUES (:userId)",
                params,
                keys
        );

        Number id = keys.getKey();

        if (rows != 1 || id == null) {
            throw new IllegalStateException("No se pudo crear el carrito");
        }
        return id.longValue();
    }


    public int addItem(CartItem cartItem){
        var sql = """
                INSERT INTO cart_items (cart_id,product_id,product_name,unit_price,quantity)
                VALUES(:cartId, :productId, :productName, :unitPrice, :quantity)
                """;

        var params = new BeanPropertySqlParameterSource(cartItem);

        return namedJdbc.update(sql,params);
    }

    public int updateItem(Long cartId, Long productId, Integer quantity){

        var sql = """
                UPDATE cart_items
                SET quantity = :quantity
                WHERE cart_id = :cartId AND product_id = :productId
                """;

        var params = new MapSqlParameterSource()
                .addValue("quantity",quantity)
                .addValue("cartId",cartId)
                .addValue("productId",productId);

        return namedJdbc.update(sql,params);
    }

    public int deleteItem(Long cartId, Long productId){
        var sql= """
                DELETE FROM cart_items
                WHERE cart_id = :cartId AND product_id = :productId
                """;
        return namedJdbc.update(sql,Map.of(
                "cartId",cartId,
                "productId",productId));
    }

    public int emptyCart (Long cartId){
        var sql = """
                DELETE FROM cart_items
                WHERE cart_id = :cartId
                """;

        return namedJdbc.update(sql, Map.of("cartId",cartId));
    }

}
