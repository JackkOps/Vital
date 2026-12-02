package com.jackops.rotavital.logistica.dados;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


@Repository
public interface RotaRepository extends JpaRepository<Rota, Long> {
    List<Rota> findAllByOrderByIdDesc();
}
