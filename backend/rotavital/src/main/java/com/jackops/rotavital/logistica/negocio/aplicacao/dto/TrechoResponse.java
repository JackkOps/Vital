package com.jackops.rotavital.logistica.negocio.aplicacao.dto;

public record TrechoResponse(Long id, Long origemId, Long destinoId, Integer tempoMinutos, Double distanciaKm) {
}
