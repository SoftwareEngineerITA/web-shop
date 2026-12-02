package com.example.webshop;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class ProductService {

    static final BigDecimal DISCOUNT_THRESHOLD = new BigDecimal("100.00");
    static final BigDecimal DISCOUNT_FACTOR = new BigDecimal("0.90");

    private final List<Product> products = List.of(
            new Product(1, "Keyboard", new BigDecimal("49.90")),
            new Product(2, "Mouse", new BigDecimal("19.90")),
            new Product(3, "Monitor", new BigDecimal("189.00")));

    public List<Product> findAll() {
        return products;
    }

    public Product findById(long id) {
        return products.stream()
                .filter(p -> p.id() == id)
                .findFirst()
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    /** Sum of the prices; orders above 100.00 get a 10% discount. */
    public BigDecimal totalPrice(List<Long> productIds) {
        BigDecimal sum = productIds.stream()
                .map(this::findById)
                .map(Product::price)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (sum.compareTo(DISCOUNT_THRESHOLD) > 0) {
            sum = sum.multiply(DISCOUNT_FACTOR);
        }
        return sum.setScale(2, RoundingMode.HALF_UP);
    }
}
