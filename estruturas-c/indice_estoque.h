#ifndef INDICE_ESTOQUE_H
#define INDICE_ESTOQUE_H

#include "bolsa.h"
#include "lista_fefo.h"

#define INDICE_TAMANHO_CHAVE 48

/*
 * Entrada da tabela hash: a chave "TIPO|COMPONENTE" (por exemplo
 * "O_NEG|HEMACIAS"), a lista FEFO das bolsas com essa chave e o proximo da
 * mesma posicao (encadeamento separado para tratar colisoes).
 */
typedef struct EntradaIndice {
    char chave[INDICE_TAMANHO_CHAVE];
    ListaFefo lista;
    struct EntradaIndice *proximo;
} EntradaIndice;

/*
 * Indice de estoque por hash: vetor de listas de entradas. Quando a
 * quantidade de chaves passa de 3/4 da capacidade, o vetor dobra.
 */
typedef struct IndiceEstoque {
    EntradaIndice **baldes;
    int capacidade;
    int quantidade_chaves;
} IndiceEstoque;

/*
 * Hash polinomial da chave: h = h * 31 + caractere, em 32 bits sem sinal.
 */
unsigned int indice_hash(const char *chave);

/*
 * Retorna 1 em sucesso e 0 se a capacidade nao for positiva ou faltar memoria.
 */
int indice_inicializar(IndiceEstoque *indice, int capacidade);

/*
 * Coloca a bolsa na lista FEFO da sua chave, criando a entrada se for a
 * primeira bolsa daquele tipo e componente. Retorna 1 em sucesso e 0 sem
 * memoria.
 */
int indice_inserir(IndiceEstoque *indice, Bolsa bolsa);

/*
 * Lista FEFO das bolsas do tipo e componente, ou NULL se nao houver nenhuma.
 */
ListaFefo *indice_buscar(const IndiceEstoque *indice, const char *tipo_sanguineo, const char *componente);

/*
 * Escolhe e retira do indice a bolsa para a requisicao: entre os doadores que
 * a matriz ABO/Rh aceita, consulta a lista de cada um pelo hash e fica com a
 * que vence primeiro sem passar da validade minima. Copia a bolsa em saida e
 * retorna 1; retorna 0 se nenhuma servir ou o tipo do receptor for invalido.
 */
int indice_alocar(IndiceEstoque *indice, const Requisicao *requisicao, const char *validade_minima, Bolsa *saida);

void indice_destruir(IndiceEstoque *indice);

#endif
