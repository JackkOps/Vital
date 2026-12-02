package com.jackops.rotavital.atendimento.negocio.dominio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import com.jackops.rotavital.compartilhado.dominio.RegraDeNegocioException;
import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;
import com.jackops.rotavital.compartilhado.dominio.evento.EventoDeDominio;
import com.jackops.rotavital.compartilhado.dominio.evento.RequisicaoAtendida;

/**
 * Raiz do agregado do contexto Atendimento: o pedido de bolsas de um hospital.
 * Toda mudança de status e de alocações passa por aqui, e cada método recusa o que
 * quebraria uma invariante (I1 a I6 em specs/atendimento/spec.md).
 */
public class Requisicao {

    static final String MSG_CANCELADA = "Solicitação cancelada não recebe bolsas";
    static final String MSG_COMPLETA = "Solicitação já recebeu a quantidade de bolsas pedida";

    private final Long id;
    private final String hospital;
    private final TipoSanguineo tipoReceptor;
    private final TipoComponente componente;
    private final Quantidade quantidade;
    private final NivelUrgencia urgencia;
    private final LocalDateTime criadaEm;
    private StatusRequisicao status;
    private LocalDateTime atendidaEm;
    private final List<Alocacao> alocacoes;
    private final List<EventoDeDominio> eventos = new ArrayList<>();

    private Requisicao(Long id, String hospital, TipoSanguineo tipoReceptor, TipoComponente componente,
            Quantidade quantidade, NivelUrgencia urgencia, StatusRequisicao status, LocalDateTime criadaEm,
            LocalDateTime atendidaEm, List<Alocacao> alocacoes) {
        if (hospital == null || hospital.isBlank()) {
            throw new RegraDeNegocioException("Hospital é obrigatório");
        }
        this.id = id;
        this.hospital = hospital;
        this.tipoReceptor = Objects.requireNonNull(tipoReceptor, "tipoReceptor é obrigatório");
        this.componente = Objects.requireNonNull(componente, "componente é obrigatório");
        this.quantidade = Objects.requireNonNull(quantidade, "quantidade é obrigatória");
        this.urgencia = urgencia == null ? NivelUrgencia.ELETIVA : urgencia;
        this.status = Objects.requireNonNull(status, "status é obrigatório");
        this.criadaEm = criadaEm;
        this.atendidaEm = atendidaEm;
        this.alocacoes = new ArrayList<>(alocacoes);
    }

    /** Nova requisição, ainda pendente e sem bolsas. */
    public static Requisicao registrar(String hospital, TipoSanguineo tipoReceptor, TipoComponente componente,
            Quantidade quantidade, NivelUrgencia urgencia, LocalDateTime agora) {
        return new Requisicao(null, hospital, tipoReceptor, componente, quantidade, urgencia,
                StatusRequisicao.PENDENTE, agora, null, List.of());
    }

    /** Recria a requisição a partir do que está gravado (usado só pelo repositório). */
    public static Requisicao reconstituir(Long id, String hospital, TipoSanguineo tipoReceptor,
            TipoComponente componente, Quantidade quantidade, NivelUrgencia urgencia, StatusRequisicao status,
            LocalDateTime criadaEm, LocalDateTime atendidaEm, List<Alocacao> alocacoes) {
        return new Requisicao(id, hospital, tipoReceptor, componente, quantidade, urgencia, status, criadaEm,
                atendidaEm, alocacoes);
    }

    /**
     * A bolsa serve para esta requisição: mesmo componente (I3), tipo sanguíneo compatível
     * (I3), validade mínima (I4) e ainda não alocada aqui (I6).
     */
    public boolean aceita(BolsaCandidata bolsa, LocalDate validadeMinima) {
        return bolsa.componente() == componente
                && tipoReceptor.podeReceberDe(bolsa.tipoDoador())
                && !bolsa.validade().isBefore(validadeMinima)
                && !jaTem(bolsa.bolsaId());
    }

    /**
     * Aloca a bolsa. A primeira alocação leva a requisição para EM_ATENDIMENTO; a que
     * completa a quantidade leva para ATENDIDA e gera o evento RequisicaoAtendida.
     */
    public Alocacao alocar(BolsaCandidata bolsa, LocalDate validadeMinima, LocalDateTime agora) {
        Objects.requireNonNull(bolsa, "bolsa é obrigatória");
        verificarSePodeReceberBolsa();
        if (jaTem(bolsa.bolsaId())) {
            throw new RegraDeNegocioException("Bolsa já está alocada a esta solicitação");
        }
        if (bolsa.componente() != componente) {
            throw new RegraDeNegocioException("Bolsa de componente diferente do pedido");
        }
        if (!tipoReceptor.podeReceberDe(bolsa.tipoDoador())) {
            throw new RegraDeNegocioException("Tipo sanguíneo da bolsa incompatível com o receptor");
        }
        if (bolsa.validade().isBefore(validadeMinima)) {
            throw new RegraDeNegocioException("Bolsa sem a validade mínima para o transporte");
        }

        Alocacao alocacao = new Alocacao(bolsa.bolsaId(), bolsa.validade(), agora);
        alocacoes.add(alocacao);
        if (quantidade.completaCom(alocacoes.size())) {
            status = StatusRequisicao.ATENDIDA;
            atendidaEm = agora;
            eventos.add(new RequisicaoAtendida(id, hospital, componente, quantidade.valor(), agora));
        } else {
            status = StatusRequisicao.EM_ATENDIMENTO;
        }
        return alocacao;
    }

    /**
     * Recusa a alocação antes mesmo de procurar bolsa: requisição cancelada (I5) ou que
     * já recebeu a quantidade pedida (I2).
     */
    public void verificarSePodeReceberBolsa() {
        if (status == StatusRequisicao.CANCELADA) {
            throw new RegraDeNegocioException(MSG_CANCELADA);
        }
        if (status == StatusRequisicao.ATENDIDA || quantidade.completaCom(alocacoes.size())) {
            throw new RegraDeNegocioException(MSG_COMPLETA);
        }
    }

    /**
     * Desfaz a alocação da bolsa. Se a requisição estava ATENDIDA, volta para
     * EM_ATENDIMENTO, porque ficou faltando uma bolsa.
     */
    public void cancelarAlocacao(Long bolsaId) {
        if (!alocacoes.removeIf(alocacao -> alocacao.getBolsaId().equals(bolsaId))) {
            throw new RegraDeNegocioException("Bolsa não está alocada");
        }
        if (status == StatusRequisicao.ATENDIDA) {
            status = StatusRequisicao.EM_ATENDIMENTO;
            atendidaEm = null;
        }
    }

    /**
     * Cancela a requisição e devolve as bolsas que estavam alocadas, para o Estoque
     * liberar. Só vale para PENDENTE ou EM_ATENDIMENTO (I5).
     */
    public List<Long> cancelar() {
        if (status == StatusRequisicao.CANCELADA) {
            throw new RegraDeNegocioException("Solicitação já está cancelada");
        }
        if (status == StatusRequisicao.ATENDIDA) {
            throw new RegraDeNegocioException("Solicitação já atendida não pode ser cancelada");
        }
        List<Long> liberadas = alocacoes.stream().map(Alocacao::getBolsaId).toList();
        alocacoes.clear();
        status = StatusRequisicao.CANCELADA;
        return liberadas;
    }

    /** Tira a requisição da fila: PENDENTE passa a EM_ATENDIMENTO. */
    public void iniciarAtendimento() {
        if (status != StatusRequisicao.PENDENTE) {
            throw new RegraDeNegocioException("Só uma solicitação pendente pode iniciar atendimento");
        }
        status = StatusRequisicao.EM_ATENDIMENTO;
    }

    /** Quantas bolsas ainda faltam para completar o pedido. */
    public int faltam() {
        return Math.max(0, quantidade.valor() - alocacoes.size());
    }

    /** Devolve os eventos gerados desde a última chamada e esvazia a lista. */
    public List<EventoDeDominio> retirarEventos() {
        List<EventoDeDominio> gerados = List.copyOf(eventos);
        eventos.clear();
        return gerados;
    }

    private boolean jaTem(Long bolsaId) {
        return alocacoes.stream().anyMatch(alocacao -> alocacao.getBolsaId().equals(bolsaId));
    }

    public Long getId() {
        return id;
    }

    public String getHospital() {
        return hospital;
    }

    public TipoSanguineo getTipoReceptor() {
        return tipoReceptor;
    }

    public TipoComponente getComponente() {
        return componente;
    }

    public Quantidade getQuantidade() {
        return quantidade;
    }

    public NivelUrgencia getUrgencia() {
        return urgencia;
    }

    public StatusRequisicao getStatus() {
        return status;
    }

    public LocalDateTime getCriadaEm() {
        return criadaEm;
    }

    public LocalDateTime getAtendidaEm() {
        return atendidaEm;
    }

    public List<Alocacao> getAlocacoes() {
        return Collections.unmodifiableList(alocacoes);
    }
}
