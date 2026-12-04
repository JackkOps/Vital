package com.jackops.rotavital.estoque.dados;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.jackops.rotavital.estoque.negocio.dominio.StatusBolsa;
import com.jackops.rotavital.compartilhado.dominio.TipoComponente;

import jakarta.persistence.LockModeType;

@Repository
public interface BolsaRepository extends JpaRepository<Bolsa, Long> {
    List<Bolsa> findByStatus(StatusBolsa status);
    List<Bolsa> findAllByOrderByIdAsc();
    Optional<Bolsa> findByIdentificador(String identificador);
    boolean existsByIdentificador(String identificador);
    List<Bolsa> findBySolicitacaoIdOrderByIdAsc(Long solicitacaoId);
    long countBySolicitacaoId(Long solicitacaoId);

    /** Linhas no formato [solicitacaoId, quantidade de bolsas reservadas]. */
    @Query("select b.solicitacaoId, count(b) from Bolsa b where b.solicitacaoId is not null group by b.solicitacaoId")
    List<Object[]> contarPorSolicitacao();

    /**
     * Busca as bolsas candidatas travando as linhas até o fim da transação, para que
     * duas alocações simultâneas não escolham a mesma bolsa. Vêm da que vence por
     * último para a que vence primeiro: assim cada inserção na lista FEFO do
     * Atendimento cai no início da lista, em tempo constante.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Bolsa b where b.status = :status and b.tipoComponente = :tipoComponente"
            + " order by b.dataValidade desc, b.id desc")
    List<Bolsa> travarPorStatusEComponente(@Param("status") StatusBolsa status,
                                           @Param("tipoComponente") TipoComponente tipoComponente);
}
