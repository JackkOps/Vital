package com.jackops.rotavital.compartilhado.dominio;

public enum TipoSanguineo {
    A_POSITIVO("A+"),
    A_NEGATIVO("A-"),
    B_POSITIVO("B+"),
    B_NEGATIVO("B-"),
    AB_POSITIVO("AB+"),
    AB_NEGATIVO("AB-"),
    O_POSITIVO("O+"),
    O_NEGATIVO("O-");

    private final String descricao;

    TipoSanguineo(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }

    public static TipoSanguineo deDescricao(String descricao) {
        throw new UnsupportedOperationException("deDescricao ainda nao implementado");
    }

    public boolean podeReceberDe(TipoSanguineo doador) {
        return false;
    }
}
