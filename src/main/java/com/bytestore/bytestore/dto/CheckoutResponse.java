package com.bytestore.bytestore.dto;

import java.math.BigDecimal;

public record CheckoutResponse(String status, BigDecimal valorTotal) {
}
