package com.bytestore.bytestore.controller;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Com a falha simulada ligada (incidente da Prática 5), o checkout deve responder 500.
 */
@SpringBootTest(properties = {
        "bytestore.falha-checkout=true",
        "bytestore.falha-atraso-ms=0"
})
@AutoConfigureMockMvc
class CheckoutFalhaSimuladaTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void deveRetornarErro500QuandoFalhaSimuladaEstaAtiva() throws Exception {

        mockMvc.perform(post("/api/carrinho/checkout"))
                .andExpect(status().isInternalServerError());
    }
}
