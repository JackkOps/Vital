package com.jackops.rotavital.atendimento.negocio.dominio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Entidade interna do agregado Requisicao: uma bolsa reservada para a requisição.
 * A identidade dentro do agregado é a bolsa. Só a raiz cria ou remove alocações.
 */
public final class Alocacao {

    private final Long bolsaId;
    private final LocalDate validadeDaBolsa;
    private final LocalDateTime alocadaEm;

    public Alocacao(Long bolsaId, LocalDate validadeDaBolsa, LocalDateTime alocadaEm) {
        this.bolsaId = Objects.requireNonNull(bolsaId, "bolsaId é obrigatório");
        this.validadeDaBolsa = validadeDaBolsa;
        this.alocadaEm = alocadaEm;
    }

    public Long getBolsaId() {
        return bolsaId;
    }

    public LocalDate getValidadeDaBolsa() {
        return validadeDaBolsa;
    }

    public LocalDateTime getAlocadaEm() {
        return alocadaEm;
    }

    @Override
    public boolean equals(Object outro) {
        return outro instanceof Alocacao alocacao && bolsaId.equals(alocacao.bolsaId);
    }

    @Override
    public int hashCode() {
        return bolsaId.hashCode();
    }
}
