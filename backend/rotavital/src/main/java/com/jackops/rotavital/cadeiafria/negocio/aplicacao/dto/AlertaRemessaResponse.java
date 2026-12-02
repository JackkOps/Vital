package com.jackops.rotavital.cadeiafria.negocio.aplicacao.dto;

import java.time.LocalDateTime;

import com.jackops.rotavital.cadeiafria.negocio.dominio.TipoAlertaRemessa;

public record AlertaRemessaResponse(Long id, Long remessaId, TipoAlertaRemessa tipo, String mensagem,
        LocalDateTime criadoEm) {
}
