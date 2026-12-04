#include "roteirizacao.h"

#include <stdlib.h>

static int entrada_valida(const Grafo *grafo, int origem, const int *destinos, int quantidade_destinos) {
    if (quantidade_destinos <= 0 || origem < 0 || origem >= grafo->quantidade_vertices) {
        return 0;
    }
    for (int i = 0; i < quantidade_destinos; i++) {
        if (destinos[i] < 0 || destinos[i] >= grafo->quantidade_vertices) {
            return 0;
        }
    }
    return 1;
}

int rota_vizinho_mais_proximo(Grafo *grafo, int origem, const int *destinos, int quantidade_destinos,
                              Roteiro *saida) {
    if (!entrada_valida(grafo, origem, destinos, quantidade_destinos)) {
        return 0;
    }
    int vertices = grafo->quantidade_vertices;

    saida->ordem = malloc((size_t) quantidade_destinos * sizeof(int));
    saida->chegadas = malloc((size_t) quantidade_destinos * sizeof(long));
    /* Cada trecho tem no maximo todos os vertices; o primeiro de cada um repete o anterior. */
    saida->caminho = malloc(((size_t) quantidade_destinos * (size_t) vertices + 1) * sizeof(int));
    int *trecho = malloc((size_t) vertices * sizeof(int));
    int *visitado = calloc((size_t) quantidade_destinos, sizeof(int));
    if (saida->ordem == NULL || saida->chegadas == NULL || saida->caminho == NULL
            || trecho == NULL || visitado == NULL) {
        free(trecho);
        free(visitado);
        roteiro_destruir(saida);
        return 0;
    }

    saida->quantidade_destinos = quantidade_destinos;
    saida->tempo_total = 0;
    saida->distancia_total = 0.0;
    saida->tamanho_caminho = 0;
    saida->caminho[saida->tamanho_caminho++] = origem;

    int atual = origem;
    for (int passo = 0; passo < quantidade_destinos; passo++) {
        CaminhosMinimos caminhos;
        if (!grafo_menores_caminhos(grafo, atual, &caminhos)) {
            free(trecho);
            free(visitado);
            roteiro_destruir(saida);
            return 0;
        }

        int melhor = -1;
        for (int i = 0; i < quantidade_destinos; i++) {
            if (visitado[i] || !caminhos_alcancavel(&caminhos, destinos[i])) {
                continue;
            }
            if (melhor == -1
                    || caminhos.tempos[destinos[i]] < caminhos.tempos[destinos[melhor]]
                    || (caminhos.tempos[destinos[i]] == caminhos.tempos[destinos[melhor]]
                        && caminhos.distancias[destinos[i]] < caminhos.distancias[destinos[melhor]])) {
                melhor = i;
            }
        }
        if (melhor == -1) {
            caminhos_destruir(&caminhos);
            free(trecho);
            free(visitado);
            roteiro_destruir(saida);
            return 0;
        }

        int destino = destinos[melhor];
        int passos = caminhos_montar(&caminhos, destino, trecho, vertices);
        for (int p = 1; p < passos; p++) {
            saida->caminho[saida->tamanho_caminho++] = trecho[p];
        }
        saida->tempo_total += caminhos.tempos[destino];
        saida->distancia_total += caminhos.distancias[destino];
        saida->ordem[passo] = melhor;
        saida->chegadas[passo] = saida->tempo_total;
        visitado[melhor] = 1;
        atual = destino;
        caminhos_destruir(&caminhos);
    }

    free(trecho);
    free(visitado);
    return 1;
}

void roteiro_destruir(Roteiro *roteiro) {
    free(roteiro->ordem);
    free(roteiro->chegadas);
    free(roteiro->caminho);
    roteiro->ordem = NULL;
    roteiro->chegadas = NULL;
    roteiro->caminho = NULL;
    roteiro->quantidade_destinos = 0;
    roteiro->tamanho_caminho = 0;
}
