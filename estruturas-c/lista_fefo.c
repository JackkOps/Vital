#include "lista_fefo.h"

#include <stdlib.h>
#include <string.h>

int fefo_vem_antes(const Bolsa *a, const Bolsa *b) {
    int comparacao = strcmp(a->data_validade, b->data_validade);
    if (comparacao != 0) {
        return comparacao < 0;
    }
    return strcmp(a->identificador, b->identificador) < 0;
}

void fefo_inicializar(ListaFefo *lista) {
    lista->inicio = NULL;
    lista->tamanho = 0;
}

int fefo_inserir(ListaFefo *lista, Bolsa bolsa) {
    No *novo = malloc(sizeof(No));
    if (novo == NULL) {
        return 0;
    }
    novo->bolsa = bolsa;

    if (lista->inicio == NULL || fefo_vem_antes(&bolsa, &lista->inicio->bolsa)) {
        novo->proximo = lista->inicio;
        lista->inicio = novo;
    } else {
        No *atual = lista->inicio;
        while (atual->proximo != NULL && !fefo_vem_antes(&bolsa, &atual->proximo->bolsa)) {
            atual = atual->proximo;
        }
        novo->proximo = atual->proximo;
        atual->proximo = novo;
    }
    lista->tamanho++;
    return 1;
}

Bolsa *fefo_primeira_valida(ListaFefo *lista, const char *validade_minima) {
    No *atual = lista->inicio;
    while (atual != NULL) {
        if (strcmp(atual->bolsa.data_validade, validade_minima) >= 0) {
            return &atual->bolsa;
        }
        atual = atual->proximo;
    }
    return NULL;
}

int fefo_remover(ListaFefo *lista, const char *identificador) {
    No *anterior = NULL;
    No *atual = lista->inicio;
    while (atual != NULL && strcmp(atual->bolsa.identificador, identificador) != 0) {
        anterior = atual;
        atual = atual->proximo;
    }
    if (atual == NULL) {
        return 0;
    }
    if (anterior == NULL) {
        lista->inicio = atual->proximo;
    } else {
        anterior->proximo = atual->proximo;
    }
    free(atual);
    lista->tamanho--;
    return 1;
}

void fefo_destruir(ListaFefo *lista) {
    No *atual = lista->inicio;
    while (atual != NULL) {
        No *proximo = atual->proximo;
        free(atual);
        atual = proximo;
    }
    lista->inicio = NULL;
    lista->tamanho = 0;
}
