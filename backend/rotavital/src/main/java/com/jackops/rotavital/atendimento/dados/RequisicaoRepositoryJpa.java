package com.jackops.rotavital.atendimento.dados;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Repository;

import com.jackops.rotavital.atendimento.negocio.dominio.Alocacao;
import com.jackops.rotavital.atendimento.negocio.dominio.Quantidade;
import com.jackops.rotavital.atendimento.negocio.dominio.Requisicao;
import com.jackops.rotavital.atendimento.negocio.dominio.RequisicaoRepository;
import com.jackops.rotavital.compartilhado.dominio.RecursoNaoEncontradoException;

/**
 * Implementação JPA do repositório do agregado. A requisição fica na tabela
 * solicitacao_sangue (nome mantido por compatibilidade); as alocações são as bolsas
 * reservadas para ela, lidas e gravadas pelo {@link EstoqueGateway}.
 */
@Repository
public class RequisicaoRepositoryJpa implements RequisicaoRepository {

    private final SolicitacaoSangueRepository solicitacaoRepository;
    private final EstoqueGateway estoqueGateway;

    public RequisicaoRepositoryJpa(SolicitacaoSangueRepository solicitacaoRepository,
            EstoqueGateway estoqueGateway) {
        this.solicitacaoRepository = solicitacaoRepository;
        this.estoqueGateway = estoqueGateway;
    }

    @Override
    public Optional<Requisicao> travarPorId(Long id) {
        return solicitacaoRepository.travarPorId(id).map(this::paraAgregado);
    }

    @Override
    public boolean existe(Long id) {
        return solicitacaoRepository.existsById(id);
    }

    @Override
    public void salvar(Requisicao requisicao) {
        SolicitacaoSangue registro = solicitacaoRepository.findById(requisicao.getId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Solicitação não encontrada"));
        registro.setStatus(requisicao.getStatus());
        registro.setAtendidaEm(requisicao.getAtendidaEm());

        Set<Long> noAgregado = requisicao.getAlocacoes().stream()
                .map(Alocacao::getBolsaId)
                .collect(Collectors.toSet());
        Set<Long> gravadas = estoqueGateway.alocacoesDa(requisicao.getId()).stream()
                .map(Alocacao::getBolsaId)
                .collect(Collectors.toSet());
        gravadas.stream().filter(bolsaId -> !noAgregado.contains(bolsaId)).forEach(estoqueGateway::liberar);
        requisicao.getAlocacoes().stream()
                .map(Alocacao::getBolsaId)
                .filter(bolsaId -> !gravadas.contains(bolsaId))
                .forEach(bolsaId -> estoqueGateway.reservar(bolsaId, requisicao.getId()));

        solicitacaoRepository.save(registro);
    }

    private Requisicao paraAgregado(SolicitacaoSangue registro) {
        List<Alocacao> alocacoes = estoqueGateway.alocacoesDa(registro.getId());
        return Requisicao.reconstituir(registro.getId(), registro.getNomeHospital(), registro.getTipoSanguineo(),
                registro.getTipoComponente(), new Quantidade(registro.getQuantidade()),
                registro.getNivelUrgencia(), registro.getStatus(), registro.getCriadaEm(),
                registro.getAtendidaEm(), alocacoes);
    }
}
