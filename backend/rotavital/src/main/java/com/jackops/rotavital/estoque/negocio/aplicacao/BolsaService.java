package com.jackops.rotavital.estoque.negocio.aplicacao;

import java.util.Arrays;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.jackops.rotavital.estoque.negocio.aplicacao.dto.AtualizacaoBolsaRequest;
import com.jackops.rotavital.estoque.negocio.aplicacao.dto.BolsaResponse;
import com.jackops.rotavital.estoque.negocio.aplicacao.dto.CadastroBolsaRequest;
import com.jackops.rotavital.infraestrutura.historico.PilhaHistorico;
import com.jackops.rotavital.compartilhado.dominio.RegraDeNegocioException;
import com.jackops.rotavital.estoque.dados.Bolsa;
import com.jackops.rotavital.estoque.negocio.dominio.StatusBolsa;
import com.jackops.rotavital.estoque.dados.BolsaRepository;

import io.micrometer.observation.annotation.Observed;

import jakarta.annotation.PostConstruct;

@Service
public class BolsaService {
    private final BolsaRepository bolsaRepository;
    private final ListaEstoque listaEstoque;
    private final PilhaHistorico pilhaHistorico;

    public BolsaService(BolsaRepository bolsaRepository, ListaEstoque listaEstoque,
            PilhaHistorico pilhaHistorico) {
        this.bolsaRepository = bolsaRepository;
        this.listaEstoque = listaEstoque;
        this.pilhaHistorico = pilhaHistorico;
    }

    /**
     * Recarrega o estoque persistido para a lista encadeada no início da aplicação.
     */
    @PostConstruct
    public void iniciarLista() {
        recarregarLista();
    }

    @Transactional
    public BolsaResponse cadastrar(CadastroBolsaRequest request) {
        recarregarLista();
        if (listaEstoque.buscar(request.identificador()) != null) {
            throw new RegraDeNegocioException("Bolsa já existe");
        }
        if (request.dataValidade().isBefore(request.dataColeta())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Data de validade não pode ser anterior à data de coleta");
        }
        Bolsa bolsa = Bolsa.builder()
                .identificador(request.identificador())
                .tipoSanguineo(request.tipoSanguineo())
                .tipoComponente(request.tipoComponente())
                .dataColeta(request.dataColeta())
                .dataValidade(request.dataValidade())
                .volume(request.volume())
                .status(StatusBolsa.DISPONIVEL)
                .build();

        Bolsa salva = bolsaRepository.save(bolsa);
        listaEstoque.inserir(salva);
        pilhaHistorico.empilhar("Cadastro de bolsa " + salva.getIdentificador());
        return paraResponse(salva);
    }

    @Transactional(readOnly = true)
    @Observed(name = "rotavital.estoque.listagem",
              contextualName = "listar-estoque-de-bolsas")
    public List<BolsaResponse> listarEstoque() {
        recarregarLista();
        return Arrays.stream(listaEstoque.listar()).map(this::paraResponse).toList();
    }

    @Transactional(readOnly = true)
    public BolsaResponse buscarPorId(Long id) {
        recarregarLista();
        Bolsa bolsa = listaEstoque.buscarPorId(id);
        if (bolsa == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Bolsa não encontrada");
        }

        return paraResponse(bolsa);
    }

    @Transactional
    public BolsaResponse atualizar(Long id, AtualizacaoBolsaRequest request) {
        recarregarLista();
        Bolsa bolsa = listaEstoque.buscarPorId(id);
        if (bolsa == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Bolsa não encontrada");
        }

        if (request.dataValidade().isBefore(request.dataColeta())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Data de validade não pode ser anterior à data de coleta");
        }

        bolsa.setTipoSanguineo(request.tipoSanguineo());
        bolsa.setTipoComponente(request.tipoComponente());
        bolsa.setDataColeta(request.dataColeta());
        bolsa.setDataValidade(request.dataValidade());
        bolsa.setVolume(request.volume());

        Bolsa atualizada = bolsaRepository.save(bolsa);
        recarregarLista();
        pilhaHistorico.empilhar("Atualização de bolsa " + atualizada.getIdentificador());
        return paraResponse(atualizada);
    }

    @Transactional
    public void excluir(Long id) {
        recarregarLista();
        Bolsa bolsa = listaEstoque.buscarPorId(id);
        if (bolsa == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Bolsa não encontrada");
        }

        if (bolsa.getStatus() != StatusBolsa.DISPONIVEL) {
            throw new RegraDeNegocioException("Somente bolsas disponíveis podem ser excluídas");
        }

        bolsaRepository.delete(bolsa);
        listaEstoque.remover(bolsa.getIdentificador());
        pilhaHistorico.empilhar("Exclusão de bolsa " + bolsa.getIdentificador());
    }

    /**
     * Reconstrói a lista a partir do banco antes das operações públicas porque o
     * componente Spring da estrutura vive entre chamadas, enquanto testes e cargas
     * externas podem alterar a persistência. O repositório continua sendo usado
     * apenas como persistência; as regras leem e manipulam a lista encadeada.
     */
    private void recarregarLista() {
        listaEstoque.limpar();
        bolsaRepository.findAllByOrderByIdAsc().forEach(listaEstoque::inserir);
    }

    private BolsaResponse paraResponse(Bolsa bolsa) {
        return new BolsaResponse(bolsa.getId(), bolsa.getIdentificador(), bolsa.getTipoSanguineo(),
                bolsa.getTipoComponente(), bolsa.getDataColeta(), bolsa.getDataValidade(),
                bolsa.getVolume(), bolsa.getStatus(),
                bolsa.getSolicitacao() == null ? null : bolsa.getSolicitacao().getId());
    }
}
