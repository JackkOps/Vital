package com.jackops.rotavital.logistica.negocio.aplicacao.dto;

import java.util.List;

public record RedeDistribuicaoResponse(List<LocalRedeResponse> locais, List<TrechoResponse> trechos) {
}
