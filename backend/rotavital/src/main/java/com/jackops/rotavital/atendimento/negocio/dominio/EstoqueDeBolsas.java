package com.jackops.rotavital.atendimento.negocio.dominio;

import java.util.List;

import com.jackops.rotavital.compartilhado.dominio.TipoComponente;

/**
 * O que o Atendimento precisa do Estoque para alocar: as bolsas disponíveis do
 * componente. Implementado na camada de dados por um gateway (camada anticorrupção).
 */
public interface EstoqueDeBolsas {

    /** Bolsas disponíveis do componente, travadas até o fim da transação. */
    List<BolsaCandidata> disponiveis(TipoComponente componente);
}
