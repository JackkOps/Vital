package com.jackops.rotavital.logistica.negocio.dominio;

/**
 * Roteirização pela heurística do vizinho mais próximo: a partir da origem, roda o
 * Dijkstra do ponto em que o veículo está e segue para o hospital ainda não
 * visitado de menor tempo (empate: menor distância, depois o que vem antes no
 * vetor de destinos). Repete até visitar todos. É gulosa: não garante a ordem de
 * menor tempo total, mas o custo cresce de forma polinomial com os destinos.
 */
public final class Roteirizador {

    /**
     * Ordem de visita (índices do vetor de destinos), tempo acumulado ao chegar em
     * cada destino, vértices percorridos da origem ao último destino e totais.
     */
    public record Roteiro(int[] ordem, long[] chegadas, int[] caminho, long tempoTotal, double distanciaTotal) {
    }

    private Roteirizador() {
    }

    /**
     * Calcula o roteiro. Retorna null se algum destino ficar inalcançável.
     *
     * @throws IllegalArgumentException se não houver destino ou algum vértice não existir
     */
    public static Roteiro vizinhoMaisProximo(Grafo grafo, int origem, int[] destinos) {
        validar(grafo, origem, destinos);
        int vertices = grafo.quantidadeVertices();

        int[] ordem = new int[destinos.length];
        long[] chegadas = new long[destinos.length];
        int[] caminho = new int[destinos.length * vertices + 1];
        boolean[] visitado = new boolean[destinos.length];
        int tamanhoCaminho = 0;
        long tempoTotal = 0;
        double distanciaTotal = 0;

        caminho[tamanhoCaminho++] = origem;
        int atual = origem;
        for (int passo = 0; passo < destinos.length; passo++) {
            Grafo.CaminhosMinimos caminhos = grafo.menoresCaminhos(atual);

            int melhor = -1;
            for (int i = 0; i < destinos.length; i++) {
                if (visitado[i] || !caminhos.alcancavel(destinos[i])) {
                    continue;
                }
                if (melhor == -1
                        || caminhos.tempos()[destinos[i]] < caminhos.tempos()[destinos[melhor]]
                        || (caminhos.tempos()[destinos[i]] == caminhos.tempos()[destinos[melhor]]
                            && caminhos.distancias()[destinos[i]] < caminhos.distancias()[destinos[melhor]])) {
                    melhor = i;
                }
            }
            if (melhor == -1) {
                return null;
            }

            int destino = destinos[melhor];
            int[] trecho = caminhos.caminhoAte(destino);
            for (int p = 1; p < trecho.length; p++) {
                caminho[tamanhoCaminho++] = trecho[p];
            }
            tempoTotal += caminhos.tempos()[destino];
            distanciaTotal += caminhos.distancias()[destino];
            ordem[passo] = melhor;
            chegadas[passo] = tempoTotal;
            visitado[melhor] = true;
            atual = destino;
        }

        int[] percorrido = new int[tamanhoCaminho];
        System.arraycopy(caminho, 0, percorrido, 0, tamanhoCaminho);
        return new Roteiro(ordem, chegadas, percorrido, tempoTotal, distanciaTotal);
    }

    private static void validar(Grafo grafo, int origem, int[] destinos) {
        int vertices = grafo.quantidadeVertices();
        if (destinos == null || destinos.length == 0) {
            throw new IllegalArgumentException("Informe ao menos um destino");
        }
        if (origem < 0 || origem >= vertices) {
            throw new IllegalArgumentException("Origem inexistente: " + origem);
        }
        for (int destino : destinos) {
            if (destino < 0 || destino >= vertices) {
                throw new IllegalArgumentException("Destino inexistente: " + destino);
            }
        }
    }
}
