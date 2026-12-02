package com.jackops.rotavital.compartilhado.dominio;

import java.util.Arrays;

/**
 * Tipo sanguíneo (grupo ABO mais fator Rh). Objeto de valor do shared kernel entre
 * Estoque e Atendimento: imutável, com os 8 valores possíveis e a regra de
 * compatibilidade de transfusão de hemácias.
 */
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

    /**
     * O receptor (este tipo) pode receber hemácias do doador quando o doador não traz
     * nenhum antígeno ABO que o receptor não tem e, se o receptor é Rh negativo, o
     * doador também é Rh negativo.
     */
    public boolean podeReceberDe(TipoSanguineo doador) {
        if (doador == null) {
            return false;
        }
        boolean aboCompativel = (!doador.temAntigenoA() || temAntigenoA())
                && (!doador.temAntigenoB() || temAntigenoB());
        boolean rhCompativel = rhPositivo() || !doador.rhPositivo();
        return aboCompativel && rhCompativel;
    }

    private boolean temAntigenoA() {
        return descricao.startsWith("A");
    }

    private boolean temAntigenoB() {
        return descricao.startsWith("B") || descricao.startsWith("AB");
    }

    private boolean rhPositivo() {
        return descricao.endsWith("+");
    }
}
