#include "indice_estoque.h"

#include "compatibilidade.h"

#include <stdio.h>
#include <stdlib.h>
#include <string.h>

static void montar_chave(char *chave, const char *tipo_sanguineo, const char *componente) {
    snprintf(chave, INDICE_TAMANHO_CHAVE, "%s|%s", tipo_sanguineo, componente);
}

unsigned int indice_hash(const char *chave) {
    unsigned int hash = 0;
    for (const char *c = chave; *c != '\0'; c++) {
        hash = hash * 31 + (unsigned char) *c;
    }
    return hash;
}

static EntradaIndice *procurar(const IndiceEstoque *indice, const char *chave) {
    EntradaIndice *atual = indice->baldes[indice_hash(chave) % (unsigned int) indice->capacidade];
    while (atual != NULL && strcmp(atual->chave, chave) != 0) {
        atual = atual->proximo;
    }
    return atual;
}

int indice_inicializar(IndiceEstoque *indice, int capacidade) {
    if (capacidade <= 0) {
        return 0;
    }
    indice->baldes = calloc((size_t) capacidade, sizeof(EntradaIndice *));
    if (indice->baldes == NULL) {
        return 0;
    }
    indice->capacidade = capacidade;
    indice->quantidade_chaves = 0;
    return 1;
}

/*
 * Dobra o vetor e religa cada entrada na nova posicao, sem copiar as listas.
 */
static int redimensionar(IndiceEstoque *indice) {
    int nova_capacidade = indice->capacidade * 2;
    EntradaIndice **novos = calloc((size_t) nova_capacidade, sizeof(EntradaIndice *));
    if (novos == NULL) {
        return 0;
    }
    for (int i = 0; i < indice->capacidade; i++) {
        EntradaIndice *atual = indice->baldes[i];
        while (atual != NULL) {
            EntradaIndice *proximo = atual->proximo;
            unsigned int posicao = indice_hash(atual->chave) % (unsigned int) nova_capacidade;
            atual->proximo = novos[posicao];
            novos[posicao] = atual;
            atual = proximo;
        }
    }
    free(indice->baldes);
    indice->baldes = novos;
    indice->capacidade = nova_capacidade;
    return 1;
}

int indice_inserir(IndiceEstoque *indice, Bolsa bolsa) {
    char chave[INDICE_TAMANHO_CHAVE];
    montar_chave(chave, bolsa.tipo_sanguineo, bolsa.componente);

    EntradaIndice *entrada = procurar(indice, chave);
    if (entrada == NULL) {
        if ((indice->quantidade_chaves + 1) * 4 > indice->capacidade * 3 && !redimensionar(indice)) {
            return 0;
        }
        entrada = malloc(sizeof(EntradaIndice));
        if (entrada == NULL) {
            return 0;
        }
        strcpy(entrada->chave, chave);
        fefo_inicializar(&entrada->lista);
        unsigned int posicao = indice_hash(chave) % (unsigned int) indice->capacidade;
        entrada->proximo = indice->baldes[posicao];
        indice->baldes[posicao] = entrada;
        indice->quantidade_chaves++;
    }
    return fefo_inserir(&entrada->lista, bolsa);
}

ListaFefo *indice_buscar(const IndiceEstoque *indice, const char *tipo_sanguineo, const char *componente) {
    char chave[INDICE_TAMANHO_CHAVE];
    montar_chave(chave, tipo_sanguineo, componente);
    EntradaIndice *entrada = procurar(indice, chave);
    return entrada == NULL ? NULL : &entrada->lista;
}

int indice_alocar(IndiceEstoque *indice, const Requisicao *requisicao, const char *validade_minima, Bolsa *saida) {
    int doadores[QUANTIDADE_TIPOS];
    int quantidade = doadores_compativeis(tipo_de_texto(requisicao->tipo_sanguineo), doadores);

    ListaFefo *lista_escolhida = NULL;
    Bolsa *escolhida = NULL;
    for (int i = 0; i < quantidade; i++) {
        ListaFefo *lista = indice_buscar(indice, tipo_para_texto(doadores[i]), requisicao->componente);
        if (lista == NULL) {
            continue;
        }
        Bolsa *candidata = fefo_primeira_valida(lista, validade_minima);
        if (candidata != NULL && (escolhida == NULL || fefo_vem_antes(candidata, escolhida))) {
            escolhida = candidata;
            lista_escolhida = lista;
        }
    }
    if (escolhida == NULL) {
        return 0;
    }
    *saida = *escolhida;
    fefo_remover(lista_escolhida, saida->identificador);
    return 1;
}

void indice_destruir(IndiceEstoque *indice) {
    for (int i = 0; i < indice->capacidade; i++) {
        EntradaIndice *atual = indice->baldes[i];
        while (atual != NULL) {
            EntradaIndice *proximo = atual->proximo;
            fefo_destruir(&atual->lista);
            free(atual);
            atual = proximo;
        }
    }
    free(indice->baldes);
    indice->baldes = NULL;
    indice->capacidade = 0;
    indice->quantidade_chaves = 0;
}
