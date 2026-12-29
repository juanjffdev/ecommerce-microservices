package com.solenia.order_service.client;

import com.solenia.order_service.dto.ProductResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
@Component
public class ProductClient {

    private final RestClient restClient;

    public ProductClient(RestClient.Builder builder, @Value("${client.product.base-url}") String productServiceUrl){
        this.restClient = builder.baseUrl(productServiceUrl).build();
    }

    public ProductResponse getProductById(Long productId){
        return restClient.get()
                .uri("/api/productos/buscar/id/{idProducto}",productId)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
                    throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado con ID: " + productId);
                })
                .body(ProductResponse.class);
    }
}
