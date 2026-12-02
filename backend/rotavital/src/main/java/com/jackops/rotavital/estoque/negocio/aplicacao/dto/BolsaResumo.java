package com.jackops.rotavital.estoque.negocio.aplicacao.dto;

import java.time.LocalDate;

import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;

/** Visão de leitura de uma bolsa, publicada pelo Estoque para relatórios e painéis. */
public record BolsaResumo(Long id, TipoComponente tipoComponente, TipoSanguineo tipoSanguineo,
        LocalDate dataColeta, LocalDate dataValidade, boolean disponivel, boolean descartada) {
}
