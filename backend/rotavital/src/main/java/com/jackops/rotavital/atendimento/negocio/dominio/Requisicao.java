package com.jackops.rotavital.atendimento.negocio.dominio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;
import com.jackops.rotavital.compartilhado.dominio.evento.EventoDeDominio;

public class Requisicao {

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

    private Requisicao(Long id, String hospital, TipoSanguineo tipoReceptor, TipoComponente componente,
            Quantidade quantidade, NivelUrgencia urgencia, StatusRequisicao status, LocalDateTime criadaEm,
            LocalDateTime atendidaEm, List<Alocacao> alocacoes) {
        this.id = id;
        this.hospital = hospital;
        this.tipoReceptor = tipoReceptor;
        this.componente = componente;
        this.quantidade = quantidade;
        this.urgencia = urgencia;
        this.status = status;
        this.criadaEm = criadaEm;
        this.atendidaEm = atendidaEm;
        this.alocacoes = new ArrayList<>(alocacoes);
    }

    public static Requisicao registrar(String hospital, TipoSanguineo tipoReceptor, TipoComponente componente,
            Quantidade quantidade, NivelUrgencia urgencia, LocalDateTime agora) {
        return new Requisicao(null, hospital, tipoReceptor, componente, quantidade, urgencia,
                StatusRequisicao.PENDENTE, agora, null, List.of());
    }

    public static Requisicao reconstituir(Long id, String hospital, TipoSanguineo tipoReceptor,
            TipoComponente componente, Quantidade quantidade, NivelUrgencia urgencia, StatusRequisicao status,
            LocalDateTime criadaEm, LocalDateTime atendidaEm, List<Alocacao> alocacoes) {
        return new Requisicao(id, hospital, tipoReceptor, componente, quantidade, urgencia, status, criadaEm,
                atendidaEm, alocacoes);
    }

    public boolean aceita(BolsaCandidata bolsa, LocalDate validadeMinima) {
        throw new UnsupportedOperationException("aceita ainda nao implementado");
    }

    public Alocacao alocar(BolsaCandidata bolsa, LocalDate validadeMinima, LocalDateTime agora) {
        throw new UnsupportedOperationException("alocar ainda nao implementado");
    }

    public void cancelarAlocacao(Long bolsaId) {
        throw new UnsupportedOperationException("cancelarAlocacao ainda nao implementado");
    }

    public List<Long> cancelar() {
        throw new UnsupportedOperationException("cancelar ainda nao implementado");
    }

    public void iniciarAtendimento() {
        throw new UnsupportedOperationException("iniciarAtendimento ainda nao implementado");
    }

    public int faltam() {
        throw new UnsupportedOperationException("faltam ainda nao implementado");
    }

    public List<EventoDeDominio> retirarEventos() {
        throw new UnsupportedOperationException("retirarEventos ainda nao implementado");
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
        return alocacoes;
    }
}
