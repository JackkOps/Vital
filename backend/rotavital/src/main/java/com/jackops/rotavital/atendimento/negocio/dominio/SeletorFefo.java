package com.jackops.rotavital.atendimento.negocio.dominio;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Serviço de domínio da regra FEFO (first expired, first out): entre as bolsas que a
 * requisição aceita, escolhe a que vence primeiro. Monta um {@link IndiceEstoque}
 * com as candidatas (hash por tipo e componente, cada chave com sua lista em ordem
 * FEFO) e consulta só as chaves dos doadores que a matriz ABO/Rh aceita. Empate de
 * validade fica com a de menor id, para a escolha ser sempre a mesma.
 */
public final class SeletorFefo {

    public Optional<BolsaCandidata> escolher(List<BolsaCandidata> candidatas, Requisicao requisicao,
            LocalDate validadeMinima) {
        return escolherVarias(candidatas, requisicao, validadeMinima, 1).stream().findFirst();
    }

    /**
     * Até {@code quantidade} bolsas para a requisição, na ordem FEFO. Cada escolhida
     * sai do índice, então a mesma bolsa não volta duas vezes. Se as candidatas vierem
     * da que vence por último para a que vence primeiro, cada inserção cai no início
     * da lista e a montagem do índice é linear.
     */
    public List<BolsaCandidata> escolherVarias(List<BolsaCandidata> candidatas, Requisicao requisicao,
            LocalDate validadeMinima, int quantidade) {
        IndiceEstoque indice = IndiceEstoque.com(candidatas);
        List<BolsaCandidata> escolhidas = new ArrayList<>();
        while (escolhidas.size() < quantidade) {
            BolsaCandidata bolsa = indice.alocar(requisicao, validadeMinima);
            if (bolsa == null) {
                break;
            }
            escolhidas.add(bolsa);
        }
        return escolhidas;
    }
}
