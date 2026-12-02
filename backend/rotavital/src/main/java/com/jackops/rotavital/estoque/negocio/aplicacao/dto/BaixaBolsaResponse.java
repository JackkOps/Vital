package com.jackops.rotavital.estoque.negocio.aplicacao.dto;

import java.time.LocalDate;

import com.jackops.rotavital.estoque.negocio.dominio.MotivoBaixa;

public record BaixaBolsaResponse(Long id, Long bolsaId, String identificadorBolsa, MotivoBaixa motivo,
        LocalDate dataBaixa, boolean automatica) {
}
