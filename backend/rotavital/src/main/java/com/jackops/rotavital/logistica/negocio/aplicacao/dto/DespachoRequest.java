package com.jackops.rotavital.logistica.negocio.aplicacao.dto;

import java.util.List;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;

/**
 * Pedido de despacho: as solicitações que o mesmo veículo vai atender. Sem
 * {@code origemId}, a saída é o hemocentro da rede; sem {@code janelaMinutos},
 * vale a janela padrão da cadeia fria.
 */
public record DespachoRequest(
    @NotEmpty(message = "Informe ao menos uma solicitação") List<@Positive Long> solicitacaoIds,
    Long origemId,
    @Positive(message = "Janela de tempo inválida") Integer janelaMinutos) {
}
