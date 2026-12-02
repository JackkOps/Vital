package com.jackops.rotavital.atendimento.dados;

import java.util.List;

import org.springframework.stereotype.Component;

import com.jackops.rotavital.atendimento.negocio.dominio.Alocacao;
import com.jackops.rotavital.atendimento.negocio.dominio.BolsaCandidata;
import com.jackops.rotavital.atendimento.negocio.dominio.EstoqueDeBolsas;
import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.estoque.negocio.aplicacao.ReservaDeBolsas;
import com.jackops.rotavital.estoque.negocio.aplicacao.dto.BolsaParaAlocacao;

/**
 * Camada anticorrupção do Atendimento para o Estoque: traduz o que o serviço aberto
 * {@link ReservaDeBolsas} publica para os objetos do domínio do Atendimento. O
 * Atendimento nunca lê a tabela de bolsas diretamente.
 */
@Component
public class EstoqueGateway implements EstoqueDeBolsas {

    private final ReservaDeBolsas reservaDeBolsas;

    public EstoqueGateway(ReservaDeBolsas reservaDeBolsas) {
        this.reservaDeBolsas = reservaDeBolsas;
    }

    @Override
    public List<BolsaCandidata> disponiveis(TipoComponente componente) {
        return reservaDeBolsas.travarDisponiveis(componente).stream()
                .map(EstoqueGateway::paraCandidata)
                .toList();
    }

    /** Alocações gravadas da requisição. O Estoque não guarda o momento da reserva. */
    List<Alocacao> alocacoesDa(Long requisicaoId) {
        return reservaDeBolsas.reservadasPara(requisicaoId).stream()
                .map(bolsa -> new Alocacao(bolsa.id(), bolsa.dataValidade(), null))
                .toList();
    }

    void reservar(Long bolsaId, Long requisicaoId) {
        reservaDeBolsas.reservar(bolsaId, requisicaoId);
    }

    void liberar(Long bolsaId) {
        reservaDeBolsas.liberar(bolsaId);
    }

    private static BolsaCandidata paraCandidata(BolsaParaAlocacao bolsa) {
        return new BolsaCandidata(bolsa.id(), bolsa.tipoSanguineo(), bolsa.tipoComponente(),
                bolsa.dataValidade());
    }
}
