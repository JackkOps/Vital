package com.jackops.rotavital.cadeiafria.negocio.aplicacao.dto;

import java.time.LocalDateTime;
import java.util.List;

public record VerificacaoSensoresResponse(LocalDateTime verificadoEm, List<AlertaRemessaResponse> alertasGerados) {
}
