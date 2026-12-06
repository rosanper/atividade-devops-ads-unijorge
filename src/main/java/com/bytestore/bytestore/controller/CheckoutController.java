package com.bytestore.bytestore.controller;

import com.bytestore.bytestore.dto.CheckoutResponse;
import com.bytestore.bytestore.service.CheckoutService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/carrinho")
public class CheckoutController {

    private final CheckoutService checkoutService;

    public CheckoutController(CheckoutService checkoutService) {
        this.checkoutService = checkoutService;
    }

    @PostMapping("/checkout")
    public ResponseEntity<CheckoutResponse> finalizarCompra() {
        return ResponseEntity.ok(checkoutService.finalizar());
    }
}
