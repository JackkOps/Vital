package com.jackops.rotavital.estoque.negocio.aplicacao.dto;

import java.time.LocalDate;

import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AtualizacaoBolsaRequest(
    @NotNull(message = "Campo obrigatório vazio: tipoSanguineo")
    TipoSanguineo tipoSanguineo,

    @NotNull(message = "Campo obrigatório vazio: tipoComponente")
    TipoComponente tipoComponente,

    @NotNull(message = "Campo obrigatório vazio: dataColeta")
    LocalDate dataColeta,

    @NotNull(message = "Campo obrigatório vazio: dataValidade")
    LocalDate dataValidade,

    @NotNull(message = "Campo obrigatório vazio: volume")
    @Positive(message = "Volume inválido")
    Integer volume) {
}
