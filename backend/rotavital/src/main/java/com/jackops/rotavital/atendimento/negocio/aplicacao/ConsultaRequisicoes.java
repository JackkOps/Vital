package com.jackops.rotavital.atendimento.negocio.aplicacao;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jackops.rotavital.atendimento.dados.SolicitacaoSangue;
import com.jackops.rotavital.atendimento.dados.SolicitacaoSangueRepository;
import com.jackops.rotavital.atendimento.negocio.aplicacao.dto.RequisicaoResumo;
import com.jackops.rotavital.atendimento.negocio.dominio.StatusRequisicao;
import com.jackops.rotavital.estoque.negocio.aplicacao.ReservaDeBolsas;

/**
 * Consulta de leitura do Atendimento para outros contextos. Logística e Indicadores
 * passam por aqui em vez de ler a tabela de requisições.
 */
@Service
public class ConsultaRequisicoes {

    private final SolicitacaoSangueRepository solicitacaoRepository;
    private final ReservaDeBolsas reservaDeBolsas;

    public ConsultaRequisicoes(SolicitacaoSangueRepository solicitacaoRepository,
            ReservaDeBolsas reservaDeBolsas) {
        this.solicitacaoRepository = solicitacaoRepository;
        this.reservaDeBolsas = reservaDeBolsas;
    }

    @Transactional(readOnly = true)
    public Optional<RequisicaoResumo> buscar(Long id) {
        return solicitacaoRepository.findById(id)
                .map(solicitacao -> paraResumo(solicitacao, reservaDeBolsas.contarReservadas(id)));
    }

    @Transactional(readOnly = true)
    public List<RequisicaoResumo> listarTodas() {
        Map<Long, Long> alocadas = reservaDeBolsas.contarReservadasPorRequisicao();
        return solicitacaoRepository.findAllByOrderByIdAsc().stream()
                .map(solicitacao -> paraResumo(solicitacao, alocadas.getOrDefault(solicitacao.getId(), 0L)))
                .toList();
    }

    private static RequisicaoResumo paraResumo(SolicitacaoSangue solicitacao, long bolsasAlocadas) {
        StatusRequisicao status = solicitacao.getStatus();
        return new RequisicaoResumo(solicitacao.getId(), solicitacao.getNomeHospital(),
                solicitacao.getTipoSanguineo(), solicitacao.getTipoComponente(), solicitacao.getQuantidade(),
                bolsasAlocadas,
                status == StatusRequisicao.PENDENTE || status == StatusRequisicao.EM_ATENDIMENTO,
                status == StatusRequisicao.ATENDIDA,
                status == StatusRequisicao.CANCELADA,
                solicitacao.getCriadaEm(), solicitacao.getAtendidaEm());
    }
}
