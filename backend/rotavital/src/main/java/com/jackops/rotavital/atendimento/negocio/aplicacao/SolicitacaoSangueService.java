package com.jackops.rotavital.atendimento.negocio.aplicacao;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.jackops.rotavital.atendimento.negocio.aplicacao.dto.AtualizacaoSolicitacaoRequest;
import com.jackops.rotavital.atendimento.negocio.aplicacao.dto.CadastroSolicitacaoRequest;
import com.jackops.rotavital.atendimento.negocio.aplicacao.dto.SolicitacaoResponse;
import com.jackops.rotavital.infraestrutura.historico.PilhaHistorico;
import com.jackops.rotavital.compartilhado.dominio.RegraDeNegocioException;
import com.jackops.rotavital.atendimento.dados.SolicitacaoSangue;
import com.jackops.rotavital.estoque.negocio.dominio.StatusBolsa;
import com.jackops.rotavital.atendimento.negocio.dominio.StatusSolicitacao;
import com.jackops.rotavital.estoque.dados.BolsaRepository;
import com.jackops.rotavital.atendimento.dados.SolicitacaoSangueRepository;

import io.micrometer.observation.annotation.Observed;

import jakarta.annotation.PostConstruct;

@Service
public class SolicitacaoSangueService {
    /**
     * Ordem da fila: emergência, depois urgente, depois eletiva. Dentro do mesmo
     * nível, quem chegou primeiro (menor id) é atendido primeiro.
     */
    private static final Comparator<SolicitacaoSangue> ORDEM_DE_ATENDIMENTO = Comparator
            .comparingInt((SolicitacaoSangue s) -> s.getNivelUrgencia().getPrioridade())
            .thenComparing(SolicitacaoSangue::getId);

    private final SolicitacaoSangueRepository solicitacaoRepository;
    private final FilaRequisicoes filaRequisicoes;
    private final PilhaHistorico pilhaHistorico;
    private final BolsaRepository bolsaRepository;

    public SolicitacaoSangueService(SolicitacaoSangueRepository solicitacaoRepository,
            FilaRequisicoes filaRequisicoes, PilhaHistorico pilhaHistorico, BolsaRepository bolsaRepository) {
        this.solicitacaoRepository = solicitacaoRepository;
        this.filaRequisicoes = filaRequisicoes;
        this.pilhaHistorico = pilhaHistorico;
        this.bolsaRepository = bolsaRepository;
    }

    /**
     * Recarrega as requisições pendentes para a fila no início da aplicação.
     */
    @PostConstruct
    public void iniciarFila() {
        recarregarFila();
    }

    @Transactional
    public SolicitacaoResponse cadastrar(CadastroSolicitacaoRequest request) {
        SolicitacaoSangue solicitacao = SolicitacaoSangue.builder()
                .nomeHospital(request.nomeHospital())
                .tipoSanguineo(request.tipoSanguineo())
                .tipoComponente(request.tipoComponente())
                .quantidade(request.quantidade())
                .build();

        solicitacao.setNivelUrgencia(request.nivelUrgencia());

        SolicitacaoSangue salva = solicitacaoRepository.save(solicitacao);
        // Recarrega em vez de enfileirar no fim: uma emergência pode passar à frente.
        recarregarFila();
        pilhaHistorico.empilhar("Cadastro de solicitação " + salva.getId());

        return paraResponse(salva);
    }

    @Transactional(readOnly = true)
    @Observed(name = "rotavital.solicitacoes.listagem",
              contextualName = "listar-solicitacoes")
    public List<SolicitacaoResponse> listar() {
        return solicitacaoRepository.findAllByOrderByIdAsc().stream()
                .map(this::paraResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public SolicitacaoResponse buscarPorId(Long id) {
        recarregarFila();
        SolicitacaoSangue solicitacaoNaFila = buscarNaFila(id);
        if (solicitacaoNaFila != null) {
            return paraResponse(solicitacaoNaFila);
        }

        SolicitacaoSangue solicitacao = solicitacaoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Solicitação não encontrada"));

        return paraResponse(solicitacao);
    }

    @Transactional
    public SolicitacaoResponse atualizar(Long id, AtualizacaoSolicitacaoRequest request) {
        SolicitacaoSangue solicitacao = solicitacaoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Solicitação não encontrada"));

        solicitacao.setNomeHospital(request.nomeHospital());
        solicitacao.setTipoSanguineo(request.tipoSanguineo());
        solicitacao.setTipoComponente(request.tipoComponente());
        solicitacao.setQuantidade(request.quantidade());

        SolicitacaoSangue atualizada = solicitacaoRepository.save(solicitacao);
        recarregarFila();
        pilhaHistorico.empilhar("Atualização de solicitação " + atualizada.getId());

        return paraResponse(atualizada);
    }

    @Transactional
    public void excluir(Long id) {
        SolicitacaoSangue solicitacao = solicitacaoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Solicitação não encontrada"));

        if (solicitacao.getStatus() == StatusSolicitacao.PENDENTE) {
            removerDaFila(id);
        }
        // As bolsas já alocadas continuam ALOCADA; só perdem o vínculo com o pedido excluído.
        bolsaRepository.findBySolicitacaoIdOrderByIdAsc(id).forEach(bolsa -> bolsa.setSolicitacao(null));
        solicitacaoRepository.delete(solicitacao);
        pilhaHistorico.empilhar("Exclusão de solicitação " + solicitacao.getId());
    }

    /**
     * Cancela o pedido: ele sai da fila e as bolsas já alocadas voltam ao estoque.
     * Pedidos atendidos ou já cancelados não podem ser cancelados.
     */
    @Transactional
    public SolicitacaoResponse cancelar(Long id) {
        SolicitacaoSangue solicitacao = solicitacaoRepository.travarPorId(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Solicitação não encontrada"));

        if (solicitacao.getStatus() == StatusSolicitacao.CANCELADA) {
            throw new RegraDeNegocioException("Solicitação já está cancelada");
        }
        if (solicitacao.getStatus() == StatusSolicitacao.ATENDIDA) {
            throw new RegraDeNegocioException("Solicitação já atendida não pode ser cancelada");
        }

        bolsaRepository.findBySolicitacaoIdOrderByIdAsc(id).forEach(bolsa -> {
            bolsa.setStatus(StatusBolsa.DISPONIVEL);
            bolsa.setSolicitacao(null);
        });
        solicitacao.setStatus(StatusSolicitacao.CANCELADA);
        SolicitacaoSangue salva = solicitacaoRepository.save(solicitacao);
        recarregarFila();
        pilhaHistorico.empilhar("Cancelamento de solicitação " + salva.getId());
        return paraResponse(salva);
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoResponse> listarFila() {
        recarregarFila();
        return Arrays.stream(filaRequisicoes.listar())
                .map(this::paraResponse)
                .toList();
    }

    @Transactional
    public SolicitacaoResponse chamarProximaDaFila() {
        recarregarFila();
        SolicitacaoSangue solicitacao = filaRequisicoes.desenfileirar();
        if (solicitacao == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Fila de solicitações vazia");
        }

        solicitacao.setStatus(StatusSolicitacao.EM_ATENDIMENTO);
        SolicitacaoSangue salva = solicitacaoRepository.save(solicitacao);
        pilhaHistorico.empilhar("Chamada de solicitação " + salva.getId());
        return paraResponse(salva);
    }

    private SolicitacaoSangue buscarNaFila(Long id) {
        return Arrays.stream(filaRequisicoes.listar())
                .filter(solicitacao -> solicitacao.getId() != null && solicitacao.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    private void removerDaFila(Long id) {
        FilaRequisicoes auxiliar = new FilaRequisicoes();
        SolicitacaoSangue solicitacao = filaRequisicoes.desenfileirar();
        while (solicitacao != null) {
            if (solicitacao.getId() == null || !solicitacao.getId().equals(id)) {
                auxiliar.enfileirar(solicitacao);
            }
            solicitacao = filaRequisicoes.desenfileirar();
        }

        solicitacao = auxiliar.desenfileirar();
        while (solicitacao != null) {
            filaRequisicoes.enfileirar(solicitacao);
            solicitacao = auxiliar.desenfileirar();
        }
    }

    private void recarregarFila() {
        filaRequisicoes.limpar();
        solicitacaoRepository.findByStatusOrderByIdAsc(StatusSolicitacao.PENDENTE).stream()
                .sorted(ORDEM_DE_ATENDIMENTO)
                .forEach(filaRequisicoes::enfileirar);
    }

    private SolicitacaoResponse paraResponse(SolicitacaoSangue solicitacao) {
        return new SolicitacaoResponse(
                solicitacao.getId(),
                solicitacao.getNomeHospital(),
                solicitacao.getTipoSanguineo(),
                solicitacao.getTipoComponente(),
                solicitacao.getQuantidade(),
                solicitacao.getNivelUrgencia(),
                solicitacao.getStatus(),
                solicitacao.getId() == null ? 0 : bolsaRepository.countBySolicitacaoId(solicitacao.getId()));
    }
}
