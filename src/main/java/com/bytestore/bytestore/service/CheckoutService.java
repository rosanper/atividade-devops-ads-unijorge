package com.bytestore.bytestore.service;

import com.bytestore.bytestore.dto.CheckoutResponse;
import com.bytestore.bytestore.entity.Carrinho;
import com.bytestore.bytestore.repository.CarrinhoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

@Service
public class CheckoutService {

    private static final Logger log = LoggerFactory.getLogger(CheckoutService.class);

    private final CarrinhoRepository carrinhoRepository;
    private final boolean falhaSimulada;
    private final long atrasoFalhaMs;

    public CheckoutService(
            CarrinhoRepository carrinhoRepository,
            @Value("${bytestore.falha-checkout:false}") boolean falhaSimulada,
            @Value("${bytestore.falha-atraso-ms:2000}") long atrasoFalhaMs) {

        this.carrinhoRepository = carrinhoRepository;
        this.falhaSimulada = falhaSimulada;
        this.atrasoFalhaMs = atrasoFalhaMs;
    }

    public CheckoutResponse finalizar() {

        log.atInfo()
                .addKeyValue("action", "checkout")
                .log("Checkout iniciado");

        // Falha controlada para a simulação de incidente (Prática 5):
        // ativada com BYTESTORE_FALHA_CHECKOUT=true
        if (falhaSimulada) {
            simularLentidao();

            log.atError()
                    .addKeyValue("action", "checkout")
                    .addKeyValue("error_code", "DB_TIMEOUT")
                    .log("Falha na comunicação com o banco de dados");

            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Falha na comunicação com o banco de dados");
        }

        Carrinho carrinho = carrinhoRepository.findFirstByOrderByIdAsc();

        if (carrinho == null || carrinho.getItens().isEmpty()) {
            log.atWarn()
                    .addKeyValue("action", "checkout")
                    .addKeyValue("error_code", "CARRINHO_VAZIO")
                    .log("Checkout recusado: carrinho vazio");

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Carrinho vazio");
        }

        BigDecimal total = carrinho.getValorTotal();
        carrinhoRepository.delete(carrinho);

        // Não registrar valores financeiros ou dados do carrinho nos logs.
        log.atInfo()
                .addKeyValue("action", "checkout")
                .log("Checkout concluído");

        return new CheckoutResponse("CONCLUIDO", total);
    }

    private void simularLentidao() {
        try {
            Thread.sleep(atrasoFalhaMs);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
