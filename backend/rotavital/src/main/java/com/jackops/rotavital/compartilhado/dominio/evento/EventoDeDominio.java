package com.jackops.rotavital.compartilhado.dominio.evento;

import java.time.LocalDateTime;

/**
 * Fato do domínio, com nome no passado, publicado por um contexto para os outros
 * (ADR 0002). É a linguagem publicada entre contextos, por isso fica no shared kernel.
 */
public interface EventoDeDominio {
    LocalDateTime ocorridoEm();
}
