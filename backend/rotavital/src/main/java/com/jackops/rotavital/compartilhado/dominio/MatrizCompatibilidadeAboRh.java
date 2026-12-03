package com.jackops.rotavital.compartilhado.dominio;

/**
 * Compatibilidade ABO/Rh de hemácias em uma matriz 8 x 8: linha = receptor,
 * coluna = doador, na ordem do enum {@link TipoSanguineo} (a mesma do enum do C).
 * Consultar é acessar uma posição do vetor, sem nenhuma regra calculada.
 */
public final class MatrizCompatibilidadeAboRh {

    private static final int QUANTIDADE_TIPOS = TipoSanguineo.values().length;

    /*
     * O doador não pode trazer antígeno A ou B que o receptor não tem, e receptor
     * Rh negativo só recebe de doador Rh negativo.
     */
    private static final boolean[][] MATRIZ = {
        /*            A+     A-     B+     B-     AB+    AB-    O+     O-  */
        /* A+  */ { true,  true,  false, false, false, false, true,  true },
        /* A-  */ { false, true,  false, false, false, false, false, true },
        /* B+  */ { false, false, true,  true,  false, false, true,  true },
        /* B-  */ { false, false, false, true,  false, false, false, true },
        /* AB+ */ { true,  true,  true,  true,  true,  true,  true,  true },
        /* AB- */ { false, true,  false, true,  false, true,  false, true },
        /* O+  */ { false, false, false, false, false, false, true,  true },
        /* O-  */ { false, false, false, false, false, false, false, true }
    };

    private MatrizCompatibilidadeAboRh() {
    }

    /** O receptor pode receber hemácias do doador. Doador ou receptor nulo não é compatível. */
    public static boolean compativel(TipoSanguineo receptor, TipoSanguineo doador) {
        if (receptor == null || doador == null) {
            return false;
        }
        return MATRIZ[receptor.ordinal()][doador.ordinal()];
    }

    /** Os tipos que o receptor aceita, na ordem das colunas. */
    public static TipoSanguineo[] doadoresCompativeis(TipoSanguineo receptor) {
        TipoSanguineo[] encontrados = new TipoSanguineo[QUANTIDADE_TIPOS];
        int quantidade = 0;
        for (TipoSanguineo doador : TipoSanguineo.values()) {
            if (compativel(receptor, doador)) {
                encontrados[quantidade++] = doador;
            }
        }
        TipoSanguineo[] doadores = new TipoSanguineo[quantidade];
        System.arraycopy(encontrados, 0, doadores, 0, quantidade);
        return doadores;
    }
}
