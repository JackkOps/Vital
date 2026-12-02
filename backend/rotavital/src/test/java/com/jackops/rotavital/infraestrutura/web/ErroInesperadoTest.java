package com.jackops.rotavital.infraestrutura.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.jackops.rotavital.indicadores.negocio.aplicacao.dto.FiltroIndicadores;
import com.jackops.rotavital.indicadores.negocio.aplicacao.IndicadoresService;

@SpringBootTest
@AutoConfigureMockMvc
class ErroInesperadoTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private IndicadoresService indicadoresService;

    @Test
    void deveRetornar500ComMensagemUniformeParaFalhaInesperada() throws Exception {
        when(indicadoresService.consultar(any(FiltroIndicadores.class))).thenThrow(new IllegalStateException("falha simulada"));

        mockMvc.perform(get("/api/indicadores"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.mensagem").value("Erro interno no servidor"));
    }
}
