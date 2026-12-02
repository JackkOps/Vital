package com.jackops.rotavital.atendimento.negocio.aplicacao.dto;

import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;
import com.jackops.rotavital.atendimento.negocio.dominio.NivelUrgencia;
import com.jackops.rotavital.atendimento.negocio.dominio.StatusRequisicao;

public record SolicitacaoResponse(Long id, String nomeHospital, TipoSanguineo tipoSanguineo,
        TipoComponente tipoComponente, Integer quantidade, NivelUrgencia nivelUrgencia, StatusRequisicao status,
        long bolsasAlocadas) {
}
