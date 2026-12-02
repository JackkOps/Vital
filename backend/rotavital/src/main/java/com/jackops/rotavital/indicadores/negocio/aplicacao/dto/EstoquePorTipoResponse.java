package com.jackops.rotavital.indicadores.negocio.aplicacao.dto;

import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;

public record EstoquePorTipoResponse(
    TipoComponente tipoComponente,
    TipoSanguineo tipoSanguineo,
    Long quantidadeBolsasDisponiveis) {
    }
