package com.jackops.rotavital.estoque.negocio.aplicacao.dto;

import java.time.LocalDate;
import java.util.List;

public record VerificacaoValidadeResponse(
    LocalDate dataReferencia,
    List<BaixaBolsaResponse> baixasRealizadas,
    List<AlertaValidadeResponse> alertas) {
}
