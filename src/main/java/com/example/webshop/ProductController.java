package com.example.webshop;

import java.math.BigDecimal;
import java.util.List;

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
    public OrderTotal total(@RequestBody OrderRequest request) {
        List<Long> ids = request.productIds() == null ? List.of() : request.productIds();
        return new OrderTotal(service.totalPrice(ids));
    }

    public record OrderRequest(List<Long> productIds) {
    }

    public record OrderTotal(BigDecimal total) {
    }
}
