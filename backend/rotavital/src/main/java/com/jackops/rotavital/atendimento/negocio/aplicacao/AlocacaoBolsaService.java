package com.jackops.rotavital.atendimento.negocio.aplicacao;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jackops.rotavital.atendimento.negocio.aplicacao.dto.RespostaAlocacaoBolsa;
import com.jackops.rotavital.atendimento.negocio.aplicacao.dto.RespostaAlocacaoLote;
import com.jackops.rotavital.atendimento.negocio.dominio.BolsaCandidata;
import com.jackops.rotavital.atendimento.negocio.dominio.EstoqueDeBolsas;
import com.jackops.rotavital.atendimento.negocio.dominio.Requisicao;
import com.jackops.rotavital.atendimento.negocio.dominio.RequisicaoRepository;
import com.jackops.rotavital.atendimento.negocio.dominio.SeletorFefo;
import com.jackops.rotavital.compartilhado.dominio.RecursoNaoEncontradoException;
import com.jackops.rotavital.estoque.negocio.aplicacao.ReservaDeBolsas;
import com.jackops.rotavital.estoque.negocio.aplicacao.dto.BolsaResponse;

import io.micrometer.core.annotation.Counted;

/**
 * Casos de uso de alocação do contexto Atendimento. Abre a transação, carrega o
 * agregado Requisicao, pede ao domínio a decisão e grava o resultado. As regras
 * ficam no agregado e no SeletorFefo; aqui não há regra de negócio.
 */
@Service
public class AlocacaoBolsaService {

    private final RequisicaoRepository requisicoes;
    private final EstoqueDeBolsas estoque;
    private final ReservaDeBolsas reservaDeBolsas;
    private final ApplicationEventPublisher eventos;
    private final SeletorFefo seletorFefo = new SeletorFefo();

    /**
     * Margem de segurança: a bolsa só entra na seleção se ainda faltarem pelo menos
     * esses dias para vencer, para não vencer durante o transporte.
     */
    private final int validadeMinimaDias;

    public AlocacaoBolsaService(RequisicaoRepository requisicoes, EstoqueDeBolsas estoque,
                                ReservaDeBolsas reservaDeBolsas, ApplicationEventPublisher eventos,
                                @Value("${rotavital.alocacao.validade-minima-dias:1}") int validadeMinimaDias) {
        this.requisicoes = requisicoes;
        this.estoque = estoque;
        this.reservaDeBolsas = reservaDeBolsas;
        this.eventos = eventos;
        this.validadeMinimaDias = validadeMinimaDias;
    }

    /**
     * Aloca a bolsa compatível que vence primeiro (FEFO). A requisição e as candidatas
     * ficam travadas até o fim da transação, então pedidos simultâneos não pegam a
     * mesma bolsa nem passam da quantidade. Se a alocação completa o pedido, o evento
     * RequisicaoAtendida é publicado.
     */
    @Transactional
    @Counted(value = "rotavital.bolsas.alocadas",
             description = "Bolsas de sangue alocadas a solicitacoes (metrica de negocio)")
    public RespostaAlocacaoBolsa alocarBolsaCompativel(Long solicitacaoId) {
        Requisicao requisicao = requisicoes.travarPorId(solicitacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Solicitação não encontrada"));
        requisicao.verificarSePodeReceberBolsa();

        LocalDate validadeMinima = LocalDate.now().plusDays(validadeMinimaDias);
        Optional<BolsaCandidata> escolhida = seletorFefo.escolher(
                estoque.disponiveis(requisicao.getComponente()), requisicao, validadeMinima);

        if (escolhida.isEmpty()) {
            return new RespostaAlocacaoBolsa(
                    null,
                    false,
                    "Nenhuma bolsa compatível disponível no momento.",
                    requisicao.getAlocacoes().size(),
                    requisicao.getStatus()
            );
        }

        requisicao.alocar(escolhida.get(), validadeMinima, LocalDateTime.now());
        requisicoes.salvar(requisicao);
        requisicao.retirarEventos().forEach(eventos::publishEvent);

        return new RespostaAlocacaoBolsa(
                escolhida.get().bolsaId(),
                true,
                "Bolsa alocada com sucesso conforme compatibilidade ABO/Rh e regra FEFO.",
                requisicao.getAlocacoes().size(),
                requisicao.getStatus()
        );
    }

    /**
     * Aloca de uma vez todas as bolsas que faltam para a requisição: monta o índice
     * hash uma única vez e retira dele, em ordem FEFO, as compatíveis pela matriz
     * ABO/Rh. Se não houver bolsas suficientes, aloca as que houver e a requisição
     * fica EM_ATENDIMENTO; se completar, publica RequisicaoAtendida.
     */
    @Transactional
    public RespostaAlocacaoLote alocarParaCompletar(Long solicitacaoId) {
        Requisicao requisicao = requisicoes.travarPorId(solicitacaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Solicitação não encontrada"));
        requisicao.verificarSePodeReceberBolsa();

        LocalDate validadeMinima = LocalDate.now().plusDays(validadeMinimaDias);
        List<BolsaCandidata> escolhidas = seletorFefo.escolherVarias(
                estoque.disponiveis(requisicao.getComponente()), requisicao, validadeMinima, requisicao.faltam());

        LocalDateTime agora = LocalDateTime.now();
        for (BolsaCandidata bolsa : escolhidas) {
            requisicao.alocar(bolsa, validadeMinima, agora);
        }
        if (!escolhidas.isEmpty()) {
            requisicoes.salvar(requisicao);
            requisicao.retirarEventos().forEach(eventos::publishEvent);
        }

        return new RespostaAlocacaoLote(
                requisicao.getId(),
                requisicao.getHospital(),
                requisicao.getTipoReceptor().getDescricao(),
                escolhidas.stream()
                        .map(bolsa -> new RespostaAlocacaoLote.BolsaAlocada(bolsa.bolsaId(),
                                bolsa.tipoDoador().getDescricao(), bolsa.validade()))
                        .toList(),
                requisicao.faltam(),
                requisicao.getStatus().name());
    }

    /**
     * Desfaz a alocação: a bolsa volta para DISPONIVEL e perde o vínculo. Se o pedido
     * estava ATENDIDA, o agregado o devolve para EM_ATENDIMENTO.
     */
    @Transactional
    public BolsaResponse cancelarAlocacao(Long bolsaId) {
        Optional<Long> requisicaoId = reservaDeBolsas.requisicaoDaBolsa(bolsaId);
        if (requisicaoId.isEmpty()) {
            // Bolsa alocada a um pedido que foi excluído: só volta ao estoque.
            return reservaDeBolsas.liberar(bolsaId);
        }

        Requisicao requisicao = requisicoes.travarPorId(requisicaoId.get())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Solicitação não encontrada"));
        requisicao.cancelarAlocacao(bolsaId);
        requisicoes.salvar(requisicao);
        return reservaDeBolsas.consultar(bolsaId);
    }

    @Transactional(readOnly = true)
    public List<BolsaResponse> listarBolsasAlocadas(Long solicitacaoId) {
        if (!requisicoes.existe(solicitacaoId)) {
            throw new RecursoNaoEncontradoException("Solicitação não encontrada");
        }
        return reservaDeBolsas.listarReservadas(solicitacaoId);
    }
}
