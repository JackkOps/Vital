package com.jackops.rotavital.estoque.negocio.aplicacao.dto;

import java.time.LocalDate;

import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;

public record AlertaValidadeResponse(Long bolsaId, String identificador, TipoSanguineo tipoSanguineo,
        TipoComponente tipoComponente, LocalDate dataValidade, long diasParaVencer) {
}
