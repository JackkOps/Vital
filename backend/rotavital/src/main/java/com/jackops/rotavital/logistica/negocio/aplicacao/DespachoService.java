package com.jackops.rotavital.logistica.negocio.aplicacao;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jackops.rotavital.atendimento.negocio.aplicacao.AlocacaoBolsaService;
import com.jackops.rotavital.atendimento.negocio.aplicacao.dto.RespostaAlocacaoLote;
import com.jackops.rotavital.compartilhado.dominio.RecursoNaoEncontradoException;
import com.jackops.rotavital.logistica.dados.LocalRedeRepository;
import com.jackops.rotavital.logistica.negocio.aplicacao.dto.CalculoRotaRequest;
import com.jackops.rotavital.logistica.negocio.aplicacao.dto.DespachoRequest;
import com.jackops.rotavital.logistica.negocio.aplicacao.dto.DespachoResponse;
import com.jackops.rotavital.logistica.negocio.aplicacao.dto.RotaResponse;
import com.jackops.rotavital.logistica.negocio.dominio.TipoLocal;

/**
 * Caso de uso que junta os quatro algoritmos da Unidade 2: para cada solicitação,
 * o Atendimento aloca as bolsas que faltam (matriz ABO/Rh + índice hash + lista
 * FEFO); depois a Logística calcula uma única rota, pelo vizinho mais próximo, até
 * os hospitais que receberam bolsas. Tudo numa transação: se não houver rota, as
 * reservas são desfeitas.
 */
@Service
public class DespachoService {

    private final AlocacaoBolsaService alocacaoBolsaService;
    private final RotaService rotaService;
    private final LocalRedeRepository localRepository;

    public DespachoService(AlocacaoBolsaService alocacaoBolsaService, RotaService rotaService,
            LocalRedeRepository localRepository) {
        this.alocacaoBolsaService = alocacaoBolsaService;
        this.rotaService = rotaService;
        this.localRepository = localRepository;
    }

    @Transactional
    public DespachoResponse despachar(DespachoRequest request) {
        List<RespostaAlocacaoLote> alocacoes = new ArrayList<>();
        List<Long> comBolsas = new ArrayList<>();
        for (Long solicitacaoId : new LinkedHashSet<>(request.solicitacaoIds())) {
            RespostaAlocacaoLote lote = alocacaoBolsaService.alocarParaCompletar(solicitacaoId);
            alocacoes.add(lote);
            if (!lote.bolsas().isEmpty()) {
                comBolsas.add(solicitacaoId);
            }
        }

        if (comBolsas.isEmpty()) {
            return new DespachoResponse(alocacoes, null,
                    "Nenhuma bolsa compatível disponível; rota não calculada.");
        }

        Long origemId = request.origemId() != null ? request.origemId() : hemocentro();
        RotaResponse rota = rotaService.calcular(
                new CalculoRotaRequest(origemId, null, comBolsas, request.janelaMinutos()));

        boolean completo = alocacoes.stream().allMatch(lote -> lote.faltam() == 0);
        String mensagem = completo
                ? "Bolsas alocadas e rota calculada."
                : "Rota calculada; alguma solicitação não recebeu todas as bolsas por falta de estoque compatível.";
        return new DespachoResponse(alocacoes, rota, mensagem);
    }

    private Long hemocentro() {
        return localRepository.findFirstByTipoOrderByIdAsc(TipoLocal.HEMOCENTRO)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Nenhum hemocentro cadastrado na rede"))
                .getId();
    }
}
