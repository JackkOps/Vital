package com.jackops.rotavital.logistica.negocio.aplicacao;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jackops.rotavital.compartilhado.dominio.RecursoNaoEncontradoException;
import com.jackops.rotavital.logistica.dados.RotaRepository;
import com.jackops.rotavital.logistica.negocio.dominio.StatusRota;

/** Consulta da Logística para a Cadeia Fria: se uma rota já pode receber remessa. */
@Service
public class ConsultaRotas {

    private final RotaRepository rotaRepository;

    public ConsultaRotas(RotaRepository rotaRepository) {
        this.rotaRepository = rotaRepository;
    }

    /**
     * Verdadeiro se a rota está confirmada.
     *
     * @throws RecursoNaoEncontradoException se a rota não existe
     */
    @Transactional(readOnly = true)
    public boolean estaConfirmada(Long rotaId) {
        return rotaRepository.findById(rotaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Rota não encontrada"))
                .getStatus() == StatusRota.CONFIRMADA;
    }
}
