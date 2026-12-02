package com.jackops.rotavital.atendimento.negocio.dominio;

import java.time.LocalDate;
import java.util.Objects;

import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;

/**
 * Visão que o Atendimento tem de uma bolsa disponível no Estoque: só o que importa
 * para decidir a alocação. Objeto de valor imutável.
 */
public record BolsaCandidata(Long bolsaId, TipoSanguineo tipoDoador, TipoComponente componente,
        LocalDate validade) {

    public BolsaCandidata {
        Objects.requireNonNull(bolsaId, "bolsaId é obrigatório");
        Objects.requireNonNull(tipoDoador, "tipoDoador é obrigatório");
        Objects.requireNonNull(componente, "componente é obrigatório");
        Objects.requireNonNull(validade, "validade é obrigatória");
    }
}
