package com.jackops.rotavital.atendimento.negocio.dominio;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;

/** Inserção ordenada FEFO: os mesmos casos do testar_lista_fefo do C. */
class ListaFefoTest {

    private static final LocalDate DIA_5 = LocalDate.of(2026, 12, 5);

    @Test
    void inserirMantemOrdemPorValidadeEDesempataPeloId() {
        ListaFefo lista = new ListaFefo();
        lista.inserir(bolsa(1L, 20));
        lista.inserir(bolsa(4L, 5));
        lista.inserir(bolsa(3L, 10));
        lista.inserir(bolsa(2L, 5));

        assertEquals(4, lista.tamanho());
        assertArrayEquals(new Long[] {2L, 4L, 3L, 1L}, ids(lista));
    }

    @Test
    void primeiraQueDevolveAQueVenceAntesEntreAsQueServem() {
        ListaFefo lista = new ListaFefo();
        assertNull(lista.primeiraQue(bolsa -> true));
        lista.inserir(bolsa(1L, 20));
        lista.inserir(bolsa(2L, 5));
        lista.inserir(bolsa(3L, 10));

        assertEquals(2L, lista.primeiraQue(bolsa -> !bolsa.validade().isBefore(DIA_5)).bolsaId());
        assertEquals(3L, lista.primeiraQue(bolsa -> !bolsa.validade().isBefore(DIA_5.plusDays(1))).bolsaId());
        assertNull(lista.primeiraQue(bolsa -> !bolsa.validade().isBefore(DIA_5.plusDays(16))));
    }

    @Test
    void removerPeloIdReligaOsVizinhos() {
        ListaFefo lista = new ListaFefo();
        lista.inserir(bolsa(1L, 20));
        lista.inserir(bolsa(2L, 5));
        lista.inserir(bolsa(3L, 10));

        assertTrue(lista.remover(2L));
        assertArrayEquals(new Long[] {3L, 1L}, ids(lista));
        assertTrue(lista.remover(1L));
        assertFalse(lista.remover(9L));
        assertArrayEquals(new Long[] {3L}, ids(lista));
        assertEquals(1, lista.tamanho());
    }

    @Test
    void entradaDaQueVencePorUltimoParaAQueVencePrimeiroInsereSempreNoInicio() {
        ListaFefo lista = new ListaFefo();
        for (int dias = 30; dias >= 1; dias--) {
            lista.inserir(bolsa((long) dias, dias));
        }
        assertEquals(1L, lista.paraVetor()[0].bolsaId());
        assertEquals(30L, lista.paraVetor()[29].bolsaId());
    }

    private static Long[] ids(ListaFefo lista) {
        return Arrays.stream(lista.paraVetor()).map(BolsaCandidata::bolsaId).toArray(Long[]::new);
    }

    private static BolsaCandidata bolsa(Long id, int diaDoMes) {
        return new BolsaCandidata(id, TipoSanguineo.O_NEGATIVO, TipoComponente.HEMACIAS,
                LocalDate.of(2026, 12, 1).plusDays(diaDoMes - 1L));
    }
}
