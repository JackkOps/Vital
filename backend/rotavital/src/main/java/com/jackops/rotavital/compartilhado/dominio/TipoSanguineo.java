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
     * O receptor (este tipo) pode receber hemácias do doador. A resposta vem da
     * {@link MatrizCompatibilidadeAboRh}; a ordem das constantes acima é a das
     * linhas e colunas da matriz e não pode mudar.
     */
    public boolean podeReceberDe(TipoSanguineo doador) {
        return MatrizCompatibilidadeAboRh.compativel(this, doador);
    }
}
