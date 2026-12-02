package com.jackops.rotavital.atendimento.negocio.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.jackops.rotavital.compartilhado.dominio.RegraDeNegocioException;

/** Invariante I1 no objeto de valor Quantidade. */
class QuantidadeTest {

    @ParameterizedTest
    @ValueSource(ints = {1, 5, 10})
    void aceitaDeUmADez(int valor) {
        assertEquals(valor, new Quantidade(valor).valor());
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 11})
    void recusaForaDaFaixa(int valor) {
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, () -> new Quantidade(valor));
        assertEquals("Quantidade deve ser de 1 a 10 bolsas", erro.getMessage());
    }

    @Test
    void sabeQuandoOPedidoFicaCompleto() {
        Quantidade duas = new Quantidade(2);
        assertFalse(duas.completaCom(1));
        assertTrue(duas.completaCom(2));
    }
}
