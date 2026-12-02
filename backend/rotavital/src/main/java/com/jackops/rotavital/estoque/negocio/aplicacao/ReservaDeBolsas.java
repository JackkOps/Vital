package com.jackops.rotavital.estoque.negocio.aplicacao;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jackops.rotavital.compartilhado.dominio.RecursoNaoEncontradoException;
import com.jackops.rotavital.compartilhado.dominio.RegraDeNegocioException;
import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.estoque.dados.Bolsa;
import com.jackops.rotavital.estoque.dados.BolsaRepository;
import com.jackops.rotavital.estoque.negocio.aplicacao.dto.BolsaParaAlocacao;
import com.jackops.rotavital.estoque.negocio.aplicacao.dto.BolsaResponse;
import com.jackops.rotavital.estoque.negocio.dominio.StatusBolsa;

/**
 * Serviço aberto do Estoque (open host service) para o Atendimento: reservar, liberar
 * e consultar as bolsas de uma requisição. É a única porta pela qual outro contexto
 * mexe na tabela de bolsas. Os métodos entram na transação de quem chama.
 */
@Service
public class ReservaDeBolsas {

    private final BolsaRepository bolsaRepository;

    public ReservaDeBolsas(BolsaRepository bolsaRepository) {
        this.bolsaRepository = bolsaRepository;
    }

    /**
     * Bolsas disponíveis do componente, travadas até o fim da transação para que duas
     * alocações simultâneas não escolham a mesma bolsa.
     */
    @Transactional
    public List<BolsaParaAlocacao> travarDisponiveis(TipoComponente componente) {
        return bolsaRepository.travarPorStatusEComponente(StatusBolsa.DISPONIVEL, componente).stream()
                .map(ReservaDeBolsas::paraAlocacao)
                .toList();
    }

    /** Bolsas reservadas para a requisição, na ordem em que foram cadastradas. */
    @Transactional(readOnly = true)
    public List<BolsaParaAlocacao> reservadasPara(Long requisicaoId) {
        return bolsaRepository.findBySolicitacaoIdOrderByIdAsc(requisicaoId).stream()
                .map(ReservaDeBolsas::paraAlocacao)
                .toList();
    }

    @Transactional
    public void reservar(Long bolsaId, Long requisicaoId) {
        Bolsa bolsa = buscar(bolsaId);
        if (bolsa.getStatus() != StatusBolsa.DISPONIVEL) {
            throw new RegraDeNegocioException("Bolsa não está disponível");
        }
        bolsa.setStatus(StatusBolsa.ALOCADA);
        bolsa.setSolicitacaoId(requisicaoId);
        bolsaRepository.save(bolsa);
    }

    /** A bolsa volta para DISPONIVEL e perde o vínculo com a requisição. */
    @Transactional
    public BolsaResponse liberar(Long bolsaId) {
        Bolsa bolsa = buscar(bolsaId);
        if (bolsa.getStatus() != StatusBolsa.ALOCADA) {
            throw new RegraDeNegocioException("Bolsa não está alocada");
        }
        bolsa.setStatus(StatusBolsa.DISPONIVEL);
        bolsa.setSolicitacaoId(null);
        return paraResponse(bolsaRepository.save(bolsa));
    }

    /** Requisição para a qual a bolsa está reservada, se houver. */
    @Transactional(readOnly = true)
    public Optional<Long> requisicaoDaBolsa(Long bolsaId) {
        Bolsa bolsa = buscar(bolsaId);
        if (bolsa.getStatus() != StatusBolsa.ALOCADA) {
            throw new RegraDeNegocioException("Bolsa não está alocada");
        }
        return Optional.ofNullable(bolsa.getSolicitacaoId());
    }

    /** As bolsas continuam ALOCADA, mas deixam de apontar para a requisição excluída. */
    @Transactional
    public void desvincularDaRequisicao(Long requisicaoId) {
        bolsaRepository.findBySolicitacaoIdOrderByIdAsc(requisicaoId)
                .forEach(bolsa -> bolsa.setSolicitacaoId(null));
    }

    @Transactional(readOnly = true)
    public long contarReservadas(Long requisicaoId) {
        return bolsaRepository.countBySolicitacaoId(requisicaoId);
    }

    /** Quantas bolsas cada requisição tem reservadas, numa consulta só. */
    @Transactional(readOnly = true)
    public Map<Long, Long> contarReservadasPorRequisicao() {
        Map<Long, Long> contagem = new HashMap<>();
        for (Object[] linha : bolsaRepository.contarPorSolicitacao()) {
            contagem.put((Long) linha[0], (Long) linha[1]);
        }
        return contagem;
    }

    @Transactional(readOnly = true)
    public List<BolsaResponse> listarReservadas(Long requisicaoId) {
        return bolsaRepository.findBySolicitacaoIdOrderByIdAsc(requisicaoId).stream()
                .map(ReservaDeBolsas::paraResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BolsaResponse consultar(Long bolsaId) {
        return paraResponse(buscar(bolsaId));
    }

    private Bolsa buscar(Long bolsaId) {
        return bolsaRepository.findById(bolsaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Bolsa não encontrada"));
    }

    private static BolsaParaAlocacao paraAlocacao(Bolsa bolsa) {
        return new BolsaParaAlocacao(bolsa.getId(), bolsa.getTipoSanguineo(), bolsa.getTipoComponente(),
                bolsa.getDataValidade());
    }

    private static BolsaResponse paraResponse(Bolsa bolsa) {
        return new BolsaResponse(bolsa.getId(), bolsa.getIdentificador(), bolsa.getTipoSanguineo(),
                bolsa.getTipoComponente(), bolsa.getDataColeta(), bolsa.getDataValidade(),
                bolsa.getVolume(), bolsa.getStatus(), bolsa.getSolicitacaoId());
    }
}
