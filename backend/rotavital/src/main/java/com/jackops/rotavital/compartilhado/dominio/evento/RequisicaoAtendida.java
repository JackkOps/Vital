package com.jackops.rotavital.compartilhado.dominio.evento;

import java.time.LocalDateTime;

import com.jackops.rotavital.compartilhado.dominio.TipoComponente;

/**
 * Publicado pelo Atendimento quando a requisição recebe todas as bolsas pedidas.
 * A Logística consome para preparar a rota até o hospital.
 */
public record RequisicaoAtendida(Long requisicaoId, String hospital, TipoComponente componente,
        int quantidade, LocalDateTime ocorridoEm) implements EventoDeDominio {
}
