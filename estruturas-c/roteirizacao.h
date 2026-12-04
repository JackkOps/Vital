#ifndef ROTEIRIZACAO_H
#define ROTEIRIZACAO_H

#include "grafo.h"

/*
 * Resultado da roteirizacao: em que ordem os destinos sao visitados (indices
 * do vetor de destinos), o tempo acumulado ao chegar em cada um, os vertices
 * percorridos da origem ate o ultimo destino e os totais.
 */
typedef struct Roteiro {
    int quantidade_destinos;
    int *ordem;
    long *chegadas;
    int *caminho;
    int tamanho_caminho;
    long tempo_total;
    double distancia_total;
} Roteiro;

/*
 * Heuristica do vizinho mais proximo: a partir da origem, roda o Dijkstra do
 * ponto atual e vai para o destino ainda nao visitado de menor tempo (empate:
 * menor distancia, depois o que vem antes no vetor). Repete ate visitar todos.
 * Retorna 1 em sucesso e 0 se a entrada for invalida, algum destino ficar
 * inalcancavel ou faltar memoria. Em sucesso, liberar com roteiro_destruir.
 */
int rota_vizinho_mais_proximo(Grafo *grafo, int origem, const int *destinos, int quantidade_destinos,
                              Roteiro *saida);

void roteiro_destruir(Roteiro *roteiro);

#endif
