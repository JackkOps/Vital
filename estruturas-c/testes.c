#include "compatibilidade.h"
#include "fila_requisicoes.h"
#include "grafo.h"
#include "heap_minimo.h"
#include "indice_estoque.h"
#include "lista_estoque.h"
#include "lista_fefo.h"
#include "pilha_historico.h"
#include "roteirizacao.h"

#include <assert.h>
#include <stdio.h>
#include <string.h>

static Bolsa criar_bolsa(const char *identificador) {
    Bolsa bolsa = {"", "A_POS", "HEMACIAS", "2026-10-01", "2026-11-01", 450, "DISPONIVEL"};
    strcpy(bolsa.identificador, identificador);
    return bolsa;
}

static Requisicao criar_requisicao(const char *identificador) {
    Requisicao requisicao = {"", "Hospital Central", "A_POS", "HEMACIAS", 2};
    strcpy(requisicao.identificador, identificador);
    return requisicao;
}

static OperacaoHistorico criar_operacao(const char *descricao) {
    OperacaoHistorico operacao = {""};
    strcpy(operacao.descricao, descricao);
    return operacao;
}

static int total_listado = 0;

static void contar_bolsa(Bolsa *bolsa) {
    assert(bolsa != NULL);
    total_listado++;
}

static void testar_lista_estoque(void) {
    ListaEstoque lista;
    lista_inicializar(&lista);

    assert(lista_buscar(&lista, "B001") == NULL);
    assert(lista_remover(&lista, "B001") == 0);

    assert(lista_inserir(&lista, criar_bolsa("B001")) == 1);
    assert(lista_inserir(&lista, criar_bolsa("B002")) == 1);
    assert(lista_inserir(&lista, criar_bolsa("B003")) == 1);
    assert(lista_inserir(&lista, criar_bolsa("B002")) == 0);

    assert(lista_buscar(&lista, "B001") != NULL);
    assert(strcmp(lista_buscar(&lista, "B002")->identificador, "B002") == 0);

    total_listado = 0;
    lista_listar(&lista, contar_bolsa);
    assert(total_listado == 3);

    assert(lista_remover(&lista, "B001") == 1);
    assert(lista_buscar(&lista, "B001") == NULL);
    assert(lista_remover(&lista, "B003") == 1);
    assert(lista_buscar(&lista, "B003") == NULL);
    assert(lista_inserir(&lista, criar_bolsa("B004")) == 1);
    assert(lista_inserir(&lista, criar_bolsa("B005")) == 1);
    assert(lista_remover(&lista, "B004") == 1);
    assert(lista_buscar(&lista, "B002") != NULL);
    assert(lista_buscar(&lista, "B005") != NULL);
    assert(lista_remover(&lista, "NAO_EXISTE") == 0);

    lista_destruir(&lista);
    assert(lista.inicio == NULL);
}

static void testar_fila_requisicoes(void) {
    FilaRequisicoes fila;
    Requisicao removida;
    fila_inicializar(&fila);

    assert(fila_vazia(&fila) == 1);
    assert(fila_frente(&fila) == NULL);
    assert(fila_desenfileirar(&fila, &removida) == 0);

    assert(fila_enfileirar(&fila, criar_requisicao("R001")) == 1);
    assert(fila_enfileirar(&fila, criar_requisicao("R002")) == 1);
    assert(fila_enfileirar(&fila, criar_requisicao("R003")) == 1);
    assert(strcmp(fila_frente(&fila)->identificador, "R001") == 0);

    assert(fila_desenfileirar(&fila, &removida) == 1);
    assert(strcmp(removida.identificador, "R001") == 0);
    assert(fila_desenfileirar(&fila, &removida) == 1);
    assert(strcmp(removida.identificador, "R002") == 0);
    assert(fila_desenfileirar(&fila, &removida) == 1);
    assert(strcmp(removida.identificador, "R003") == 0);
    assert(fila_vazia(&fila) == 1);

    fila_destruir(&fila);
}

static void testar_pilha_historico(void) {
    PilhaHistorico pilha;
    OperacaoHistorico removida;
    pilha_inicializar(&pilha);

    assert(pilha_vazia(&pilha) == 1);
    assert(pilha_topo(&pilha) == NULL);
    assert(pilha_desempilhar(&pilha, &removida) == 0);

    assert(pilha_empilhar(&pilha, criar_operacao("cadastro B001")) == 1);
    assert(pilha_empilhar(&pilha, criar_operacao("cadastro B002")) == 1);
    assert(pilha_empilhar(&pilha, criar_operacao("remocao B001")) == 1);
    assert(strcmp(pilha_topo(&pilha)->descricao, "remocao B001") == 0);

    assert(pilha_desempilhar(&pilha, &removida) == 1);
    assert(strcmp(removida.descricao, "remocao B001") == 0);
    assert(pilha_desempilhar(&pilha, &removida) == 1);
    assert(strcmp(removida.descricao, "cadastro B002") == 0);
    assert(pilha_desempilhar(&pilha, &removida) == 1);
    assert(strcmp(removida.descricao, "cadastro B001") == 0);
    assert(pilha_vazia(&pilha) == 1);

    pilha_destruir(&pilha);
}

static void testar_heap_minimo(void) {
    HeapMinimo heap;
    ItemHeap item;
    long distancias[] = {40, 5, 27, 5, 100, 0, 13};
    long anterior = -1;

    assert(heap_inicializar(&heap, 2) == 1);
    assert(heap_vazio(&heap) == 1);
    assert(heap_remover_minimo(&heap, &item) == 0);

    /* Capacidade inicial 2: o vetor precisa crescer durante as insercoes. */
    for (int i = 0; i < 7; i++) {
        assert(heap_inserir(&heap, i, distancias[i]) == 1);
    }
    assert(heap.tamanho == 7);

    while (heap_remover_minimo(&heap, &item)) {
        assert(item.distancia >= anterior);
        anterior = item.distancia;
    }
    assert(anterior == 100);
    assert(heap_vazio(&heap) == 1);

    assert(heap_inserir(&heap, 7, 30) == 1);
    assert(heap_inserir(&heap, 3, 10) == 1);
    assert(heap_inserir(&heap, 9, 20) == 1);
    assert(heap_remover_minimo(&heap, &item) == 1 && item.vertice == 3);
    assert(heap_remover_minimo(&heap, &item) == 1 && item.vertice == 9);
    assert(heap_remover_minimo(&heap, &item) == 1 && item.vertice == 7);

    heap_destruir(&heap);
    assert(heap.itens == NULL);
}

static void testar_grafo_caminho_minimo(void) {
    Grafo grafo;
    CaminhosMinimos caminhos;
    int caminho[3];

    /* 0 -> 2 direto leva 50; passando por 1 leva 10 + 15 = 25. */
    assert(grafo_inicializar(&grafo, 3) == 1);
    assert(grafo_adicionar_aresta_dupla(&grafo, 0, 2, 50, 20.0) == 1);
    assert(grafo_adicionar_aresta_dupla(&grafo, 0, 1, 10, 8.0) == 1);
    assert(grafo_adicionar_aresta_dupla(&grafo, 1, 2, 15, 9.0) == 1);

    assert(grafo_menores_caminhos(&grafo, 0, &caminhos) == 1);
    assert(caminhos.tempos[2] == 25);
    assert(caminhos.distancias[2] == 17.0);
    assert(caminhos_montar(&caminhos, 2, caminho, 3) == 3);
    assert(caminho[0] == 0 && caminho[1] == 1 && caminho[2] == 2);
    assert(caminhos_montar(&caminhos, 2, caminho, 2) == 0);
    caminhos_destruir(&caminhos);

    grafo_destruir(&grafo);
    assert(grafo.adjacencias == NULL);
}

static void testar_grafo_desempate_e_inalcancavel(void) {
    Grafo grafo;
    CaminhosMinimos caminhos;
    int caminho[4];

    /* Dois caminhos de 20 min ate o 3: fica o de menor distancia (por 2). O 4 fica isolado. */
    assert(grafo_inicializar(&grafo, 5) == 1);
    assert(grafo_adicionar_aresta_dupla(&grafo, 0, 1, 10, 9.0) == 1);
    assert(grafo_adicionar_aresta_dupla(&grafo, 1, 3, 10, 9.0) == 1);
    assert(grafo_adicionar_aresta_dupla(&grafo, 0, 2, 10, 2.0) == 1);
    assert(grafo_adicionar_aresta_dupla(&grafo, 2, 3, 10, 2.0) == 1);

    assert(grafo_menores_caminhos(&grafo, 0, &caminhos) == 1);
    assert(caminhos.tempos[3] == 20);
    assert(caminhos_montar(&caminhos, 3, caminho, 4) == 3);
    assert(caminho[1] == 2);
    assert(caminhos_alcancavel(&caminhos, 4) == 0);
    assert(caminhos.tempos[4] == GRAFO_INALCANCAVEL);
    assert(caminhos_montar(&caminhos, 4, caminho, 4) == 0);
    assert(caminhos_montar(&caminhos, 0, caminho, 4) == 1 && caminho[0] == 0);
    caminhos_destruir(&caminhos);

    grafo_destruir(&grafo);
}

static void testar_grafo_entradas_invalidas(void) {
    Grafo grafo;
    CaminhosMinimos caminhos;

    assert(grafo_inicializar(&grafo, -1) == 0);
    assert(grafo_inicializar(&grafo, 2) == 1);
    assert(grafo_adicionar_aresta(&grafo, 0, 5, 1, 1.0) == 0);
    assert(grafo_adicionar_aresta(&grafo, 0, 1, -1, 1.0) == 0);
    assert(grafo_menores_caminhos(&grafo, 2, &caminhos) == 0);

    /* Aresta simples so vale em um sentido. */
    assert(grafo_adicionar_aresta(&grafo, 0, 1, 5, 1.0) == 1);
    assert(grafo_menores_caminhos(&grafo, 1, &caminhos) == 1);
    assert(caminhos_alcancavel(&caminhos, 0) == 0);
    caminhos_destruir(&caminhos);

    grafo_destruir(&grafo);
}

/*
 * Mesma rede da migration V4 do backend (ids - 1): HEMOPE ate o Hospital
 * Getulio Vargas leva 21 min passando pelo Agamenon Magalhaes.
 */
static void testar_grafo_rede_recife(void) {
    Grafo grafo;
    CaminhosMinimos caminhos;
    int caminho[10];
    int trechos[][2] = {{0, 1}, {0, 2}, {0, 3}, {1, 2}, {1, 4}, {3, 4}, {4, 5}, {5, 6}, {0, 6}, {6, 7}, {0, 7}, {6, 8}};
    long tempos[] = {8, 10, 12, 6, 14, 9, 11, 13, 25, 30, 40, 200};
    double distancias[] = {3.2, 4.5, 5.0, 2.1, 6.0, 3.8, 4.7, 5.9, 11.0, 24.0, 32.0, 245.0};

    assert(grafo_inicializar(&grafo, 10) == 1);
    for (int i = 0; i < 12; i++) {
        assert(grafo_adicionar_aresta_dupla(&grafo, trechos[i][0], trechos[i][1], tempos[i], distancias[i]) == 1);
    }

    assert(grafo_menores_caminhos(&grafo, 0, &caminhos) == 1);
    assert(caminhos.tempos[4] == 21);
    assert(caminhos_montar(&caminhos, 4, caminho, 10) == 3);
    assert(caminho[0] == 0 && caminho[1] == 3 && caminho[2] == 4);
    assert(caminhos.tempos[8] == 225);
    assert(caminhos_alcancavel(&caminhos, 9) == 0);
    caminhos_destruir(&caminhos);

    grafo_destruir(&grafo);
}

/* ---------------------------------------------------------------------------
 * Unidade 2: matriz ABO/Rh, FEFO, indice hash e roteirizacao
 * ------------------------------------------------------------------------- */

static Bolsa bolsa_com(const char *identificador, const char *tipo, const char *componente, const char *validade) {
    Bolsa bolsa = {"", "", "", "2026-11-01", "", 450, "DISPONIVEL"};
    strcpy(bolsa.identificador, identificador);
    strcpy(bolsa.tipo_sanguineo, tipo);
    strcpy(bolsa.componente, componente);
    strcpy(bolsa.data_validade, validade);
    return bolsa;
}

/*
 * Tabela escrita a mao, independente da matriz: quem cada receptor aceita.
 */
static void testar_matriz_compatibilidade(void) {
    const char *aceitos[QUANTIDADE_TIPOS][QUANTIDADE_TIPOS + 1] = {
        /* A+  */ {"A_POS", "A_NEG", "O_POS", "O_NEG", NULL},
        /* A-  */ {"A_NEG", "O_NEG", NULL},
        /* B+  */ {"B_POS", "B_NEG", "O_POS", "O_NEG", NULL},
        /* B-  */ {"B_NEG", "O_NEG", NULL},
        /* AB+ */ {"A_POS", "A_NEG", "B_POS", "B_NEG", "AB_POS", "AB_NEG", "O_POS", "O_NEG", NULL},
        /* AB- */ {"A_NEG", "B_NEG", "AB_NEG", "O_NEG", NULL},
        /* O+  */ {"O_POS", "O_NEG", NULL},
        /* O-  */ {"O_NEG", NULL}
    };
    int compativeis = 0;
    for (int receptor = 0; receptor < QUANTIDADE_TIPOS; receptor++) {
        for (int doador = 0; doador < QUANTIDADE_TIPOS; doador++) {
            int esperado = 0;
            for (int i = 0; aceitos[receptor][i] != NULL; i++) {
                if (tipo_de_texto(aceitos[receptor][i]) == doador) {
                    esperado = 1;
                }
            }
            assert(compativel(receptor, doador) == esperado);
            compativeis += esperado;
        }
    }
    assert(compativeis == 27);

    /* Compatibilidades */
    for (int receptor = 0; receptor < QUANTIDADE_TIPOS; receptor++) {
        assert(compativel(receptor, TIPO_O_NEG) == 1);
        assert(compativel(TIPO_AB_POS, receptor) == 1);
        assert(compativel(receptor, receptor) == 1);
    }
    assert(compativel(TIPO_A_POS, TIPO_A_NEG) == 1);
    assert(compativel(TIPO_AB_NEG, TIPO_B_NEG) == 1);

    /* Incompatibilidades: ABO e Rh */
    assert(compativel(TIPO_A_POS, TIPO_B_POS) == 0);
    assert(compativel(TIPO_B_NEG, TIPO_A_NEG) == 0);
    assert(compativel(TIPO_O_POS, TIPO_A_POS) == 0);
    assert(compativel(TIPO_A_NEG, TIPO_A_POS) == 0);
    assert(compativel(TIPO_O_NEG, TIPO_O_POS) == 0);
    assert(compativel(TIPO_AB_NEG, TIPO_AB_POS) == 0);

    int doadores[QUANTIDADE_TIPOS];
    assert(doadores_compativeis(TIPO_O_NEG, doadores) == 1 && doadores[0] == TIPO_O_NEG);
    assert(doadores_compativeis(TIPO_AB_POS, doadores) == QUANTIDADE_TIPOS);

    /* Entradas invalidas */
    assert(tipo_de_texto("X_POS") == TIPO_INVALIDO);
    assert(tipo_de_texto(NULL) == TIPO_INVALIDO);
    assert(tipo_para_texto(QUANTIDADE_TIPOS) == NULL);
    assert(compativel(TIPO_INVALIDO, TIPO_O_NEG) == 0);
    assert(compativel(TIPO_A_POS, QUANTIDADE_TIPOS) == 0);
    assert(doadores_compativeis(TIPO_INVALIDO, doadores) == 0);
}

static void testar_lista_fefo(void) {
    ListaFefo lista;
    fefo_inicializar(&lista);
    assert(fefo_primeira_valida(&lista, "2026-12-01") == NULL);

    assert(fefo_inserir(&lista, bolsa_com("B1", "O_NEG", "HEMACIAS", "2026-12-20")) == 1);
    assert(fefo_inserir(&lista, bolsa_com("B4", "O_NEG", "HEMACIAS", "2026-12-05")) == 1);
    assert(fefo_inserir(&lista, bolsa_com("B3", "O_NEG", "HEMACIAS", "2026-12-10")) == 1);
    assert(fefo_inserir(&lista, bolsa_com("B2", "O_NEG", "HEMACIAS", "2026-12-05")) == 1);
    assert(lista.tamanho == 4);

    /* Ordem por validade; empate de validade pelo identificador. */
    const char *esperada[] = {"B2", "B4", "B3", "B1"};
    No *atual = lista.inicio;
    for (int i = 0; i < 4; i++) {
        assert(strcmp(atual->bolsa.identificador, esperada[i]) == 0);
        atual = atual->proximo;
    }
    assert(atual == NULL);

    assert(strcmp(fefo_primeira_valida(&lista, "2026-12-05")->identificador, "B2") == 0);
    assert(strcmp(fefo_primeira_valida(&lista, "2026-12-06")->identificador, "B3") == 0);
    assert(fefo_primeira_valida(&lista, "2026-12-21") == NULL);

    assert(fefo_remover(&lista, "B2") == 1);
    assert(strcmp(lista.inicio->bolsa.identificador, "B4") == 0);
    assert(fefo_remover(&lista, "B3") == 1);
    assert(fefo_remover(&lista, "B9") == 0);
    assert(lista.tamanho == 2);

    fefo_destruir(&lista);
    assert(lista.inicio == NULL && lista.tamanho == 0);
}

static void testar_indice_hash(void) {
    assert(indice_hash("") == 0);
    assert(indice_hash("ab") == 97u * 31u + 98u);

    IndiceEstoque indice;
    assert(indice_inicializar(&indice, 0) == 0);
    assert(indice_inicializar(&indice, 2) == 1);

    assert(indice_inserir(&indice, bolsa_com("B1", "O_NEG", "HEMACIAS", "2026-12-10")) == 1);
    assert(indice.capacidade == 2);
    assert(indice_inserir(&indice, bolsa_com("B2", "A_POS", "HEMACIAS", "2026-12-10")) == 1);
    assert(indice.capacidade == 4);
    assert(indice_inserir(&indice, bolsa_com("B3", "B_NEG", "PLASMA", "2026-12-10")) == 1);
    assert(indice_inserir(&indice, bolsa_com("B4", "O_NEG", "PLASMA", "2026-12-10")) == 1);
    assert(indice.capacidade == 8);
    assert(indice.quantidade_chaves == 4);

    /* Mesma chave: a bolsa entra na lista que ja existe, sem chave nova. */
    assert(indice_inserir(&indice, bolsa_com("B5", "O_NEG", "HEMACIAS", "2026-12-03")) == 1);
    assert(indice.quantidade_chaves == 4);

    ListaFefo *o_neg = indice_buscar(&indice, "O_NEG", "HEMACIAS");
    assert(o_neg != NULL && o_neg->tamanho == 2);
    assert(strcmp(o_neg->inicio->bolsa.identificador, "B5") == 0);
    assert(indice_buscar(&indice, "A_POS", "HEMACIAS")->tamanho == 1);
    assert(indice_buscar(&indice, "B_NEG", "PLASMA")->tamanho == 1);
    assert(indice_buscar(&indice, "O_NEG", "PLASMA")->tamanho == 1);
    assert(indice_buscar(&indice, "AB_POS", "HEMACIAS") == NULL);
    assert(indice_buscar(&indice, "O_NEG", "PLAQUETAS") == NULL);

    indice_destruir(&indice);
    assert(indice.baldes == NULL);
}

/*
 * Matriz + hash + FEFO: a requisicao A+ de hemacias recebe primeiro a bolsa
 * compativel que vence antes, ignorando a incompativel (B+), a de outro
 * componente e a que vence antes da validade minima.
 */
static void testar_alocacao_integrada(void) {
    IndiceEstoque indice;
    Bolsa saida;
    Requisicao requisicao = criar_requisicao("R-U2");
    assert(indice_inicializar(&indice, 4) == 1);

    assert(indice_inserir(&indice, bolsa_com("ONEG-LONGE", "O_NEG", "HEMACIAS", "2026-12-30")) == 1);
    assert(indice_inserir(&indice, bolsa_com("ONEG-PERTO", "O_NEG", "HEMACIAS", "2026-12-08")) == 1);
    assert(indice_inserir(&indice, bolsa_com("OPOS", "O_POS", "HEMACIAS", "2026-12-05")) == 1);
    assert(indice_inserir(&indice, bolsa_com("APOS-VENCENDO", "A_POS", "HEMACIAS", "2026-12-02")) == 1);
    assert(indice_inserir(&indice, bolsa_com("APOS-PLASMA", "A_POS", "PLASMA", "2026-12-04")) == 1);
    assert(indice_inserir(&indice, bolsa_com("BPOS", "B_POS", "HEMACIAS", "2026-12-04")) == 1);

    assert(indice_alocar(&indice, &requisicao, "2026-12-03", &saida) == 1);
    assert(strcmp(saida.identificador, "OPOS") == 0);
    assert(indice_alocar(&indice, &requisicao, "2026-12-03", &saida) == 1);
    assert(strcmp(saida.identificador, "ONEG-PERTO") == 0);
    assert(indice_alocar(&indice, &requisicao, "2026-12-03", &saida) == 1);
    assert(strcmp(saida.identificador, "ONEG-LONGE") == 0);
    assert(indice_alocar(&indice, &requisicao, "2026-12-03", &saida) == 0);

    /* A bolsa retirada sai da lista; a incompativel continua no estoque. */
    assert(indice_buscar(&indice, "O_NEG", "HEMACIAS")->tamanho == 0);
    assert(indice_buscar(&indice, "B_POS", "HEMACIAS")->tamanho == 1);

    /* O- so recebe O-: as bolsas B+ e A+ que sobraram nao servem. */
    strcpy(requisicao.tipo_sanguineo, "O_NEG");
    assert(indice_alocar(&indice, &requisicao, "2026-12-01", &saida) == 0);
    /* AB+ aceita qualquer doador: leva a A+ que a A+ recusou pela validade. */
    strcpy(requisicao.tipo_sanguineo, "AB_POS");
    assert(indice_alocar(&indice, &requisicao, "2026-12-01", &saida) == 1);
    assert(strcmp(saida.identificador, "APOS-VENCENDO") == 0);
    strcpy(requisicao.tipo_sanguineo, "XX");
    assert(indice_alocar(&indice, &requisicao, "2026-12-01", &saida) == 0);

    indice_destruir(&indice);
}

static void montar_rede_recife(Grafo *grafo) {
    int trechos[][2] = {{0, 1}, {0, 2}, {0, 3}, {1, 2}, {1, 4}, {3, 4}, {4, 5}, {5, 6}, {0, 6}, {6, 7}, {0, 7}, {6, 8}};
    long tempos[] = {8, 10, 12, 6, 14, 9, 11, 13, 25, 30, 40, 200};
    double distancias[] = {3.2, 4.5, 5.0, 2.1, 6.0, 3.8, 4.7, 5.9, 11.0, 24.0, 32.0, 245.0};
    assert(grafo_inicializar(grafo, 10) == 1);
    for (int i = 0; i < 12; i++) {
        assert(grafo_adicionar_aresta_dupla(grafo, trechos[i][0], trechos[i][1], tempos[i], distancias[i]) == 1);
    }
}

static void testar_roteirizacao_vizinho_mais_proximo(void) {
    Grafo grafo;
    Roteiro roteiro;
    montar_rede_recife(&grafo);

    /* Getulio (4) e Jayme (2): Jayme esta a 10 min, Getulio a 21; depois Jayme -> Getulio = 20. */
    int destinos[] = {4, 2};
    assert(rota_vizinho_mais_proximo(&grafo, 0, destinos, 2, &roteiro) == 1);
    assert(roteiro.ordem[0] == 1 && roteiro.ordem[1] == 0);
    assert(roteiro.chegadas[0] == 10 && roteiro.chegadas[1] == 30);
    assert(roteiro.tempo_total == 30);
    assert(roteiro.tamanho_caminho == 4);
    assert(roteiro.caminho[0] == 0 && roteiro.caminho[1] == 2 && roteiro.caminho[2] == 1 && roteiro.caminho[3] == 4);
    roteiro_destruir(&roteiro);

    /* Noronha (9) nao tem trecho rodoviario. */
    int com_inalcancavel[] = {2, 9};
    assert(rota_vizinho_mais_proximo(&grafo, 0, com_inalcancavel, 2, &roteiro) == 0);
    int fora_da_faixa[] = {99};
    assert(rota_vizinho_mais_proximo(&grafo, 0, fora_da_faixa, 1, &roteiro) == 0);
    assert(rota_vizinho_mais_proximo(&grafo, 0, destinos, 0, &roteiro) == 0);
    assert(rota_vizinho_mais_proximo(&grafo, -1, destinos, 2, &roteiro) == 0);
    grafo_destruir(&grafo);
}

/*
 * A heuristica e gulosa: numa linha B(2) - origem(0) - A(1) - C(3), com
 * tempos 2, 1 e 4, ela vai para A (1), depois B (3) e por ultimo C (7):
 * 11 min, enquanto B, A, C levaria 9.
 */
static void testar_roteirizacao_e_gulosa(void) {
    Grafo grafo;
    Roteiro roteiro;
    assert(grafo_inicializar(&grafo, 4) == 1);
    assert(grafo_adicionar_aresta_dupla(&grafo, 0, 2, 2, 2.0) == 1);
    assert(grafo_adicionar_aresta_dupla(&grafo, 0, 1, 1, 1.0) == 1);
    assert(grafo_adicionar_aresta_dupla(&grafo, 1, 3, 4, 4.0) == 1);

    int destinos[] = {1, 2, 3};
    assert(rota_vizinho_mais_proximo(&grafo, 0, destinos, 3, &roteiro) == 1);
    assert(roteiro.ordem[0] == 0 && roteiro.ordem[1] == 1 && roteiro.ordem[2] == 2);
    assert(roteiro.chegadas[0] == 1 && roteiro.chegadas[1] == 4 && roteiro.chegadas[2] == 11);
    assert(roteiro.tamanho_caminho == 7);
    roteiro_destruir(&roteiro);
    grafo_destruir(&grafo);
}

int main(void) {
    testar_lista_estoque();
    testar_fila_requisicoes();
    testar_pilha_historico();
    testar_heap_minimo();
    testar_grafo_caminho_minimo();
    testar_grafo_desempate_e_inalcancavel();
    testar_grafo_entradas_invalidas();
    testar_grafo_rede_recife();
    testar_matriz_compatibilidade();
    testar_lista_fefo();
    testar_indice_hash();
    testar_alocacao_integrada();
    testar_roteirizacao_vizinho_mais_proximo();
    testar_roteirizacao_e_gulosa();
    puts("Todos os testes passaram.");
    return 0;
}
