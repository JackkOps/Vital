package com.jackops.rotavital.logistica.dados;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.jackops.rotavital.logistica.negocio.dominio.TipoLocal;

@Repository
public interface LocalRedeRepository extends JpaRepository<LocalRede, Long> {
    List<LocalRede> findAllByOrderByIdAsc();
    Optional<LocalRede> findByNomeIgnoreCase(String nome);
    Optional<LocalRede> findFirstByTipoOrderByIdAsc(TipoLocal tipo);
}
