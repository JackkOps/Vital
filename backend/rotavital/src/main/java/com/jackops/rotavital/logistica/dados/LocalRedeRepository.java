package com.jackops.rotavital.logistica.dados;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


@Repository
public interface LocalRedeRepository extends JpaRepository<LocalRede, Long> {
    List<LocalRede> findAllByOrderByIdAsc();
    Optional<LocalRede> findByNomeIgnoreCase(String nome);
}
