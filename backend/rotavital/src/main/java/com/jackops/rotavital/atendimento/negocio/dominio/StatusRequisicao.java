package com.jackops.rotavital.atendimento.negocio.dominio;

/**
 * Situação da requisição (termo do glossário). Transições válidas, controladas pelo
 * agregado Requisicao: PENDENTE -> EM_ATENDIMENTO -> ATENDIDA, e PENDENTE ou
 * EM_ATENDIMENTO -> CANCELADA. Os nomes são os mesmos gravados no banco e na API.
 */
public enum StatusRequisicao {
    PENDENTE,
    EM_ATENDIMENTO,
    ATENDIDA,
    CANCELADA
}
