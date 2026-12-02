package com.jackops.rotavital.infraestrutura.web;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Informa qual commit está no ar. O Render define RENDER_GIT_COMMIT em cada deploy;
 * o smoke test da esteira espera esse valor ficar igual ao commit que acabou de
 * passar nos testes antes de testar a versão nova. Fora do Render responde
 * "desconhecida".
 */
@RestController
@RequestMapping("/api/versao")
public class VersaoController {

    private final String commit;

    public VersaoController(@Value("${RENDER_GIT_COMMIT:desconhecida}") String commit) {
        this.commit = commit;
    }

    @GetMapping
    public Map<String, String> versao() {
        return Map.of("commit", commit);
    }
}
