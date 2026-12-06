package com.bytestore.bytestore.controller;

import com.bytestore.bytestore.entity.Produto;
import com.bytestore.bytestore.repository.CarrinhoRepository;
import com.bytestore.bytestore.repository.ProdutoRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CheckoutControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CarrinhoRepository carrinhoRepository;

    @Autowired
    private ProdutoRepository produtoRepository;

    @BeforeEach
    void configurar() {
        carrinhoRepository.deleteAll();
        produtoRepository.deleteAll();
    }

    @Test
    void deveFinalizarCompraEEsvaziarCarrinho() throws Exception {

        Produto produto = new Produto();
        produto.setNome("Teclado");
        produto.setDescricao("Teclado para testes");
        produto.setPreco(new java.math.BigDecimal("150.00"));
        Produto salvo = produtoRepository.save(produto);

        String request = String.format("""
                {
                    "produtoId": %d,
                    "quantidade": 2
                }
                """, salvo.getId());

        mockMvc.perform(post("/api/carrinho/itens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/carrinho/checkout"))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Request-Id"))
                .andExpect(jsonPath("$.status").value("CONCLUIDO"))
                .andExpect(jsonPath("$.valorTotal").value(300.00));
    }

    @Test
    void deveRecusarCheckoutComCarrinhoVazio() throws Exception {

        mockMvc.perform(post("/api/carrinho/checkout"))
                .andExpect(status().isBadRequest());
    }
}
