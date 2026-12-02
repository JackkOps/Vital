package com.jackops.rotavital.estoque.negocio.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

/** Objeto de valor Validade: Java puro, sem Spring e sem banco. */
class ValidadeTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 2);

    @Test
    void exigeAData() {
        assertThrows(IllegalArgumentException.class, () -> new Validade(null));
    }

    @Test
    void venceSoDepoisDoUltimoDia() {
        assertFalse(new Validade(HOJE).vencidaEm(HOJE));
        assertTrue(new Validade(HOJE.minusDays(1)).vencidaEm(HOJE));
    }

    @Test
    void ficaProximaDoVencimentoDentroDaJanelaDeAlerta() {
        assertTrue(new Validade(HOJE.plusDays(7)).proximaDoVencimentoEm(HOJE, 7));
        assertFalse(new Validade(HOJE.plusDays(8)).proximaDoVencimentoEm(HOJE, 7));
        assertFalse(new Validade(HOJE.minusDays(1)).proximaDoVencimentoEm(HOJE, 7));
    }

    @Test
    void contaOsDiasRestantes() {
        assertEquals(4, new Validade(HOJE.plusDays(4)).diasRestantesEm(HOJE));
        assertEquals(-2, new Validade(HOJE.minusDays(2)).diasRestantesEm(HOJE));
    }

    @Test
    void atendeAValidadeMinimaNoProprioDia() {
        LocalDate minima = HOJE.plusDays(1);
        assertTrue(new Validade(minima).atendeMinimo(minima));
        assertFalse(new Validade(HOJE).atendeMinimo(minima));
    }

    @Test
    void ehComparadaPeloValor() {
        assertEquals(new Validade(HOJE), new Validade(LocalDate.of(2026, 12, 2)));
    }
}
