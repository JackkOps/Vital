package com.jackops.rotavital.atendimento.negocio.dominio;

import java.util.Optional;

/**
 * Repositório do agregado Requisicao. O domínio define a interface; a camada de dados
 * implementa (inversão de dependência).
 */
public interface RequisicaoRepository {

    /** Carrega a requisição com as alocações, travada até o fim da transação. */
    Optional<Requisicao> travarPorId(Long id);

    boolean existe(Long id);

    /** Grava status, data de atendimento e alocações da requisição. */
    void salvar(Requisicao requisicao);
}
