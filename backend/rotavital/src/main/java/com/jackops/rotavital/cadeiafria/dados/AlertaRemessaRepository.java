package com.jackops.rotavital.cadeiafria.dados;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


@Repository
public interface AlertaRemessaRepository extends JpaRepository<AlertaRemessa, Long> {
    List<AlertaRemessa> findByRemessaIdOrderByIdAsc(Long remessaId);
}
