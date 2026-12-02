package com.jackops.rotavital.estoque.negocio.dominio;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Validade de uma bolsa. Objeto de valor imutável do contexto Estoque: a data é
 * obrigatória e as perguntas sobre vencimento ficam aqui, não espalhadas nos serviços.
 */
public record Validade(LocalDate data) {

    public Validade {
        if (data == null) {
            throw new IllegalArgumentException("Data de validade é obrigatória");
        }
    }

    /** Vencida quando a data de validade é anterior ao dia informado. */
    public boolean vencidaEm(LocalDate dia) {
        return data.isBefore(dia);
    }

    /** Ainda válida e vencendo dentro da janela de alerta (em dias) a partir do dia informado. */
    public boolean proximaDoVencimentoEm(LocalDate dia, int diasDeAlerta) {
        return !vencidaEm(dia) && !data.isAfter(dia.plusDays(diasDeAlerta));
    }

    /** Dias entre o dia informado e a validade (negativo se já venceu). */
    public long diasRestantesEm(LocalDate dia) {
        return ChronoUnit.DAYS.between(dia, data);
    }

    /** Atende a validade mínima quando vence no dia mínimo ou depois. */
    public boolean atendeMinimo(LocalDate validadeMinima) {
        return !data.isBefore(validadeMinima);
    }
}
