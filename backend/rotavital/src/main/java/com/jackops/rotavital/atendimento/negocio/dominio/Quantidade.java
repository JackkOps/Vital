package com.jackops.rotavital.atendimento.negocio.dominio;

public record Quantidade(int valor) {

    public boolean completaCom(int alocadas) {
        throw new UnsupportedOperationException("completaCom ainda nao implementado");
    }
}
