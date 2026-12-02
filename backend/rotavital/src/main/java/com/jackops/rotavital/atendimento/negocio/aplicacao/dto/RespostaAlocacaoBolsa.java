package com.jackops.rotavital.atendimento.negocio.aplicacao.dto;

import com.jackops.rotavital.atendimento.negocio.dominio.StatusRequisicao;

public class RespostaAlocacaoBolsa {
    private Long bolsaId;
    private boolean alocada;
    private String mensagem;
    private long bolsasAlocadas;
    private StatusRequisicao statusSolicitacao;

    public RespostaAlocacaoBolsa() {
    }

    public RespostaAlocacaoBolsa(Long bolsaId, boolean alocada, String mensagem,
                                 long bolsasAlocadas, StatusRequisicao statusSolicitacao) {
        this.bolsaId = bolsaId;
        this.alocada = alocada;
        this.mensagem = mensagem;
        this.bolsasAlocadas = bolsasAlocadas;
        this.statusSolicitacao = statusSolicitacao;
    }

    public Long getBolsaId() {
        return bolsaId;
    }

    public void setBolsaId(Long bolsaId) {
        this.bolsaId = bolsaId;
    }

    public boolean isAlocada() {
        return alocada;
    }

    public void setAlocada(boolean alocada) {
        this.alocada = alocada;
    }

    public String getMensagem() {
        return mensagem;
    }

    public void setMensagem(String mensagem) {
        this.mensagem = mensagem;
    }

    public long getBolsasAlocadas() {
        return bolsasAlocadas;
    }

    public void setBolsasAlocadas(long bolsasAlocadas) {
        this.bolsasAlocadas = bolsasAlocadas;
    }

    public StatusRequisicao getStatusSolicitacao() {
        return statusSolicitacao;
    }

    public void setStatusSolicitacao(StatusRequisicao statusSolicitacao) {
        this.statusSolicitacao = statusSolicitacao;
    }
}
