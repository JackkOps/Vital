package com.jackops.rotavital.atendimento.negocio.aplicacao.dto;

import java.time.LocalDateTime;

import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;

/**
 * Visão de leitura de uma requisição, publicada pelo Atendimento para Logística e
 * Indicadores. Leva a situação já interpretada, para quem consome não depender dos
 * status internos do Atendimento.
 */
public record RequisicaoResumo(Long id, String hospital, TipoSanguineo tipoSanguineo, TipoComponente tipoComponente,
        int quantidade, long bolsasAlocadas, boolean emAberto, boolean atendida, boolean cancelada,
        LocalDateTime criadaEm, LocalDateTime atendidaEm) {
}
