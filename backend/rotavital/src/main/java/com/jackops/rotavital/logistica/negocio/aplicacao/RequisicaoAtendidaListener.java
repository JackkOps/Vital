package com.jackops.rotavital.logistica.negocio.aplicacao;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.jackops.rotavital.compartilhado.dominio.evento.RequisicaoAtendida;
import com.jackops.rotavital.infraestrutura.historico.PilhaHistorico;

/**
 * Consumidor do evento RequisicaoAtendida na Logística (ADR 0002). Roda depois do
 * commit da alocação, então só reage a requisições que de fato ficaram atendidas, e
 * registra no histórico que a entrega está pronta para o cálculo de rota. O
 * Atendimento não conhece a Logística: só publica o fato.
 */
@Component
public class RequisicaoAtendidaListener {

    private static final Logger LOG = LoggerFactory.getLogger(RequisicaoAtendidaListener.class);

    private final PilhaHistorico pilhaHistorico;

    public RequisicaoAtendidaListener(PilhaHistorico pilhaHistorico) {
        this.pilhaHistorico = pilhaHistorico;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void aoAtenderRequisicao(RequisicaoAtendida evento) {
        String operacao = "Solicitação " + evento.requisicaoId() + " atendida: entrega de "
                + evento.quantidade() + " bolsa(s) para " + evento.hospital() + " pronta para rota";
        pilhaHistorico.empilhar(operacao);
        LOG.info("Evento RequisicaoAtendida recebido pela Logística: {}", operacao);
    }
}
