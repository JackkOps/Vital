package com.jackops.rotavital.logistica.negocio.aplicacao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.jackops.rotavital.atendimento.dados.SolicitacaoSangue;
import com.jackops.rotavital.atendimento.dados.SolicitacaoSangueRepository;
import com.jackops.rotavital.atendimento.negocio.aplicacao.dto.RespostaAlocacaoLote;
import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;
import com.jackops.rotavital.estoque.dados.Bolsa;
import com.jackops.rotavital.estoque.dados.BolsaRepository;
import com.jackops.rotavital.estoque.negocio.dominio.StatusBolsa;
import com.jackops.rotavital.logistica.negocio.aplicacao.dto.DespachoRequest;
import com.jackops.rotavital.logistica.negocio.aplicacao.dto.DespachoResponse;
import com.jackops.rotavital.logistica.negocio.aplicacao.dto.LocalRedeResponse;

/**
 * Integração da Unidade 2 em Java: dado o pedido, aloca a bolsa compatível (matriz
 * ABO/Rh), priorizada por validade (lista FEFO), consultando o estoque pelo índice
 * hash, e calcula a rota (vizinho mais próximo). Usa a rede da migration V4.
 */
@SpringBootTest
@Transactional
@Sql(statements = {"DELETE FROM baixa_bolsa", "DELETE FROM bolsa", "DELETE FROM solicitacao_sangue"},
        executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class DespachoServiceTest {

    private static final long HEMOPE = 1;
    private static final long RESTAURACAO = 2;
    private static final long JAYME = 3;
    private static final long AGAMENON = 4;
    private static final long GETULIO = 5;

    @Autowired
    private DespachoService despachoService;

    @Autowired
    private BolsaRepository bolsaRepository;

    @Autowired
    private SolicitacaoSangueRepository solicitacaoRepository;

    /**
     * A+ pede 2 bolsas de hemácias. A B+ vence antes mas é incompatível, a A+ vence
     * hoje (antes da validade mínima) e a de plasma é de outro componente: vão a O+
     * (5 dias) e a O- (8 dias), não a O- de 30 dias.
     */
    @Test
    void alocaCompativeisPorValidadeECalculaARota() {
        Long incompativel = bolsa(TipoSanguineo.B_POSITIVO, TipoComponente.HEMACIAS, 3);
        Long vencendo = bolsa(TipoSanguineo.A_POSITIVO, TipoComponente.HEMACIAS, 0);
        bolsa(TipoSanguineo.A_POSITIVO, TipoComponente.PLASMA, 4);
        Long oPositivo = bolsa(TipoSanguineo.O_POSITIVO, TipoComponente.HEMACIAS, 5);
        Long oNegativoPerto = bolsa(TipoSanguineo.O_NEGATIVO, TipoComponente.HEMACIAS, 8);
        Long oNegativoLonge = bolsa(TipoSanguineo.O_NEGATIVO, TipoComponente.HEMACIAS, 30);
        SolicitacaoSangue pedido = solicitar("Hospital Getulio Vargas", TipoSanguineo.A_POSITIVO, 2);

        DespachoResponse resposta = despachoService.despachar(new DespachoRequest(List.of(pedido.getId()), null, null));

        RespostaAlocacaoLote lote = resposta.alocacoes().get(0);
        assertEquals(List.of(oPositivo, oNegativoPerto),
                lote.bolsas().stream().map(RespostaAlocacaoLote.BolsaAlocada::bolsaId).toList());
        assertEquals(0, lote.faltam());
        assertEquals("ATENDIDA", lote.status());
        assertEquals(StatusBolsa.ALOCADA, bolsaRepository.findById(oPositivo).orElseThrow().getStatus());
        assertEquals(StatusBolsa.DISPONIVEL, bolsaRepository.findById(oNegativoLonge).orElseThrow().getStatus());
        assertEquals(StatusBolsa.DISPONIVEL, bolsaRepository.findById(incompativel).orElseThrow().getStatus());
        assertEquals(StatusBolsa.DISPONIVEL, bolsaRepository.findById(vencendo).orElseThrow().getStatus());

        // Saída padrão no hemocentro; via Agamenon (12 + 9) é mais rápido que via Restauração (8 + 14).
        assertEquals(List.of(HEMOPE, AGAMENON, GETULIO), ids(resposta.rota().caminho()));
        assertEquals(21, resposta.rota().tempoTotalMinutos());
        assertTrue(resposta.rota().cumpreJanela());
    }

    @Test
    void umVeiculoAtendeDuasSolicitacoesPeloVizinhoMaisProximo() {
        bolsa(TipoSanguineo.O_NEGATIVO, TipoComponente.HEMACIAS, 10);
        bolsa(TipoSanguineo.O_NEGATIVO, TipoComponente.HEMACIAS, 12);
        SolicitacaoSangue getulio = solicitar("Hospital Getulio Vargas", TipoSanguineo.O_NEGATIVO, 1);
        SolicitacaoSangue jayme = solicitar("Hospital Jayme da Fonte", TipoSanguineo.O_NEGATIVO, 1);

        DespachoResponse resposta = despachoService.despachar(
                new DespachoRequest(List.of(getulio.getId(), jayme.getId()), HEMOPE, null));

        // Jayme está a 10 min do HEMOPE e Getúlio a 21: Jayme primeiro, depois Getúlio via Restauração.
        assertEquals(List.of(HEMOPE, JAYME, RESTAURACAO, GETULIO), ids(resposta.rota().caminho()));
        assertEquals(JAYME, resposta.rota().entregas().get(0).localId());
        assertEquals(30, resposta.rota().tempoTotalMinutos());
        assertEquals("Bolsas alocadas e rota calculada.", resposta.mensagem());
    }

    @Test
    void semBolsaCompativelNaoCalculaRota() {
        bolsa(TipoSanguineo.O_POSITIVO, TipoComponente.HEMACIAS, 10);
        SolicitacaoSangue pedido = solicitar("Hospital Getulio Vargas", TipoSanguineo.O_NEGATIVO, 1);

        DespachoResponse resposta = despachoService.despachar(new DespachoRequest(List.of(pedido.getId()), null, null));

        assertNull(resposta.rota());
        assertTrue(resposta.alocacoes().get(0).bolsas().isEmpty());
        assertEquals("PENDENTE", resposta.alocacoes().get(0).status());
    }

    @Test
    void estoqueInsuficienteAlocaOQueHaEAvisa() {
        Long unica = bolsa(TipoSanguineo.O_NEGATIVO, TipoComponente.HEMACIAS, 10);
        SolicitacaoSangue pedido = solicitar("Hospital Getulio Vargas", TipoSanguineo.AB_POSITIVO, 3);

        DespachoResponse resposta = despachoService.despachar(new DespachoRequest(List.of(pedido.getId()), null, null));

        RespostaAlocacaoLote lote = resposta.alocacoes().get(0);
        assertEquals(unica, lote.bolsas().get(0).bolsaId());
        assertEquals(2, lote.faltam());
        assertEquals("EM_ATENDIMENTO", lote.status());
        assertTrue(resposta.mensagem().startsWith("Rota calculada; alguma solicitação"));
    }

    @Test
    void hospitalSemTrechoRodoviarioNaoTemRota() {
        bolsa(TipoSanguineo.O_NEGATIVO, TipoComponente.HEMACIAS, 10);
        SolicitacaoSangue pedido = solicitar("Hospital Sao Lucas (Fernando de Noronha)", TipoSanguineo.O_NEGATIVO, 1);

        ResponseStatusException erro = assertThrows(ResponseStatusException.class,
                () -> despachoService.despachar(new DespachoRequest(List.of(pedido.getId()), null, null)));
        assertEquals(RotaService.SEM_ROTA, erro.getStatusCode());
    }

    private Long bolsa(TipoSanguineo tipo, TipoComponente componente, int diasParaVencer) {
        return bolsaRepository.save(Bolsa.builder()
                .identificador("BOLSA-U2-" + java.util.UUID.randomUUID())
                .tipoSanguineo(tipo)
                .tipoComponente(componente)
                .dataColeta(LocalDate.now().minusDays(20))
                .dataValidade(LocalDate.now().plusDays(diasParaVencer))
                .volume(450)
                .status(StatusBolsa.DISPONIVEL)
                .build()).getId();
    }

    private SolicitacaoSangue solicitar(String hospital, TipoSanguineo tipo, int quantidade) {
        return solicitacaoRepository.save(SolicitacaoSangue.builder()
                .nomeHospital(hospital)
                .tipoSanguineo(tipo)
                .tipoComponente(TipoComponente.HEMACIAS)
                .quantidade(quantidade)
                .build());
    }

    private List<Long> ids(List<LocalRedeResponse> locais) {
        return locais.stream().map(LocalRedeResponse::id).toList();
    }
}
