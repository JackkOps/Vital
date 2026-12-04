package com.jackops.rotavital.atendimento.negocio.dominio;

import java.util.function.Predicate;

import com.jackops.rotavital.compartilhado.estrutura.No;

/**
 * Lista encadeada mantida em ordem FEFO (first expired, first out): a bolsa que
 * vence primeiro fica no início. Cada inserção procura a posição certa, então a
 * lista nunca precisa ser ordenada depois. Usa o mesmo {@link No} da lista de
 * estoque, da fila e da pilha.
 */
public final class ListaFefo {

    private No<BolsaCandidata> inicio;
    private int tamanho;

    public ListaFefo() {
        this.inicio = null;
        this.tamanho = 0;
    }

    /** A bolsa a sai antes da b: validade menor ou, no empate, id menor. */
    public static boolean vemAntes(BolsaCandidata a, BolsaCandidata b) {
        int comparacao = a.validade().compareTo(b.validade());
        if (comparacao != 0) {
            return comparacao < 0;
        }
        return a.bolsaId() < b.bolsaId();
    }

    /** Insere a bolsa na posição que mantém a ordem FEFO. */
    public void inserir(BolsaCandidata bolsa) {
        No<BolsaCandidata> novo = new No<>(bolsa);

        if (inicio == null || vemAntes(bolsa, inicio.getValor())) {
            novo.setProximo(inicio);
            inicio = novo;
        } else {
            No<BolsaCandidata> atual = inicio;
            while (atual.getProximo() != null && !vemAntes(bolsa, atual.getProximo().getValor())) {
                atual = atual.getProximo();
            }
            novo.setProximo(atual.getProximo());
            atual.setProximo(novo);
        }
        tamanho++;
    }

    /**
     * Primeira bolsa, na ordem FEFO, que atende à condição (por exemplo, a regra da
     * requisição com a validade mínima), ou null se nenhuma atender.
     */
    public BolsaCandidata primeiraQue(Predicate<BolsaCandidata> condicao) {
        No<BolsaCandidata> atual = inicio;
        while (atual != null) {
            if (condicao.test(atual.getValor())) {
                return atual.getValor();
            }
            atual = atual.getProximo();
        }
        return null;
    }

    /** Remove a bolsa pelo id. Retorna false se ela não estiver na lista. */
    public boolean remover(Long bolsaId) {
        No<BolsaCandidata> anterior = null;
        No<BolsaCandidata> atual = inicio;
        while (atual != null && !atual.getValor().bolsaId().equals(bolsaId)) {
            anterior = atual;
            atual = atual.getProximo();
        }
        if (atual == null) {
            return false;
        }
        if (anterior == null) {
            inicio = atual.getProximo();
        } else {
            anterior.setProximo(atual.getProximo());
        }
        atual.setProximo(null);
        tamanho--;
        return true;
    }

    public int tamanho() {
        return tamanho;
    }

    /** As bolsas na ordem FEFO, em um vetor novo. */
    public BolsaCandidata[] paraVetor() {
        BolsaCandidata[] bolsas = new BolsaCandidata[tamanho];
        int indice = 0;
        for (No<BolsaCandidata> atual = inicio; atual != null; atual = atual.getProximo()) {
            bolsas[indice++] = atual.getValor();
        }
        return bolsas;
    }
}
