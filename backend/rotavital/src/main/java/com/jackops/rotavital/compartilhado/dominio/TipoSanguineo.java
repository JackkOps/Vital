package com.jackops.rotavital.compartilhado.dominio;

import java.util.Arrays;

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

    /**
     * Converte a notação usual ("O-", "AB+") no tipo sanguíneo.
     *
     * @throws RegraDeNegocioException se o texto não for um dos 8 tipos
     */
    public static TipoSanguineo deDescricao(String descricao) {
        return Arrays.stream(values())
                .filter(tipo -> tipo.descricao.equals(descricao == null ? null : descricao.trim()))
                .findFirst()
                .orElseThrow(() -> new RegraDeNegocioException("Tipo sanguíneo inválido: " + descricao));
    }

    /** Este tipo (receptor) pode receber hemácias do doador informado. */
    public boolean podeReceberDe(TipoSanguineo doador) {
        if (doador == null) {
            return false;
        }
        return switch (this) {
            case O_NEGATIVO -> doador == O_NEGATIVO;
            case O_POSITIVO -> doador == O_NEGATIVO || doador == O_POSITIVO;
            case A_NEGATIVO -> doador == O_NEGATIVO || doador == A_NEGATIVO;
            case A_POSITIVO -> doador == O_NEGATIVO || doador == O_POSITIVO
                    || doador == A_NEGATIVO || doador == A_POSITIVO;
            case B_NEGATIVO -> doador == O_NEGATIVO || doador == B_NEGATIVO;
            case B_POSITIVO -> doador == O_NEGATIVO || doador == O_POSITIVO
                    || doador == B_NEGATIVO || doador == B_POSITIVO;
            case AB_NEGATIVO -> doador == O_NEGATIVO || doador == A_NEGATIVO
                    || doador == B_NEGATIVO || doador == AB_NEGATIVO;
            case AB_POSITIVO -> true;
        };
    }
}
