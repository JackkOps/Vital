package com.jackops.rotavital.logistica.apresentacao;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.jackops.rotavital.logistica.negocio.aplicacao.DespachoService;
import com.jackops.rotavital.logistica.negocio.aplicacao.dto.DespachoRequest;
import com.jackops.rotavital.logistica.negocio.aplicacao.dto.DespachoResponse;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/despachos")
public class DespachoController {

    private final DespachoService despachoService;

    public DespachoController(DespachoService despachoService) {
        this.despachoService = despachoService;
    }

    /**
     * Aloca as bolsas das solicitações e calcula a rota de entrega. Respostas:
     * 201 - bolsas alocadas e rota calculada;
     * 202 - nenhuma bolsa compatível disponível ({@code rota = null});
     * 400 - sem solicitação, id inválido ou janela inválida;
     * 404 - solicitação ou origem inexistente;
     * 409 - solicitação cancelada ou já completa, ou hospital fora da rede;
     * 422 - não existe caminho no grafo até algum hospital (nada é alocado).
     */
    @PostMapping
    public ResponseEntity<DespachoResponse> despachar(@Valid @RequestBody DespachoRequest request) {
        DespachoResponse resposta = despachoService.despachar(request);
        HttpStatus status = resposta.rota() == null ? HttpStatus.ACCEPTED : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(resposta);
    }
}
