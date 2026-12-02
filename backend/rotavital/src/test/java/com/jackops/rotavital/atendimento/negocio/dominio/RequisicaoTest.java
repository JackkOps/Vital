package com.jackops.rotavital.atendimento.negocio.dominio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.jackops.rotavital.compartilhado.dominio.RegraDeNegocioException;
import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;
import com.jackops.rotavital.compartilhado.dominio.evento.EventoDeDominio;
import com.jackops.rotavital.compartilhado.dominio.evento.RequisicaoAtendida;

/**
 * Agregado Requisicao: Java puro, sem Spring e sem banco. Cada teste cobre uma
 * invariante da spec (specs/atendimento/spec.md).
 */
class RequisicaoTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 12, 2);
    private static final LocalDate VALIDADE_MINIMA = HOJE.plusDays(1);
    private static final LocalDateTime AGORA = HOJE.atTime(10, 0);

    @Test
    void nasceAguardandoNaFilaESemBolsas() {
        Requisicao requisicao = Requisicao.registrar("Hospital da Restauracao", TipoSanguineo.O_NEGATIVO,
                TipoComponente.HEMACIAS, new Quantidade(2), NivelUrgencia.EMERGENCIA, AGORA);

        assertEquals(StatusRequisicao.PENDENTE, requisicao.getStatus());
        assertEquals(2, requisicao.faltam());
        assertTrue(requisicao.getAlocacoes().isEmpty());
    }

    @Test
    void primeiraAlocacaoLevaParaEmAtendimento() {
        Requisicao requisicao = requisicao(2);

        requisicao.alocar(bolsa(1L, TipoSanguineo.O_NEGATIVO, 5), VALIDADE_MINIMA, AGORA);

        assertEquals(StatusRequisicao.EM_ATENDIMENTO, requisicao.getStatus());
        assertEquals(1, requisicao.faltam());
        assertNull(requisicao.getAtendidaEm());
    }

    @Test
    void alocacaoQueCompletaOPedidoLevaParaAtendidaEGeraEvento() {
        Requisicao requisicao = requisicao(2);

        requisicao.alocar(bolsa(1L, TipoSanguineo.O_NEGATIVO, 5), VALIDADE_MINIMA, AGORA);
        requisicao.alocar(bolsa(2L, TipoSanguineo.O_NEGATIVO, 6), VALIDADE_MINIMA, AGORA);

        assertEquals(StatusRequisicao.ATENDIDA, requisicao.getStatus());
        assertEquals(AGORA, requisicao.getAtendidaEm());
        List<EventoDeDominio> eventos = requisicao.retirarEventos();
        assertEquals(1, eventos.size());
        RequisicaoAtendida evento = assertInstanceOf(RequisicaoAtendida.class, eventos.get(0));
        assertEquals(7L, evento.requisicaoId());
        assertEquals("Hospital da Restauracao", evento.hospital());
        assertEquals(2, evento.quantidade());
        assertTrue(requisicao.retirarEventos().isEmpty());
    }

    @Test
    void naoPassaDaQuantidadePedida() { // I2
        Requisicao requisicao = requisicao(1);
        requisicao.alocar(bolsa(1L, TipoSanguineo.O_NEGATIVO, 5), VALIDADE_MINIMA, AGORA);

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> requisicao.alocar(bolsa(2L, TipoSanguineo.O_NEGATIVO, 5), VALIDADE_MINIMA, AGORA));

        assertEquals("Solicitação já recebeu a quantidade de bolsas pedida", erro.getMessage());
        assertEquals(1, requisicao.getAlocacoes().size());
    }

    @Test
    void recusaTipoSanguineoIncompativel() { // I3
        Requisicao requisicao = requisicao(2);

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> requisicao.alocar(bolsa(1L, TipoSanguineo.O_POSITIVO, 5), VALIDADE_MINIMA, AGORA));

        assertEquals("Tipo sanguíneo da bolsa incompatível com o receptor", erro.getMessage());
        assertEquals(StatusRequisicao.PENDENTE, requisicao.getStatus());
    }

    @Test
    void recusaComponenteDiferente() { // I3
        Requisicao requisicao = requisicao(2);
        BolsaCandidata plasma = new BolsaCandidata(1L, TipoSanguineo.O_NEGATIVO, TipoComponente.PLASMA,
                HOJE.plusDays(30));

        assertThrows(RegraDeNegocioException.class, () -> requisicao.alocar(plasma, VALIDADE_MINIMA, AGORA));
        assertFalse(requisicao.aceita(plasma, VALIDADE_MINIMA));
    }

    @Test
    void recusaBolsaSemValidadeMinima() { // I4
        Requisicao requisicao = requisicao(2);
        BolsaCandidata venceHoje = bolsa(1L, TipoSanguineo.O_NEGATIVO, 0);

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> requisicao.alocar(venceHoje, VALIDADE_MINIMA, AGORA));

        assertEquals("Bolsa sem a validade mínima para o transporte", erro.getMessage());
        assertTrue(requisicao.aceita(bolsa(2L, TipoSanguineo.O_NEGATIVO, 1), VALIDADE_MINIMA));
    }

    @Test
    void canceladaNaoRecebeBolsas() { // I5
        Requisicao requisicao = requisicao(2);
        requisicao.cancelar();

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> requisicao.alocar(bolsa(1L, TipoSanguineo.O_NEGATIVO, 5), VALIDADE_MINIMA, AGORA));

        assertEquals("Solicitação cancelada não recebe bolsas", erro.getMessage());
    }

    @Test
    void avisaQueNaoPodeReceberAntesDeProcurarBolsa() { // I2 e I5
        Requisicao completa = requisicao(1);
        completa.alocar(bolsa(1L, TipoSanguineo.O_NEGATIVO, 5), VALIDADE_MINIMA, AGORA);
        Requisicao cancelada = requisicao(1);
        cancelada.cancelar();

        assertThrows(RegraDeNegocioException.class, completa::verificarSePodeReceberBolsa);
        assertThrows(RegraDeNegocioException.class, cancelada::verificarSePodeReceberBolsa);
        requisicao(1).verificarSePodeReceberBolsa();
    }

    @Test
    void mesmaBolsaNaoEntraDuasVezes() { // I6
        Requisicao requisicao = requisicao(3);
        BolsaCandidata bolsa = bolsa(1L, TipoSanguineo.O_NEGATIVO, 5);
        requisicao.alocar(bolsa, VALIDADE_MINIMA, AGORA);

        assertFalse(requisicao.aceita(bolsa, VALIDADE_MINIMA));
        assertThrows(RegraDeNegocioException.class, () -> requisicao.alocar(bolsa, VALIDADE_MINIMA, AGORA));
        assertEquals(1, requisicao.getAlocacoes().size());
    }

    @Test
    void cancelarAlocacaoDeAtendidaVoltaParaEmAtendimento() {
        Requisicao requisicao = requisicao(1);
        requisicao.alocar(bolsa(1L, TipoSanguineo.O_NEGATIVO, 5), VALIDADE_MINIMA, AGORA);

        requisicao.cancelarAlocacao(1L);

        assertEquals(StatusRequisicao.EM_ATENDIMENTO, requisicao.getStatus());
        assertNull(requisicao.getAtendidaEm());
        assertEquals(1, requisicao.faltam());
    }

    @Test
    void cancelarAlocacaoQueNaoExisteEhRecusado() {
        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class,
                () -> requisicao(1).cancelarAlocacao(99L));
        assertEquals("Bolsa não está alocada", erro.getMessage());
    }

    @Test
    void cancelarDevolveAsBolsasAlocadas() { // I5
        Requisicao requisicao = requisicao(3);
        requisicao.alocar(bolsa(1L, TipoSanguineo.O_NEGATIVO, 5), VALIDADE_MINIMA, AGORA);
        requisicao.alocar(bolsa(2L, TipoSanguineo.O_NEGATIVO, 6), VALIDADE_MINIMA, AGORA);

        List<Long> liberadas = requisicao.cancelar();

        assertEquals(List.of(1L, 2L), liberadas);
        assertEquals(StatusRequisicao.CANCELADA, requisicao.getStatus());
        assertTrue(requisicao.getAlocacoes().isEmpty());
    }

    @Test
    void atendidaNaoPodeSerCancelada() { // I5
        Requisicao requisicao = requisicao(1);
        requisicao.alocar(bolsa(1L, TipoSanguineo.O_NEGATIVO, 5), VALIDADE_MINIMA, AGORA);

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, requisicao::cancelar);
        assertEquals("Solicitação já atendida não pode ser cancelada", erro.getMessage());
    }

    @Test
    void cancelarDuasVezesEhRecusado() {
        Requisicao requisicao = requisicao(1);
        requisicao.cancelar();

        RegraDeNegocioException erro = assertThrows(RegraDeNegocioException.class, requisicao::cancelar);
        assertEquals("Solicitação já está cancelada", erro.getMessage());
    }

    @Test
    void soPendenteIniciaAtendimento() { // I5
        Requisicao requisicao = requisicao(1);
        requisicao.iniciarAtendimento();

        assertEquals(StatusRequisicao.EM_ATENDIMENTO, requisicao.getStatus());
        assertThrows(RegraDeNegocioException.class, requisicao::iniciarAtendimento);
    }

    @Test
    void alocacoesNaoSaoAlteradasPorFora() {
        Requisicao requisicao = requisicao(2);
        requisicao.alocar(bolsa(1L, TipoSanguineo.O_NEGATIVO, 5), VALIDADE_MINIMA, AGORA);

        assertThrows(UnsupportedOperationException.class, () -> requisicao.getAlocacoes().clear());
        assertNotNull(requisicao.getAlocacoes().get(0).getAlocadaEm());
    }

    @Test
    void hospitalEhObrigatorio() {
        assertThrows(RegraDeNegocioException.class, () -> Requisicao.registrar(" ", TipoSanguineo.O_NEGATIVO,
                TipoComponente.HEMACIAS, new Quantidade(1), NivelUrgencia.ELETIVA, AGORA));
    }

    private static Requisicao requisicao(int quantidade) {
        return Requisicao.reconstituir(7L, "Hospital da Restauracao", TipoSanguineo.O_NEGATIVO,
                TipoComponente.HEMACIAS, new Quantidade(quantidade), NivelUrgencia.EMERGENCIA,
                StatusRequisicao.PENDENTE, AGORA.minusHours(1), null, List.of());
    }

    private static BolsaCandidata bolsa(Long id, TipoSanguineo tipo, int diasParaVencer) {
        return new BolsaCandidata(id, tipo, TipoComponente.HEMACIAS, HOJE.plusDays(diasParaVencer));
    }
}
