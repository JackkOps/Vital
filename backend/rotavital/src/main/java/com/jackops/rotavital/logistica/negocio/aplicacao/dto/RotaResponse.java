package com.jackops.rotavital.logistica.negocio.aplicacao.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.jackops.rotavital.logistica.negocio.dominio.StatusRota;

public record RotaResponse(
    Long id,
    LocalRedeResponse origem,
    List<LocalRedeResponse> caminho,
    List<EntregaRotaResponse> entregas,
    int tempoTotalMinutos,
    double distanciaTotalKm,
    int janelaMinutos,
    boolean cumpreJanela,
    StatusRota status,
    String alerta,
    LocalDateTime criadaEm) {
}
