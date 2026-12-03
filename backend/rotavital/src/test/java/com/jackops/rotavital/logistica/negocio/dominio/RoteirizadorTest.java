package com.jackops.rotavital.logistica.negocio.dominio;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** Vizinho mais próximo: os mesmos casos do testar_roteirizacao_* do C. */
class RoteirizadorTest {

    /** Rede da migration V4 com ids - 1 (0 = HEMOPE, 2 = Jayme, 4 = Getúlio, 9 = Noronha). */
    private static Grafo redeRecife() {
        int[][] trechos = {{0, 1}, {0, 2}, {0, 3}, {1, 2}, {1, 4}, {3, 4}, {4, 5}, {5, 6}, {0, 6}, {6, 7}, {0, 7},
            {6, 8}};
        long[] tempos = {8, 10, 12, 6, 14, 9, 11, 13, 25, 30, 40, 200};
        double[] distancias = {3.2, 4.5, 5.0, 2.1, 6.0, 3.8, 4.7, 5.9, 11.0, 24.0, 32.0, 245.0};
        Grafo grafo = new Grafo(10);
        for (int i = 0; i < trechos.length; i++) {
            grafo.adicionarArestaDupla(trechos[i][0], trechos[i][1], tempos[i], distancias[i]);
        }
        return grafo;
    }

    @Test
    void visitaPrimeiroODestinoMaisProximoDeOndeOVeiculoEsta() {
        // Jayme a 10 min, Getúlio a 21; depois Jayme -> Getúlio = 6 + 14.
        Roteirizador.Roteiro roteiro = Roteirizador.vizinhoMaisProximo(redeRecife(), 0, new int[] {4, 2});

        assertArrayEquals(new int[] {1, 0}, roteiro.ordem());
        assertArrayEquals(new long[] {10, 30}, roteiro.chegadas());
        assertArrayEquals(new int[] {0, 2, 1, 4}, roteiro.caminho());
        assertEquals(30, roteiro.tempoTotal());
        assertEquals(4.5 + 2.1 + 6.0, roteiro.distanciaTotal(), 1e-9);
    }

    /**
     * Linha B(2) - origem(0) - A(1) - C(3) com tempos 2, 1 e 4: a heurística vai
     * para A, depois B e por último C, 11 min; a ordem B, A, C levaria 9.
     */
    @Test
    void heuristicaEGulosaENaoGaranteOMenorTempoTotal() {
        Grafo grafo = new Grafo(4);
        grafo.adicionarArestaDupla(0, 2, 2, 2.0);
        grafo.adicionarArestaDupla(0, 1, 1, 1.0);
        grafo.adicionarArestaDupla(1, 3, 4, 4.0);

        Roteirizador.Roteiro roteiro = Roteirizador.vizinhoMaisProximo(grafo, 0, new int[] {1, 2, 3});

        assertArrayEquals(new int[] {0, 1, 2}, roteiro.ordem());
        assertArrayEquals(new long[] {1, 4, 11}, roteiro.chegadas());
        assertEquals(7, roteiro.caminho().length);
    }

    @Test
    void empateDeTempoFicaComAMenorDistancia() {
        Grafo grafo = new Grafo(3);
        grafo.adicionarArestaDupla(0, 1, 5, 9.0);
        grafo.adicionarArestaDupla(0, 2, 5, 3.0);

        Roteirizador.Roteiro roteiro = Roteirizador.vizinhoMaisProximo(grafo, 0, new int[] {1, 2});

        assertArrayEquals(new int[] {1, 0}, roteiro.ordem());
    }

    @Test
    void destinoInalcancavelDevolveNull() {
        assertNull(Roteirizador.vizinhoMaisProximo(redeRecife(), 0, new int[] {2, 9}));
    }

    @Test
    void entradaInvalidaERecusada() {
        Grafo grafo = redeRecife();
        assertThrows(IllegalArgumentException.class, () -> Roteirizador.vizinhoMaisProximo(grafo, 0, new int[0]));
        assertThrows(IllegalArgumentException.class, () -> Roteirizador.vizinhoMaisProximo(grafo, 0, new int[] {99}));
        assertThrows(IllegalArgumentException.class, () -> Roteirizador.vizinhoMaisProximo(grafo, -1, new int[] {2}));
    }
}
