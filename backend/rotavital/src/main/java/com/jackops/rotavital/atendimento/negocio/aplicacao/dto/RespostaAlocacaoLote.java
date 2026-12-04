package com.jackops.rotavital.atendimento.negocio.aplicacao.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Resultado de alocar de uma vez as bolsas que faltavam para a requisição: as que
 * foram reservadas agora (na ordem FEFO), quantas ainda faltam e o status final.
 * O status vai como texto para outros contextos não dependerem do domínio do
 * Atendimento.
 */
public record RespostaAlocacaoLote(Long solicitacaoId, String hospital, String tipoReceptor,
        List<BolsaAlocada> bolsas, int faltam, String status) {

    /** Bolsa reservada para a requisição: tipo do doador e validade. */
    public record BolsaAlocada(Long bolsaId, String tipoDoador, LocalDate validade) {
    }
}
