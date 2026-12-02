package com.jackops.rotavital.logistica.negocio.aplicacao.dto;

import com.jackops.rotavital.logistica.negocio.dominio.TipoLocal;

public record LocalRedeResponse(Long id, String nome, TipoLocal tipo) {
}
