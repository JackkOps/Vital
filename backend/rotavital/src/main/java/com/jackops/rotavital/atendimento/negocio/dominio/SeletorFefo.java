package com.jackops.rotavital.atendimento.negocio.dominio;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Serviço de domínio da regra FEFO (first expired, first out): entre as bolsas que a
 * requisição aceita, escolhe a que vence primeiro. Empate de validade fica com a de
 * menor id, para a escolha ser sempre a mesma.
 */
public final class SeletorFefo {

    private static final Comparator<BolsaCandidata> VENCE_PRIMEIRO = Comparator
            .comparing(BolsaCandidata::validade)
            .thenComparing(BolsaCandidata::bolsaId);

    public Optional<BolsaCandidata> escolher(List<BolsaCandidata> candidatas, Requisicao requisicao,
            LocalDate validadeMinima) {
        return candidatas.stream()
                .filter(bolsa -> requisicao.aceita(bolsa, validadeMinima))
                .min(VENCE_PRIMEIRO);
    }
}
