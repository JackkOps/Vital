#ifndef LISTA_FEFO_H
#define LISTA_FEFO_H

#include "bolsa.h"

/*
 * Lista encadeada mantida em ordem FEFO (first expired, first out): a bolsa
 * que vence primeiro fica no inicio. Usa o mesmo No da lista de estoque.
 */
typedef struct ListaFefo {
    No *inicio;
    int tamanho;
} ListaFefo;

/*
 * 1 se a bolsa a sai antes da b na ordem FEFO: validade menor ou, no empate,
 * identificador menor. Datas no formato AAAA-MM-DD comparam certo com strcmp.
 */
int fefo_vem_antes(const Bolsa *a, const Bolsa *b);

void fefo_inicializar(ListaFefo *lista);

/*
 * Insere a bolsa na posicao que mantem a lista ordenada por data de validade
 * e, no empate, por identificador. Retorna 1 em sucesso e 0 sem memoria.
 */
int fefo_inserir(ListaFefo *lista, Bolsa bolsa);

/*
 * Primeira bolsa (a que vence antes) com validade igual ou posterior a
 * validade_minima ("AAAA-MM-DD"), ou NULL se nenhuma servir.
 */
Bolsa *fefo_primeira_valida(ListaFefo *lista, const char *validade_minima);

/*
 * Remove a bolsa pelo identificador. Retorna 1 se removeu e 0 se nao achou.
 */
int fefo_remover(ListaFefo *lista, const char *identificador);

void fefo_destruir(ListaFefo *lista);

#endif
