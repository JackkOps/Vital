package com.jackops.rotavital.estoque.negocio.dominio;

import java.time.LocalDate;

public record Validade(LocalDate data) {

    public boolean vencidaEm(LocalDate dia) {
        throw new UnsupportedOperationException("vencidaEm ainda nao implementado");
    }

    public boolean proximaDoVencimentoEm(LocalDate dia, int diasDeAlerta) {
        throw new UnsupportedOperationException("proximaDoVencimentoEm ainda nao implementado");
    }

    public long diasRestantesEm(LocalDate dia) {
        throw new UnsupportedOperationException("diasRestantesEm ainda nao implementado");
    }

    public boolean atendeMinimo(LocalDate validadeMinima) {
        throw new UnsupportedOperationException("atendeMinimo ainda nao implementado");
    }
}
