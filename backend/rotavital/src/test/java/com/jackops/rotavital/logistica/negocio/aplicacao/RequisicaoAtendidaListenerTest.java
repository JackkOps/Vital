package com.jackops.rotavital.logistica.negocio.aplicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.time.LocalDate;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.jackops.rotavital.atendimento.dados.SolicitacaoSangue;
import com.jackops.rotavital.atendimento.dados.SolicitacaoSangueRepository;
import com.jackops.rotavital.atendimento.negocio.aplicacao.AlocacaoBolsaService;
import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;
import com.jackops.rotavital.estoque.dados.Bolsa;
import com.jackops.rotavital.estoque.dados.BolsaRepository;
import com.jackops.rotavital.estoque.negocio.dominio.StatusBolsa;
import com.jackops.rotavital.infraestrutura.historico.PilhaHistorico;

/**
 * Evento de domínio entre contextos: quando o Atendimento completa uma requisição, a
 * Logística recebe RequisicaoAtendida depois do commit. Sem @Transactional no teste,
 * para a transação da alocação ser confirmada e o listener rodar.
 */
@SpringBootTest
class RequisicaoAtendidaListenerTest {

    @Autowired
    private AlocacaoBolsaService alocacaoBolsaService;

    @Autowired
    private SolicitacaoSangueRepository solicitacaoRepository;

    @Autowired
    private BolsaRepository bolsaRepository;

    @Autowired
    private PilhaHistorico pilhaHistorico;

    @BeforeEach
    @AfterEach
    void limpar() {
        bolsaRepository.deleteAll();
        solicitacaoRepository.deleteAll();
        pilhaHistorico.limpar();
    }

    @Test
    void logisticaRecebeOEventoQuandoARequisicaoFicaAtendida() {
        Long requisicaoId = requisicao(2);
        bolsa("EVT-1");
        bolsa("EVT-2");

        alocacaoBolsaService.alocarBolsaCompativel(requisicaoId);
        assertNotEquals(mensagemEsperada(requisicaoId), pilhaHistorico.topo());

        alocacaoBolsaService.alocarBolsaCompativel(requisicaoId);
        assertEquals(mensagemEsperada(requisicaoId), pilhaHistorico.topo());
    }

    private static String mensagemEsperada(Long requisicaoId) {
        return "Solicitação " + requisicaoId + " atendida: entrega de 2 bolsa(s) para Hospital Getulio Vargas"
                + " pronta para rota";
    }

    private Long requisicao(int quantidade) {
        return solicitacaoRepository.save(SolicitacaoSangue.builder()
                .nomeHospital("Hospital Getulio Vargas")
                .tipoSanguineo(TipoSanguineo.A_POSITIVO)
                .tipoComponente(TipoComponente.HEMACIAS)
                .quantidade(quantidade)
                .build()).getId();
    }

    private void bolsa(String identificador) {
        bolsaRepository.save(Bolsa.builder()
                .identificador(identificador)
                .tipoSanguineo(TipoSanguineo.O_POSITIVO)
                .tipoComponente(TipoComponente.HEMACIAS)
                .dataColeta(LocalDate.now().minusDays(2))
                .dataValidade(LocalDate.now().plusDays(20))
                .volume(300)
                .status(StatusBolsa.DISPONIVEL)
                .build());
    }
}
