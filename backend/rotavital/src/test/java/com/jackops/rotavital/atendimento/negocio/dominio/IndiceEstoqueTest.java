package com.jackops.rotavital.atendimento.negocio.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;

/**
 * Índice hash de estoque: os mesmos casos do testar_indice_hash e do
 * testar_alocacao_integrada do C (matriz ABO/Rh + hash + FEFO).
 */
class IndiceEstoqueTest {

    private static final LocalDate VALIDADE_MINIMA = LocalDate.of(2026, 12, 3);

    @Test
    void hashPolinomialIgualAoDoCEAoDaString() {
        assertEquals(0, IndiceEstoque.hash(""));
        assertEquals(97 * 31 + 98, IndiceEstoque.hash("ab"));
        assertEquals("O_NEGATIVO|HEMACIAS".hashCode(), IndiceEstoque.hash("O_NEGATIVO|HEMACIAS"));
    }

    @Test
    void capacidadeInvalidaERecusada() {
        assertThrows(IllegalArgumentException.class, () -> new IndiceEstoque(0));
    }

    @Test
    void dobraACapacidadeQuandoPassaDeTresQuartos() {
        IndiceEstoque indice = new IndiceEstoque(2);

        indice.inserir(bolsa(1L, TipoSanguineo.O_NEGATIVO, TipoComponente.HEMACIAS, 10));
        assertEquals(2, indice.capacidade());
        indice.inserir(bolsa(2L, TipoSanguineo.A_POSITIVO, TipoComponente.HEMACIAS, 10));
        assertEquals(4, indice.capacidade());
        indice.inserir(bolsa(3L, TipoSanguineo.B_NEGATIVO, TipoComponente.PLASMA, 10));
        indice.inserir(bolsa(4L, TipoSanguineo.O_NEGATIVO, TipoComponente.PLASMA, 10));
        assertEquals(8, indice.capacidade());
        assertEquals(4, indice.quantidadeChaves());

        // Mesma chave: entra na lista que já existe.
        indice.inserir(bolsa(5L, TipoSanguineo.O_NEGATIVO, TipoComponente.HEMACIAS, 3));
        assertEquals(4, indice.quantidadeChaves());

        ListaFefo oNegativo = indice.buscar(TipoSanguineo.O_NEGATIVO, TipoComponente.HEMACIAS);
        assertEquals(2, oNegativo.tamanho());
        assertEquals(5L, oNegativo.paraVetor()[0].bolsaId());
        assertEquals(1, indice.buscar(TipoSanguineo.A_POSITIVO, TipoComponente.HEMACIAS).tamanho());
        assertEquals(1, indice.buscar(TipoSanguineo.B_NEGATIVO, TipoComponente.PLASMA).tamanho());
        assertEquals(1, indice.buscar(TipoSanguineo.O_NEGATIVO, TipoComponente.PLASMA).tamanho());
        assertNull(indice.buscar(TipoSanguineo.AB_POSITIVO, TipoComponente.HEMACIAS));
        assertNull(indice.buscar(TipoSanguineo.O_NEGATIVO, TipoComponente.PLAQUETAS));
    }

    @Test
    void todasAsChavesPossiveisContinuamAcessiveisDepoisDasDobras() {
        IndiceEstoque indice = new IndiceEstoque(1);
        long id = 1;
        for (TipoSanguineo tipo : TipoSanguineo.values()) {
            for (TipoComponente componente : TipoComponente.values()) {
                indice.inserir(bolsa(id++, tipo, componente, 10));
            }
        }
        assertEquals(32, indice.quantidadeChaves());
        assertEquals(64, indice.capacidade());
        for (TipoSanguineo tipo : TipoSanguineo.values()) {
            for (TipoComponente componente : TipoComponente.values()) {
                assertEquals(1, indice.buscar(tipo, componente).tamanho());
            }
        }
    }

    /**
     * Requisição A+ de hemácias: a B+ vence antes, mas é incompatível; a A+ de
     * plasma é de outro componente; a A+ de hemácias vence antes da validade mínima.
     */
    @Test
    void alocaACompativelQueVencePrimeiroEARetiraDoIndice() {
        IndiceEstoque indice = IndiceEstoque.com(List.of(
                bolsa(1L, TipoSanguineo.O_NEGATIVO, TipoComponente.HEMACIAS, 30),
                bolsa(2L, TipoSanguineo.O_NEGATIVO, TipoComponente.HEMACIAS, 8),
                bolsa(3L, TipoSanguineo.O_POSITIVO, TipoComponente.HEMACIAS, 5),
                bolsa(4L, TipoSanguineo.A_POSITIVO, TipoComponente.HEMACIAS, 2),
                bolsa(5L, TipoSanguineo.A_POSITIVO, TipoComponente.PLASMA, 4),
                bolsa(6L, TipoSanguineo.B_POSITIVO, TipoComponente.HEMACIAS, 4)));
        Requisicao aPositivo = requisicao(TipoSanguineo.A_POSITIVO);

        assertEquals(3L, indice.alocar(aPositivo, VALIDADE_MINIMA).bolsaId());
        assertEquals(2L, indice.alocar(aPositivo, VALIDADE_MINIMA).bolsaId());
        assertEquals(1L, indice.alocar(aPositivo, VALIDADE_MINIMA).bolsaId());
        assertNull(indice.alocar(aPositivo, VALIDADE_MINIMA));

        assertEquals(0, indice.buscar(TipoSanguineo.O_NEGATIVO, TipoComponente.HEMACIAS).tamanho());
        assertEquals(1, indice.buscar(TipoSanguineo.B_POSITIVO, TipoComponente.HEMACIAS).tamanho());

        // O- só recebe O-: a B+ e a A+ que sobraram não servem.
        assertNull(indice.alocar(requisicao(TipoSanguineo.O_NEGATIVO), LocalDate.of(2026, 12, 1)));
        // AB+ aceita qualquer doador: leva a A+ que a A+ recusou pela validade.
        assertEquals(4L, indice.alocar(requisicao(TipoSanguineo.AB_POSITIVO), LocalDate.of(2026, 12, 1)).bolsaId());
    }

    private static Requisicao requisicao(TipoSanguineo receptor) {
        return Requisicao.reconstituir(1L, "Hospital da Restauracao", receptor, TipoComponente.HEMACIAS,
                new Quantidade(3), NivelUrgencia.URGENTE, StatusRequisicao.PENDENTE,
                LocalDateTime.of(2026, 12, 1, 8, 0), null, List.of());
    }

    private static BolsaCandidata bolsa(Long id, TipoSanguineo tipo, TipoComponente componente, int diaDoMes) {
        return new BolsaCandidata(id, tipo, componente, LocalDate.of(2026, 12, 1).plusDays(diaDoMes - 1L));
    }
}
