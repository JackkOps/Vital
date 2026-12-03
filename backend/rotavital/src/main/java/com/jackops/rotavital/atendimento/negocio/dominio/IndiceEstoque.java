package com.jackops.rotavital.atendimento.negocio.dominio;

import java.time.LocalDate;

import com.jackops.rotavital.compartilhado.dominio.MatrizCompatibilidadeAboRh;
import com.jackops.rotavital.compartilhado.dominio.TipoComponente;
import com.jackops.rotavital.compartilhado.dominio.TipoSanguineo;
import com.jackops.rotavital.compartilhado.estrutura.No;

/**
 * Índice de estoque por hash: a chave "TIPO|COMPONENTE" (por exemplo
 * "O_NEGATIVO|HEMACIAS") leva à {@link ListaFefo} das bolsas com esse tipo e
 * componente. Tabela própria com encadeamento separado: cada posição do vetor é
 * uma lista de {@link No} de entradas. Quando a quantidade de chaves passa de 3/4
 * da capacidade, o vetor dobra.
 */
public final class IndiceEstoque {

    /** Capacidade usada pelo {@link SeletorFefo}; 8 tipos x 4 componentes cabem com 2 dobras. */
    public static final int CAPACIDADE_INICIAL = 8;

    private static final class Entrada {
        private final String chave;
        private final ListaFefo lista;

        private Entrada(String chave) {
            this.chave = chave;
            this.lista = new ListaFefo();
        }
    }

    private No<Entrada>[] baldes;
    private int capacidade;
    private int quantidadeChaves;

    public IndiceEstoque(int capacidade) {
        if (capacidade <= 0) {
            throw new IllegalArgumentException("Capacidade do índice deve ser positiva");
        }
        this.baldes = novoVetor(capacidade);
        this.capacidade = capacidade;
        this.quantidadeChaves = 0;
    }

    /** Índice com todas as bolsas, inseridas na ordem recebida. */
    public static IndiceEstoque com(Iterable<BolsaCandidata> bolsas) {
        IndiceEstoque indice = new IndiceEstoque(CAPACIDADE_INICIAL);
        for (BolsaCandidata bolsa : bolsas) {
            indice.inserir(bolsa);
        }
        return indice;
    }

    /**
     * Hash polinomial da chave: h = h * 31 + caractere, em 32 bits. É a mesma conta
     * de {@link String#hashCode()}, escrita aqui para ficar igual à versão em C.
     */
    public static int hash(String chave) {
        int hash = 0;
        for (int i = 0; i < chave.length(); i++) {
            hash = hash * 31 + chave.charAt(i);
        }
        return hash;
    }

    /** Coloca a bolsa na lista FEFO da sua chave, criando a entrada se for a primeira. */
    public void inserir(BolsaCandidata bolsa) {
        String chave = chave(bolsa.tipoDoador(), bolsa.componente());

        Entrada entrada = procurar(chave);
        if (entrada == null) {
            if ((quantidadeChaves + 1) * 4 > capacidade * 3) {
                redimensionar();
            }
            entrada = new Entrada(chave);
            int posicao = posicao(chave, capacidade);
            No<Entrada> novo = new No<>(entrada);
            novo.setProximo(baldes[posicao]);
            baldes[posicao] = novo;
            quantidadeChaves++;
        }
        entrada.lista.inserir(bolsa);
    }

    /** Lista FEFO do tipo e componente, ou null se não houver nenhuma bolsa com essa chave. */
    public ListaFefo buscar(TipoSanguineo tipo, TipoComponente componente) {
        Entrada entrada = procurar(chave(tipo, componente));
        return entrada == null ? null : entrada.lista;
    }

    /**
     * Escolhe e retira do índice a bolsa para a requisição: entre os doadores que a
     * matriz ABO/Rh aceita, consulta a lista de cada um pelo hash e fica com a que
     * vence primeiro entre as que a requisição aceita. Retorna null se nenhuma servir.
     */
    public BolsaCandidata alocar(Requisicao requisicao, LocalDate validadeMinima) {
        TipoSanguineo[] doadores = MatrizCompatibilidadeAboRh.doadoresCompativeis(requisicao.getTipoReceptor());

        ListaFefo listaEscolhida = null;
        BolsaCandidata escolhida = null;
        for (TipoSanguineo doador : doadores) {
            ListaFefo lista = buscar(doador, requisicao.getComponente());
            if (lista == null) {
                continue;
            }
            BolsaCandidata candidata = lista.primeiraQue(bolsa -> requisicao.aceita(bolsa, validadeMinima));
            if (candidata != null && (escolhida == null || ListaFefo.vemAntes(candidata, escolhida))) {
                escolhida = candidata;
                listaEscolhida = lista;
            }
        }
        if (escolhida == null) {
            return null;
        }
        listaEscolhida.remover(escolhida.bolsaId());
        return escolhida;
    }

    public int capacidade() {
        return capacidade;
    }

    public int quantidadeChaves() {
        return quantidadeChaves;
    }

    private static String chave(TipoSanguineo tipo, TipoComponente componente) {
        return tipo.name() + "|" + componente.name();
    }

    private static int posicao(String chave, int capacidade) {
        return Integer.remainderUnsigned(hash(chave), capacidade);
    }

    private Entrada procurar(String chave) {
        No<Entrada> atual = baldes[posicao(chave, capacidade)];
        while (atual != null && !atual.getValor().chave.equals(chave)) {
            atual = atual.getProximo();
        }
        return atual == null ? null : atual.getValor();
    }

    /** Dobra o vetor e religa cada nó na nova posição, sem copiar as listas. */
    private void redimensionar() {
        int novaCapacidade = capacidade * 2;
        No<Entrada>[] novos = novoVetor(novaCapacidade);
        for (int i = 0; i < capacidade; i++) {
            No<Entrada> atual = baldes[i];
            while (atual != null) {
                No<Entrada> proximo = atual.getProximo();
                int posicao = posicao(atual.getValor().chave, novaCapacidade);
                atual.setProximo(novos[posicao]);
                novos[posicao] = atual;
                atual = proximo;
            }
        }
        baldes = novos;
        capacidade = novaCapacidade;
    }

    @SuppressWarnings("unchecked")
    private static No<Entrada>[] novoVetor(int capacidade) {
        return (No<Entrada>[]) new No[capacidade];
    }
}
