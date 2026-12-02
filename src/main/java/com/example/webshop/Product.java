package com.example.webshop;

import java.math.BigDecimal;

public record Product(long id, String name, BigDecimal price) {
}
