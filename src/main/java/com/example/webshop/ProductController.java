package com.example.webshop;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ProductController {

    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping("/products")
    public List<Product> all() {
        return service.findAll();
    }

    @GetMapping("/products/{id}")
    public Product one(@PathVariable long id) {
        return service.findById(id);
    }

    @PostMapping("/orders/total")
    public OrderTotal total(@Valid @RequestBody OrderRequest request) {
        List<Long> ids = request.productIds() == null ? List.of() : request.productIds();
        return new OrderTotal(service.totalPrice(ids));
    }

    /**
     * Order payload. A missing, {@code null} or empty {@code productIds} is an empty order that
     * costs 0.00. An id may be repeated: every occurrence orders one more unit of that product.
     */
    public record OrderRequest(
            @Size(max = OrderRequest.MAX_PRODUCT_IDS, message = "must contain at most {max} product ids")
            List<@NotNull(message = "must not be null") Long> productIds) {

        public static final int MAX_PRODUCT_IDS = 100;
    }

    public record OrderTotal(BigDecimal total) {
    }
}
