#include "compatibilidade.h"

#include <stddef.h>
#include <string.h>

static const char *NOMES[QUANTIDADE_TIPOS] = {
    "A_POS", "A_NEG", "B_POS", "B_NEG", "AB_POS", "AB_NEG", "O_POS", "O_NEG"
};

/*
 * Linha = receptor, coluna = doador, na ordem do enum.
 * O doador nao pode trazer antigeno A ou B que o receptor nao tem, e receptor
 * Rh negativo so recebe de doador Rh negativo.
 */
static const int MATRIZ[QUANTIDADE_TIPOS][QUANTIDADE_TIPOS] = {
    /*            A+ A- B+ B- AB+ AB- O+ O- */
    /* A+  */   { 1, 1, 0, 0, 0,  0,  1, 1 },
    /* A-  */   { 0, 1, 0, 0, 0,  0,  0, 1 },
    /* B+  */   { 0, 0, 1, 1, 0,  0,  1, 1 },
    /* B-  */   { 0, 0, 0, 1, 0,  0,  0, 1 },
    /* AB+ */   { 1, 1, 1, 1, 1,  1,  1, 1 },
    /* AB- */   { 0, 1, 0, 1, 0,  1,  0, 1 },
    /* O+  */   { 0, 0, 0, 0, 0,  0,  1, 1 },
    /* O-  */   { 0, 0, 0, 0, 0,  0,  0, 1 }
};

int tipo_de_texto(const char *texto) {
    if (texto == NULL) {
        return TIPO_INVALIDO;
    }
    for (int tipo = 0; tipo < QUANTIDADE_TIPOS; tipo++) {
        if (strcmp(NOMES[tipo], texto) == 0) {
            return tipo;
        }
    }
    return TIPO_INVALIDO;
}

const char *tipo_para_texto(int tipo) {
    if (tipo < 0 || tipo >= QUANTIDADE_TIPOS) {
        return NULL;
    }
    return NOMES[tipo];
}

int compativel(int receptor, int doador) {
    if (receptor < 0 || receptor >= QUANTIDADE_TIPOS || doador < 0 || doador >= QUANTIDADE_TIPOS) {
        return 0;
    }
    return MATRIZ[receptor][doador];
}

int doadores_compativeis(int receptor, int *doadores) {
    int quantidade = 0;
    for (int doador = 0; doador < QUANTIDADE_TIPOS; doador++) {
        if (compativel(receptor, doador)) {
            doadores[quantidade++] = doador;
        }
    }
    return quantidade;
}
