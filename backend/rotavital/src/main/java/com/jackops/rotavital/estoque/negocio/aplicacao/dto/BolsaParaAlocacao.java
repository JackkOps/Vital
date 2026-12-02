package com.jackops.rotavital.estoque.negocio.aplicacao.dto;

import java.time.LocalDate;

import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;

/** O que o Estoque publica sobre uma bolsa para quem vai alocá-la (linguagem publicada). */
public record BolsaParaAlocacao(Long id, TipoSanguineo tipoSanguineo, TipoComponente tipoComponente,
        LocalDate dataValidade) {
}
