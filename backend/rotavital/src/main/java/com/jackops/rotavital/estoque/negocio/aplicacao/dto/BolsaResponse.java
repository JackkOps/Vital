package com.jackops.rotavital.estoque.negocio.aplicacao.dto;

import java.time.LocalDate;

import com.jackops.rotavital.estoque.negocio.dominio.StatusBolsa;
import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;

public record BolsaResponse(Long id, String identificador, TipoSanguineo tipoSanguineo,
        TipoComponente tipoComponente, LocalDate dataColeta, LocalDate dataValidade,
        Integer volume, StatusBolsa status, Long solicitacaoId) {
}
