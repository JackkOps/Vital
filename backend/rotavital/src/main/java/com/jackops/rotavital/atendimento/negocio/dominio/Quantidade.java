package com.jackops.rotavital.atendimento.negocio.dominio;

import com.jackops.rotavital.compartilhado.dominio.RegraDeNegocioException;

/**
 * Quantidade de bolsas pedida numa requisição (invariante I1: de 1 a 10).
 * Objeto de valor imutável, validado no construtor.
 */
public record Quantidade(int valor) {

    public static final int MINIMA = 1;
    public static final int MAXIMA = 10;

    public Quantidade {
        if (valor < MINIMA || valor > MAXIMA) {
            throw new RegraDeNegocioException(
                    "Quantidade deve ser de " + MINIMA + " a " + MAXIMA + " bolsas");
        }
    }

    public boolean completaCom(int alocadas) {
        return alocadas >= valor;
    }
}
