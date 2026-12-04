package com.jackops.rotavital.logistica.apresentacao;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.jackops.rotavital.atendimento.dados.SolicitacaoSangue;
import com.jackops.rotavital.atendimento.dados.SolicitacaoSangueRepository;
import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;
import com.jackops.rotavital.estoque.dados.Bolsa;
import com.jackops.rotavital.estoque.dados.BolsaRepository;
import com.jackops.rotavital.estoque.negocio.dominio.StatusBolsa;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@Sql(statements = {"DELETE FROM baixa_bolsa", "DELETE FROM bolsa", "DELETE FROM solicitacao_sangue"},
        executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class DespachoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private BolsaRepository bolsaRepository;

    @Autowired
    private SolicitacaoSangueRepository solicitacaoRepository;

    @Test
    void despachaComStatus201() throws Exception {
        bolsaRepository.save(Bolsa.builder()
                .identificador("BOLSA-DESPACHO-1")
                .tipoSanguineo(TipoSanguineo.O_NEGATIVO)
                .tipoComponente(TipoComponente.HEMACIAS)
                .dataColeta(LocalDate.now().minusDays(5))
                .dataValidade(LocalDate.now().plusDays(10))
                .volume(450)
                .status(StatusBolsa.DISPONIVEL)
                .build());
        Long id = solicitar(TipoSanguineo.B_NEGATIVO);

        mockMvc.perform(post("/api/despachos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"solicitacaoIds\": [" + id + "]}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alocacoes[0].tipoReceptor").value("B-"))
                .andExpect(jsonPath("$.alocacoes[0].bolsas[0].tipoDoador").value("O-"))
                .andExpect(jsonPath("$.alocacoes[0].status").value("ATENDIDA"))
                .andExpect(jsonPath("$.rota.tempoTotalMinutos").value(21));
    }

    @Test
    void semBolsaCompativelRespondeCom202() throws Exception {
        Long id = solicitar(TipoSanguineo.O_NEGATIVO);

        mockMvc.perform(post("/api/despachos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"solicitacaoIds\": [" + id + "]}"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.rota").doesNotExist());
    }

    @Test
    void semSolicitacaoRespondeCom400() throws Exception {
        mockMvc.perform(post("/api/despachos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"solicitacaoIds\": []}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void solicitacaoInexistenteRespondeCom404() throws Exception {
        mockMvc.perform(post("/api/despachos").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"solicitacaoIds\": [999999]}"))
                .andExpect(status().isNotFound());
    }

    private Long solicitar(TipoSanguineo tipo) {
        SolicitacaoSangue solicitacao = solicitacaoRepository.save(SolicitacaoSangue.builder()
                .nomeHospital("Hospital Getulio Vargas")
                .tipoSanguineo(tipo)
                .tipoComponente(TipoComponente.HEMACIAS)
                .quantidade(1)
                .build());
        return solicitacao.getId();
    }
}
