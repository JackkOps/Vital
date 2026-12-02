package com.jackops.rotavital.compartilhado.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Objeto de valor TipoSanguineo: Java puro, sem Spring e sem banco. */
class TipoSanguineoTest {

    /** Doadores aceitos por cada receptor (tabela de compatibilidade de hemácias). */
    private static final Map<TipoSanguineo, Set<TipoSanguineo>> DOADORES_ACEITOS = Map.of(
            TipoSanguineo.O_NEGATIVO, EnumSet.of(TipoSanguineo.O_NEGATIVO),
            TipoSanguineo.O_POSITIVO, EnumSet.of(TipoSanguineo.O_NEGATIVO, TipoSanguineo.O_POSITIVO),
            TipoSanguineo.A_NEGATIVO, EnumSet.of(TipoSanguineo.O_NEGATIVO, TipoSanguineo.A_NEGATIVO),
            TipoSanguineo.A_POSITIVO, EnumSet.of(TipoSanguineo.O_NEGATIVO, TipoSanguineo.O_POSITIVO,
                    TipoSanguineo.A_NEGATIVO, TipoSanguineo.A_POSITIVO),
            TipoSanguineo.B_NEGATIVO, EnumSet.of(TipoSanguineo.O_NEGATIVO, TipoSanguineo.B_NEGATIVO),
            TipoSanguineo.B_POSITIVO, EnumSet.of(TipoSanguineo.O_NEGATIVO, TipoSanguineo.O_POSITIVO,
                    TipoSanguineo.B_NEGATIVO, TipoSanguineo.B_POSITIVO),
            TipoSanguineo.AB_NEGATIVO, EnumSet.of(TipoSanguineo.O_NEGATIVO, TipoSanguineo.A_NEGATIVO,
                    TipoSanguineo.B_NEGATIVO, TipoSanguineo.AB_NEGATIVO),
            TipoSanguineo.AB_POSITIVO, EnumSet.allOf(TipoSanguineo.class));

    @ParameterizedTest
    @EnumSource(TipoSanguineo.class)
    void receptorAceitaSomenteOsDoadoresDaTabela(TipoSanguineo receptor) {
        for (TipoSanguineo doador : TipoSanguineo.values()) {
            assertEquals(DOADORES_ACEITOS.get(receptor).contains(doador), receptor.podeReceberDe(doador),
                    () -> "receptor " + receptor.getDescricao() + ", doador " + doador.getDescricao());
        }
    }

    @Test
    void oNegativoEhDoadorUniversal() {
        for (TipoSanguineo receptor : TipoSanguineo.values()) {
            assertTrue(receptor.podeReceberDe(TipoSanguineo.O_NEGATIVO));
        }
    }

    @Test
    void receptorRhNegativoRecusaDoadorRhPositivo() {
        assertFalse(TipoSanguineo.O_NEGATIVO.podeReceberDe(TipoSanguineo.O_POSITIVO));
        assertFalse(TipoSanguineo.AB_NEGATIVO.podeReceberDe(TipoSanguineo.A_POSITIVO));
    }

    @Test
    void semDoadorNaoHaCompatibilidade() {
        assertFalse(TipoSanguineo.AB_POSITIVO.podeReceberDe(null));
    }

    @ParameterizedTest
    @EnumSource(TipoSanguineo.class)
    void converteANotacaoUsual(TipoSanguineo tipo) {
        assertEquals(tipo, TipoSanguineo.deDescricao(tipo.getDescricao()));
    }

    @Test
    void recusaNotacaoInvalida() {
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> TipoSanguineo.deDescricao("C+"));
        assertEquals("Tipo sanguíneo inválido: C+", erro.getMessage());
    }
}
