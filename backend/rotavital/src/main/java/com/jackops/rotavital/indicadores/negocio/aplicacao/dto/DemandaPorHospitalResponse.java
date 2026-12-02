package com.jackops.rotavital.indicadores.negocio.aplicacao.dto;

import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;

public record DemandaPorHospitalResponse(
    String nomeHospital,
    TipoComponente tipoComponente,
    TipoSanguineo tipoSanguineo,
    Long quantidadeBolsasSolicitadasEmAberto) {
    }
