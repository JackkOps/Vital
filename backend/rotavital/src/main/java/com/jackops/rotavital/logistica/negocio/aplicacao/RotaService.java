package com.jackops.rotavital.logistica.negocio.aplicacao;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.jackops.rotavital.logistica.negocio.aplicacao.dto.CalculoRotaRequest;
import com.jackops.rotavital.logistica.negocio.aplicacao.dto.EntregaRotaResponse;
import com.jackops.rotavital.logistica.negocio.aplicacao.dto.LocalRedeResponse;
import com.jackops.rotavital.logistica.negocio.aplicacao.dto.RedeDistribuicaoResponse;
import com.jackops.rotavital.logistica.negocio.aplicacao.dto.RotaResponse;
import com.jackops.rotavital.logistica.negocio.aplicacao.dto.TrechoResponse;
import com.jackops.rotavital.logistica.negocio.dominio.Grafo;
import com.jackops.rotavital.logistica.negocio.dominio.Roteirizador;
import com.jackops.rotavital.infraestrutura.historico.PilhaHistorico;
import com.jackops.rotavital.compartilhado.dominio.RecursoNaoEncontradoException;
import com.jackops.rotavital.compartilhado.dominio.RegraDeNegocioException;
import com.jackops.rotavital.logistica.dados.LocalRede;
import com.jackops.rotavital.logistica.dados.Rota;
import com.jackops.rotavital.atendimento.negocio.aplicacao.ConsultaRequisicoes;
import com.jackops.rotavital.atendimento.negocio.aplicacao.dto.RequisicaoResumo;
import com.jackops.rotavital.logistica.dados.Trecho;
import com.jackops.rotavital.logistica.negocio.dominio.StatusRota;
import com.jackops.rotavital.logistica.dados.LocalRedeRepository;
import com.jackops.rotavital.logistica.dados.RotaRepository;
import com.jackops.rotavital.logistica.dados.TrechoRepository;

import io.micrometer.core.annotation.Timed;

/**
 * História 3 - Cálculo de rota de distribuição. Monta o grafo da rede e decide a
 * ordem de visita aos hospitais pelo vizinho mais próximo ({@link Roteirizador}),
 * que usa o Dijkstra a partir de cada parada, checando a janela da cadeia fria.
 */
@Service
public class RotaService {

    static final HttpStatusCode SEM_ROTA = HttpStatusCode.valueOf(422);

    private final LocalRedeRepository localRepository;
    private final TrechoRepository trechoRepository;
    private final RotaRepository rotaRepository;
    private final ConsultaRequisicoes consultaRequisicoes;
    private final PilhaHistorico pilhaHistorico;
    private final int janelaPadraoMinutos;
    private final int maximoDestinos;

    public RotaService(LocalRedeRepository localRepository, TrechoRepository trechoRepository,
            RotaRepository rotaRepository, ConsultaRequisicoes consultaRequisicoes,
            PilhaHistorico pilhaHistorico,
            @Value("${rotavital.rotas.janela-padrao-minutos:120}") int janelaPadraoMinutos,
            @Value("${rotavital.rotas.maximo-destinos:8}") int maximoDestinos) {
        this.localRepository = localRepository;
        this.trechoRepository = trechoRepository;
        this.rotaRepository = rotaRepository;
        this.consultaRequisicoes = consultaRequisicoes;
        this.pilhaHistorico = pilhaHistorico;
        this.janelaPadraoMinutos = janelaPadraoMinutos;
        this.maximoDestinos = maximoDestinos;
    }

    @Transactional(readOnly = true)
    public RedeDistribuicaoResponse rede() {
        return new RedeDistribuicaoResponse(
                localRepository.findAllByOrderByIdAsc().stream().map(this::paraResponse).toList(),
                trechoRepository.findAllByOrderByIdAsc().stream()
                        .map(t -> new TrechoResponse(t.getId(), t.getOrigem().getId(), t.getDestino().getId(),
                                t.getTempoMinutos(), t.getDistanciaKm()))
                        .toList());
    }

    @Transactional
    @Timed(value = "rotavital.rotas.calculo",
           description = "Duracao do calculo de rota (vizinho mais proximo com Dijkstra sobre o grafo da rede)")
    public RotaResponse calcular(CalculoRotaRequest request) {
        LocalRede origem = localRepository.findById(request.origemId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Local de origem não encontrado"));
        int janela = request.janelaMinutos() != null ? request.janelaMinutos() : janelaPadraoMinutos;

        List<LocalRede> destinos = resolverDestinos(request, origem);
        if (destinos.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe ao menos um hospital de destino");
        }
        if (destinos.size() > maximoDestinos) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Uma rota atende no máximo " + maximoDestinos + " hospitais");
        }

        RedeEmGrafo rede = montarGrafo();
        int verticeOrigem = rede.indice(origem.getId());
        int[] verticesDestino = destinos.stream().mapToInt(local -> rede.indice(local.getId())).toArray();

        // Grafo não direcionado: o que a origem alcança, os destinos alcançam entre si.
        Grafo.CaminhosMinimos daOrigem = rede.grafo().menoresCaminhos(verticeOrigem);
        for (LocalRede destino : destinos) {
            if (!daOrigem.alcancavel(rede.indice(destino.getId()))) {
                throw new ResponseStatusException(SEM_ROTA,
                        "Não há rota disponível de " + origem.getNome() + " até " + destino.getNome());
            }
        }

        Roteirizador.Roteiro roteiro = Roteirizador.vizinhoMaisProximo(rede.grafo(), verticeOrigem, verticesDestino);
        if (roteiro == null) {
            throw new ResponseStatusException(SEM_ROTA, "Não há rota disponível para todos os destinos");
        }

        List<String> entregas = new ArrayList<>();
        boolean cumpreJanela = true;
        for (int i = 0; i < roteiro.ordem().length; i++) {
            entregas.add(destinos.get(roteiro.ordem()[i]).getId() + "@" + roteiro.chegadas()[i]);
            cumpreJanela &= roteiro.chegadas()[i] <= janela;
        }

        StatusRota status = cumpreJanela ? StatusRota.CONFIRMADA : StatusRota.AGUARDANDO_CONFIRMACAO;
        Rota rota = rotaRepository.save(new Rota(
                origem,
                Arrays.stream(roteiro.caminho()).mapToObj(v -> String.valueOf(rede.ids()[v]))
                        .collect(Collectors.joining(",")),
                String.join(",", entregas),
                (int) roteiro.tempoTotal(),
                arredondar(roteiro.distanciaTotal()),
                janela,
                status));
        pilhaHistorico.empilhar("Cálculo de rota " + rota.getId());
        return paraResponse(rota);
    }

    @Transactional
    public RotaResponse confirmar(Long id) {
        Rota rota = rotaRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Rota não encontrada"));
        if (rota.getStatus() == StatusRota.CONFIRMADA) {
            throw new RegraDeNegocioException("Rota já está confirmada");
        }
        rota.setStatus(StatusRota.CONFIRMADA);
        pilhaHistorico.empilhar("Confirmação manual da rota " + rota.getId());
        return paraResponse(rotaRepository.save(rota));
    }

    @Transactional(readOnly = true)
    public List<RotaResponse> listar() {
        return rotaRepository.findAllByOrderByIdDesc().stream().map(this::paraResponse).toList();
    }

    @Transactional(readOnly = true)
    public RotaResponse buscar(Long id) {
        return rotaRepository.findById(id).map(this::paraResponse)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Rota não encontrada"));
    }

    /**
     * Junta os destinos informados diretamente e os hospitais das solicitações,
     * sem repetir e sem incluir a própria origem.
     */
    private List<LocalRede> resolverDestinos(CalculoRotaRequest request, LocalRede origem) {
        Set<Long> ids = new LinkedHashSet<>();
        List<LocalRede> destinos = new ArrayList<>();

        if (request.destinoIds() != null) {
            for (Long id : request.destinoIds()) {
                LocalRede local = localRepository.findById(id)
                        .orElseThrow(() -> new RecursoNaoEncontradoException("Local de destino não encontrado: " + id));
                if (!local.getId().equals(origem.getId()) && ids.add(local.getId())) {
                    destinos.add(local);
                }
            }
        }
        if (request.solicitacaoIds() != null) {
            for (Long id : request.solicitacaoIds()) {
                RequisicaoResumo solicitacao = consultaRequisicoes.buscar(id)
                        .orElseThrow(() -> new RecursoNaoEncontradoException("Solicitação não encontrada: " + id));
                if (solicitacao.cancelada()) {
                    throw new RegraDeNegocioException("Solicitação " + id + " está cancelada");
                }
                LocalRede local = localRepository.findByNomeIgnoreCase(solicitacao.hospital().trim())
                        .orElseThrow(() -> new RegraDeNegocioException(
                                solicitacao.hospital() + " não está cadastrado na rede de distribuição"));
                if (!local.getId().equals(origem.getId()) && ids.add(local.getId())) {
                    destinos.add(local);
                }
            }
        }
        return destinos;
    }

    private RedeEmGrafo montarGrafo() {
        List<LocalRede> locais = localRepository.findAllByOrderByIdAsc();
        long[] ids = new long[locais.size()];
        Map<Long, Integer> indices = new HashMap<>();
        for (int i = 0; i < locais.size(); i++) {
            ids[i] = locais.get(i).getId();
            indices.put(locais.get(i).getId(), i);
        }
        Grafo grafo = new Grafo(locais.size());
        for (Trecho trecho : trechoRepository.findAll()) {
            grafo.adicionarArestaDupla(indices.get(trecho.getOrigem().getId()), indices.get(trecho.getDestino().getId()),
                    trecho.getTempoMinutos(), trecho.getDistanciaKm());
        }
        return new RedeEmGrafo(grafo, ids, indices);
    }

    private RotaResponse paraResponse(Rota rota) {
        Map<Long, LocalRede> locais = localRepository.findAll().stream()
                .collect(Collectors.toMap(LocalRede::getId, local -> local));

        List<LocalRedeResponse> caminho = Arrays.stream(rota.getCaminho().split(","))
                .map(id -> paraResponse(locais.get(Long.valueOf(id))))
                .toList();
        List<EntregaRotaResponse> entregas = Arrays.stream(rota.getEntregas().split(","))
                .map(item -> {
                    String[] partes = item.split("@");
                    LocalRede local = locais.get(Long.valueOf(partes[0]));
                    int chegada = Integer.parseInt(partes[1]);
                    return new EntregaRotaResponse(local.getId(), local.getNome(), chegada,
                            chegada <= rota.getJanelaMinutos());
                })
                .toList();
        boolean cumpre = entregas.stream().allMatch(EntregaRotaResponse::dentroDaJanela);

        return new RotaResponse(rota.getId(), paraResponse(rota.getOrigem()), caminho, entregas,
                rota.getTempoTotalMinutos(), rota.getDistanciaTotalKm(), rota.getJanelaMinutos(), cumpre,
                rota.getStatus(), alerta(rota, cumpre, entregas), rota.getCriadaEm());
    }

    private String alerta(Rota rota, boolean cumpre, List<EntregaRotaResponse> entregas) {
        if (cumpre) {
            return null;
        }
        String atrasadas = entregas.stream().filter(e -> !e.dentroDaJanela())
                .map(e -> e.nome() + " (" + e.chegadaMinutos() + " min)")
                .collect(Collectors.joining(", "));
        if (rota.getStatus() == StatusRota.CONFIRMADA) {
            return "Rota confirmada manualmente com risco de atraso: " + atrasadas
                    + " passa(m) da janela de " + rota.getJanelaMinutos() + " min.";
        }
        return "Risco de atraso: " + atrasadas + " passa(m) da janela de " + rota.getJanelaMinutos()
                + " min da cadeia fria. A rota não foi confirmada automaticamente.";
    }

    private LocalRedeResponse paraResponse(LocalRede local) {
        return new LocalRedeResponse(local.getId(), local.getNome(), local.getTipo());
    }

    private static double arredondar(double valor) {
        return Math.round(valor * 10) / 10.0;
    }

    private record RedeEmGrafo(Grafo grafo, long[] ids, Map<Long, Integer> indices) {
        int indice(Long id) {
            return indices.get(id);
        }
    }
}
