package com.jackops.rotavital.cadeiafria.negocio.aplicacao.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.jackops.rotavital.cadeiafria.negocio.dominio.CondicaoRemessa;
import com.jackops.rotavital.cadeiafria.negocio.dominio.StatusRemessa;
import com.jackops.rotavital.compartilhado.dominio.TipoComponente;

public record RemessaResponse(
    Long id,
    Long rotaId,
    TipoComponente tipoComponente,
    double temperaturaMinima,
    double temperaturaMaxima,
    String sensorId,
    StatusRemessa status,
    CondicaoRemessa condicao,
    boolean sensorIndisponivel,
    LocalDateTime iniciadaEm,
    LocalDateTime ultimaLeituraEm,
    Double ultimaTemperatura,
    long totalLeituras,
    LocalDateTime entregueEm,
    List<AlertaRemessaResponse> alertas) {
}
