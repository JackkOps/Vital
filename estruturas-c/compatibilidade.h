#ifndef COMPATIBILIDADE_H
#define COMPATIBILIDADE_H

/*
 * Os 8 tipos sanguineos, na mesma ordem do enum TipoSanguineo do Java. O valor
 * de cada um e o indice da linha (receptor) e da coluna (doador) da matriz.
 */
typedef enum TipoSanguineo {
    TIPO_A_POS,
    TIPO_A_NEG,
    TIPO_B_POS,
    TIPO_B_NEG,
    TIPO_AB_POS,
    TIPO_AB_NEG,
    TIPO_O_POS,
    TIPO_O_NEG,
    QUANTIDADE_TIPOS
} TipoSanguineo;

#define TIPO_INVALIDO -1

/*
 * Converte o texto gravado na Bolsa ("A_POS", "O_NEG"...) no indice do tipo.
 * Retorna TIPO_INVALIDO se o texto nao for um dos 8 tipos.
 */
int tipo_de_texto(const char *texto);

/*
 * Texto do tipo ("A_POS"...), ou NULL se o indice estiver fora da faixa.
 */
const char *tipo_para_texto(int tipo);

/*
 * Consulta a matriz: 1 se o receptor pode receber hemacias do doador, 0 se nao
 * pode ou se algum indice estiver fora da faixa.
 */
int compativel(int receptor, int doador);

/*
 * Escreve em doadores os tipos que o receptor aceita, na ordem das colunas, e
 * retorna quantos sao (0 para receptor invalido). O vetor precisa de espaco
 * para QUANTIDADE_TIPOS itens.
 */
int doadores_compativeis(int receptor, int *doadores);

#endif
