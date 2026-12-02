package com.jackops.rotavital.estoque.negocio.aplicacao;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.jackops.rotavital.estoque.dados.BolsaRepository;
import com.jackops.rotavital.estoque.negocio.aplicacao.dto.BolsaResumo;
import com.jackops.rotavital.estoque.negocio.dominio.StatusBolsa;

/** Consulta de leitura do Estoque para outros contextos (painel de Indicadores). */
@Service
public class ConsultaEstoque {

    private final BolsaRepository bolsaRepository;

    public ConsultaEstoque(BolsaRepository bolsaRepository) {
        this.bolsaRepository = bolsaRepository;
    }

    @Transactional(readOnly = true)
    public List<BolsaResumo> listarBolsas() {
        return bolsaRepository.findAll().stream()
                .map(bolsa -> new BolsaResumo(bolsa.getId(), bolsa.getTipoComponente(), bolsa.getTipoSanguineo(),
                        bolsa.getDataColeta(), bolsa.getDataValidade(),
                        bolsa.getStatus() == StatusBolsa.DISPONIVEL,
                        bolsa.getStatus() == StatusBolsa.DESCARTADA))
                .toList();
    }
}
