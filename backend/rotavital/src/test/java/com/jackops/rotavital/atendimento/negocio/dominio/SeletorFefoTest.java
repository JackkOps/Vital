package com.jackops.rotavital.atendimento.negocio.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;

/** Regra FEFO do serviço de domínio, com as mesmas bolsas do cenário Gherkin. */
class SeletorFefoTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 2);
    private static final LocalDate VALIDADE_MINIMA = HOJE.plusDays(1);

    private final SeletorFefo seletor = new SeletorFefo();

    private final List<BolsaCandidata> estoque = List.of(
            bolsa(1L, TipoSanguineo.O_NEGATIVO, 10),
            bolsa(2L, TipoSanguineo.O_NEGATIVO, 4),
            bolsa(3L, TipoSanguineo.O_POSITIVO, 2),
            bolsa(4L, TipoSanguineo.O_NEGATIVO, 6));

    @Test
    void escolheACompativelQueVencePrimeiro() {
        assertEquals(2L, seletor.escolher(estoque, requisicao(), VALIDADE_MINIMA).orElseThrow().bolsaId());
    }

    @Test
    void ignoraABolsaJaAlocada() {
        Requisicao requisicao = requisicao();
        requisicao.alocar(estoque.get(1), VALIDADE_MINIMA, HOJE.atStartOfDay());

        assertEquals(4L, seletor.escolher(estoque, requisicao, VALIDADE_MINIMA).orElseThrow().bolsaId());
    }

    @Test
    void ignoraBolsaQueVenceAntesDaValidadeMinima() {
        List<BolsaCandidata> soVencendo = List.of(bolsa(5L, TipoSanguineo.O_NEGATIVO, 0));

        assertTrue(seletor.escolher(soVencendo, requisicao(), VALIDADE_MINIMA).isEmpty());
    }

    @Test
    void empateDeValidadeFicaComOMenorId() {
        List<BolsaCandidata> empatadas = List.of(
                bolsa(9L, TipoSanguineo.O_NEGATIVO, 3),
                bolsa(8L, TipoSanguineo.O_NEGATIVO, 3));

        assertEquals(8L, seletor.escolher(empatadas, requisicao(), VALIDADE_MINIMA).orElseThrow().bolsaId());
    }

    private static Requisicao requisicao() {
        return Requisicao.reconstituir(1L, "Hospital da Restauracao", TipoSanguineo.O_NEGATIVO,
                TipoComponente.HEMACIAS, new Quantidade(2), NivelUrgencia.EMERGENCIA, StatusRequisicao.PENDENTE,
                LocalDateTime.of(2026, 12, 1, 8, 0), null, List.of());
    }

    private static BolsaCandidata bolsa(Long id, TipoSanguineo tipo, int diasParaVencer) {
        return new BolsaCandidata(id, tipo, TipoComponente.HEMACIAS, HOJE.plusDays(diasParaVencer));
    }
}
