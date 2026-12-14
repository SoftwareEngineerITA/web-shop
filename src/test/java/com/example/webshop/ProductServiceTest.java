package com.example.webshop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

/** Unit tests: plain Java, no Spring, very fast. */
class ProductServiceTest {

    private final ProductService service = new ProductService();

    @Test
    void findAllReturnsAllProducts() {
        assertThat(service.findAll()).hasSize(3);
    }

    @Test
    void findByIdReturnsTheProduct() {
        assertThat(service.findById(1).name()).isEqualTo("Keyboard");
    }

    @Test
    void findByIdThrowsForUnknownProduct() {
        assertThatThrownBy(() -> service.findById(99))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessage("Product 99 not found");
    }

    @Test
    void totalWithoutDiscountWhenSumIsUpTo100() {
        // 49.90 + 19.90 = 69.80
        assertThat(service.totalPrice(List.of(1L, 2L))).isEqualByComparingTo("69.80");
    }

    @Test
    void totalWithTenPercentDiscountWhenSumIsAbove100() {
        // 49.90 + 189.00 = 238.90 -> 10% off = 215.01
        assertThat(service.totalPrice(List.of(1L, 3L))).isEqualByComparingTo("215.01");
    }

    @Test
    void totalOfEmptyOrderIsZero() {
        assertThat(service.totalPrice(List.of())).isEqualByComparingTo("0.00");
    }

    @Test
    void repeatedIdIsCountedOncePerOccurrence() {
        // 2 x 49.90 = 99.80
        assertThat(service.totalPrice(List.of(1L, 1L))).isEqualByComparingTo("99.80");
    }

    @Test
    void discountAppliesToTheSumOfRepeatedIds() {
        // 3 x 49.90 = 149.70 -> 10% off = 134.73
        assertThat(service.totalPrice(List.of(1L, 1L, 1L))).isEqualByComparingTo("134.73");
    }

    @Test
    void totalThrowsWhenOrderContainsUnknownProduct() {
        assertThatThrownBy(() -> service.totalPrice(List.of(1L, 99L)))
                .isInstanceOf(ProductNotFoundException.class);
    }
}
