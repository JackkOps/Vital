package com.jackops.rotavital.logistica.negocio.aplicacao.dto;

import java.util.List;

import com.jackops.rotavital.atendimento.negocio.aplicacao.dto.RespostaAlocacaoLote;

/**
 * Resultado do despacho: as bolsas alocadas para cada solicitação (compatíveis pela
 * matriz ABO/Rh, em ordem FEFO, escolhidas pelo índice hash) e a rota que leva as
 * bolsas aos hospitais. {@code rota} é null quando nenhuma bolsa pôde ser alocada.
 */
public record DespachoResponse(List<RespostaAlocacaoLote> alocacoes, RotaResponse rota, String mensagem) {
}
