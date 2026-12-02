package com.jackops.rotavital.indicadores.negocio.aplicacao;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.jackops.rotavital.indicadores.negocio.aplicacao.dto.DemandaPorHospitalResponse;
import com.jackops.rotavital.indicadores.negocio.aplicacao.dto.EstoquePorTipoResponse;
import com.jackops.rotavital.indicadores.negocio.aplicacao.dto.FiltroIndicadores;
import com.jackops.rotavital.indicadores.negocio.aplicacao.dto.IndicadoresResponse;
import com.jackops.rotavital.indicadores.negocio.aplicacao.dto.SituacaoComponenteResponse;
import com.jackops.rotavital.atendimento.negocio.aplicacao.ConsultaRequisicoes;
import com.jackops.rotavital.atendimento.negocio.aplicacao.dto.RequisicaoResumo;
import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;
import com.jackops.rotavital.estoque.negocio.aplicacao.ConsultaEstoque;
import com.jackops.rotavital.estoque.negocio.aplicacao.dto.BolsaResumo;

/**
 * História 7 - Painel de indicadores da rede de sangue. Os números são recalculados
 * a cada consulta a partir do que Estoque e Atendimento publicam nas consultas de
 * leitura deles; o contexto Indicadores não lê tabela de outro contexto.
 */
@Service
public class IndicadoresService {

    static final String MENSAGEM_DADOS_INSUFICIENTES = "Dados insuficientes para o período";

    private static final String DESCRICAO_ESTOQUE = "Quantidade de bolsas com status DISPONIVEL e validade igual ou posterior à data de referência, agrupadas por componente e tipo sanguíneo.";
    private static final String DESCRICAO_DEMANDA = "Soma das quantidades solicitadas em pedidos PENDENTE ou EM_ATENDIMENTO, agrupadas por hospital, componente e tipo sanguíneo. Pedidos ATENDIDA e CANCELADA não entram na soma.";

    private final ConsultaEstoque consultaEstoque;
    private final ConsultaRequisicoes consultaRequisicoes;
    private final int periodoPadraoDias;
    private final int nivelCritico;
    private final int horizonteDias;

    public IndicadoresService(ConsultaEstoque consultaEstoque,
            ConsultaRequisicoes consultaRequisicoes,
            @Value("${rotavital.indicadores.periodo-padrao-dias:30}") int periodoPadraoDias,
            @Value("${rotavital.indicadores.nivel-critico:5}") int nivelCritico,
            @Value("${rotavital.indicadores.horizonte-dias:7}") int horizonteDias) {
        this.consultaEstoque = consultaEstoque;
        this.consultaRequisicoes = consultaRequisicoes;
        this.periodoPadraoDias = periodoPadraoDias;
        this.nivelCritico = nivelCritico;
        this.horizonteDias = horizonteDias;
    }

    @Transactional(readOnly = true)
    public IndicadoresResponse consultar() {
        return consultar(FiltroIndicadores.semFiltros());
    }

    @Transactional(readOnly = true)
    public IndicadoresResponse consultar(FiltroIndicadores filtro) {
        LocalDate hoje = LocalDate.now();
        LocalDate fim = filtro.dataFim() != null ? filtro.dataFim() : hoje;
        LocalDate inicio = filtro.dataInicio() != null ? filtro.dataInicio() : fim.minusDays(periodoPadraoDias - 1L);
        if (inicio.isAfter(fim)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Data inicial do período não pode ser posterior à data final");
        }

        Predicate<TipoComponente> componenteFiltrado = componente ->
                filtro.tipoComponente() == null || filtro.tipoComponente() == componente;
        String hospital = filtro.hospital() == null || filtro.hospital().isBlank() ? null : filtro.hospital().trim();

        List<BolsaResumo> bolsas = consultaEstoque.listarBolsas().stream()
                .filter(bolsa -> componenteFiltrado.test(bolsa.tipoComponente()))
                .toList();
        List<RequisicaoResumo> solicitacoes = consultaRequisicoes.listarTodas().stream()
                .filter(solicitacao -> componenteFiltrado.test(solicitacao.tipoComponente()))
                .filter(solicitacao -> hospital == null || hospital.equalsIgnoreCase(solicitacao.hospital()))
                .toList();

        if (!houveMovimentacao(bolsas, solicitacoes, inicio, fim)) {
            return new IndicadoresResponse(hoje, inicio, fim, false, MENSAGEM_DADOS_INSUFICIENTES,
                    DESCRICAO_ESTOQUE, DESCRICAO_DEMANDA, List.of(), List.of(), null, null, horizonteDias, List.of());
        }

        List<RequisicaoResumo> emAberto = solicitacoes.stream().filter(this::estaEmAberto).toList();
        List<TipoComponente> componentes = Arrays.stream(TipoComponente.values())
                .filter(componenteFiltrado)
                .toList();

        return new IndicadoresResponse(
                hoje,
                inicio,
                fim,
                true,
                null,
                DESCRICAO_ESTOQUE,
                DESCRICAO_DEMANDA,
                calcularEstoque(bolsas, hoje),
                calcularDemanda(emAberto),
                calcularTaxaDescarte(bolsas, inicio, fim, hoje),
                calcularTempoMedioAtendimento(solicitacoes, inicio, fim),
                horizonteDias,
                componentes.stream()
                        .map(componente -> calcularSituacao(componente, bolsas, solicitacoes, emAberto, inicio, fim, hoje))
                        .toList());
    }

    /**
     * Houve movimentação quando alguma bolsa foi coletada ou venceu no período, ou
     * algum pedido foi registrado ou atendido nele.
     */
    private boolean houveMovimentacao(List<BolsaResumo> bolsas, List<RequisicaoResumo> solicitacoes,
            LocalDate inicio, LocalDate fim) {
        boolean bolsasNoPeriodo = bolsas.stream().anyMatch(bolsa ->
                dentro(bolsa.dataColeta(), inicio, fim) || dentro(bolsa.dataValidade(), inicio, fim));
        boolean pedidosNoPeriodo = solicitacoes.stream().anyMatch(solicitacao ->
                dentro(solicitacao.criadaEm(), inicio, fim) || dentro(solicitacao.atendidaEm(), inicio, fim));
        return bolsasNoPeriodo || pedidosNoPeriodo;
    }

    private List<EstoquePorTipoResponse> calcularEstoque(List<BolsaResumo> bolsas, LocalDate hoje) {
        var estoqueAgrupado = bolsas.stream()
                .filter(bolsa -> estaDisponivel(bolsa, hoje))
                .collect(Collectors.groupingBy(
                        bolsa -> new ChaveEstoque(bolsa.tipoComponente(), bolsa.tipoSanguineo()),
                        Collectors.counting()));

        return estoqueAgrupado.entrySet().stream()
                .map(item -> new EstoquePorTipoResponse(
                        item.getKey().tipoComponente(),
                        item.getKey().tipoSanguineo(),
                        item.getValue()))
                .sorted(Comparator
                        .comparing(EstoquePorTipoResponse::tipoComponente)
                        .thenComparing(EstoquePorTipoResponse::tipoSanguineo))
                .toList();
    }

    private List<DemandaPorHospitalResponse> calcularDemanda(List<RequisicaoResumo> emAberto) {
        var demandaAgrupada = emAberto.stream()
                .collect(Collectors.groupingBy(
                        solicitacao -> new ChaveDemanda(
                                solicitacao.hospital(),
                                solicitacao.tipoComponente(),
                                solicitacao.tipoSanguineo()),
                        Collectors.summingLong(solicitacao -> (long) solicitacao.quantidade())));

        return demandaAgrupada.entrySet().stream()
                .map(item -> new DemandaPorHospitalResponse(
                        item.getKey().nomeHospital(),
                        item.getKey().tipoComponente(),
                        item.getKey().tipoSanguineo(),
                        item.getValue()))
                .sorted(Comparator
                        .comparing(DemandaPorHospitalResponse::nomeHospital)
                        .thenComparing(DemandaPorHospitalResponse::tipoComponente)
                        .thenComparing(DemandaPorHospitalResponse::tipoSanguineo))
                .toList();
    }

    /**
     * Das bolsas cuja validade terminou no período (até ontem), a fração que foi
     * descartada em vez de usada. Nulo quando nenhuma bolsa venceu no período.
     */
    private Double calcularTaxaDescarte(List<BolsaResumo> bolsas, LocalDate inicio, LocalDate fim, LocalDate hoje) {
        LocalDate ultimoDiaVencido = fim.isBefore(hoje) ? fim : hoje.minusDays(1);
        List<BolsaResumo> vencidasNoPeriodo = bolsas.stream()
                .filter(bolsa -> dentro(bolsa.dataValidade(), inicio, ultimoDiaVencido))
                .toList();
        if (vencidasNoPeriodo.isEmpty()) {
            return null;
        }
        long descartadas = vencidasNoPeriodo.stream()
                .filter(BolsaResumo::descartada)
                .count();
        return arredondar((double) descartadas / vencidasNoPeriodo.size(), 4);
    }

    /**
     * Média, em horas, entre o registro e o atendimento completo dos pedidos atendidos
     * no período. Nulo quando nenhum pedido foi atendido nele.
     */
    private Double calcularTempoMedioAtendimento(List<RequisicaoResumo> solicitacoes, LocalDate inicio, LocalDate fim) {
        var minutos = solicitacoes.stream()
                .filter(RequisicaoResumo::atendida)
                .filter(solicitacao -> solicitacao.criadaEm() != null)
                .filter(solicitacao -> dentro(solicitacao.atendidaEm(), inicio, fim))
                .mapToLong(solicitacao -> Duration.between(solicitacao.criadaEm(), solicitacao.atendidaEm()).toMinutes())
                .average();
        return minutos.isPresent() ? arredondar(minutos.getAsDouble() / 60.0, 1) : null;
    }

    private SituacaoComponenteResponse calcularSituacao(TipoComponente componente, List<BolsaResumo> bolsas,
            List<RequisicaoResumo> solicitacoes, List<RequisicaoResumo> emAberto,
            LocalDate inicio, LocalDate fim, LocalDate hoje) {
        long disponiveis = bolsas.stream()
                .filter(bolsa -> bolsa.tipoComponente() == componente && estaDisponivel(bolsa, hoje))
                .count();
        long demandaAberta = emAberto.stream()
                .filter(solicitacao -> solicitacao.tipoComponente() == componente)
                .mapToLong(solicitacao -> solicitacao.quantidade() - solicitacao.bolsasAlocadas())
                .sum();
        long pedidasNoPeriodo = solicitacoes.stream()
                .filter(solicitacao -> solicitacao.tipoComponente() == componente)
                .filter(solicitacao -> dentro(solicitacao.criadaEm(), inicio, fim))
                .mapToLong(RequisicaoResumo::quantidade)
                .sum();

        double demandaDiaria = (double) pedidasNoPeriodo / (ChronoUnit.DAYS.between(inicio, fim) + 1);
        double probabilidade = probabilidadeDesabastecimento(disponiveis - demandaAberta, demandaDiaria * horizonteDias);

        return new SituacaoComponenteResponse(componente, disponiveis, demandaAberta, nivelCritico,
                disponiveis < nivelCritico, probabilidade);
    }

    /**
     * Chance de a demanda do horizonte passar do estoque livre, supondo que os pedidos
     * chegam como um processo de Poisson com a média diária observada no período:
     * P(D > estoqueLivre) = 1 - soma de k = 0 até estoqueLivre de e^-λ λ^k / k!.
     * Se a demanda já em aberto supera o estoque, a falta é certa.
     */
    static double probabilidadeDesabastecimento(long estoqueLivre, double demandaEsperada) {
        if (estoqueLivre < 0) {
            return 1.0;
        }
        if (demandaEsperada <= 0) {
            return 0.0;
        }
        double termo = Math.exp(-demandaEsperada);
        double acumulada = termo;
        for (long k = 1; k <= estoqueLivre; k++) {
            termo *= demandaEsperada / k;
            acumulada += termo;
        }
        return arredondar(Math.max(0.0, 1.0 - acumulada), 4);
    }

    private boolean estaDisponivel(BolsaResumo bolsa, LocalDate hoje) {
        return bolsa.disponivel() && !bolsa.dataValidade().isBefore(hoje);
    }

    private boolean estaEmAberto(RequisicaoResumo solicitacao) {
        return solicitacao.emAberto();
    }

    private static boolean dentro(LocalDate data, LocalDate inicio, LocalDate fim) {
        return data != null && !data.isBefore(inicio) && !data.isAfter(fim);
    }

    private static boolean dentro(LocalDateTime momento, LocalDate inicio, LocalDate fim) {
        return momento != null && dentro(momento.toLocalDate(), inicio, fim);
    }

    private static double arredondar(double valor, int casas) {
        double fator = Math.pow(10, casas);
        return Math.round(valor * fator) / fator;
    }

    private record ChaveEstoque(TipoComponente tipoComponente, TipoSanguineo tipoSanguineo) {
    }

    private record ChaveDemanda(String nomeHospital, TipoComponente tipoComponente, TipoSanguineo tipoSanguineo) {
    }
}
