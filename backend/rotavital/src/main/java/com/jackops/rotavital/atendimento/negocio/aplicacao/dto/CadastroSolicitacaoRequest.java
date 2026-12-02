package com.jackops.rotavital.atendimento.negocio.aplicacao.dto;

import com.jackops.rotavital.atendimento.negocio.dominio.NivelUrgencia;
import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;

import com.jackops.rotavital.atendimento.dados.SolicitacaoSangue;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CadastroSolicitacaoRequest(
        @NotBlank(message = "Campo obrigatório vazio: nomeHospital") 
        String nomeHospital,

        @NotNull(message = "Campo obrigatório vazio: tipoSanguineo") 
        TipoSanguineo tipoSanguineo,

        @NotNull(message = "Campo obrigatório vazio: tipoComponente") 
        TipoComponente tipoComponente,

        @NotNull(message = "Campo obrigatório vazio: quantidade") 
        @Positive(message = "Quantidade inválida")
        @Max(value = SolicitacaoSangue.QUANTIDADE_MAXIMA,
                message = "Quantidade acima do limite de " + SolicitacaoSangue.QUANTIDADE_MAXIMA + " bolsas por solicitação") 
        Integer quantidade,
        
        @NotNull(message = "Campo obrigatório vazio: nivelUrgencia")
        NivelUrgencia nivelUrgencia) {
}
