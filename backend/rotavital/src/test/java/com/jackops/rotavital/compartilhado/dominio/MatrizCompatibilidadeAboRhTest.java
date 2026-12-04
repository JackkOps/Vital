package com.jackops.rotavital.compartilhado.dominio;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * Matriz de compatibilidade ABO/Rh. A tabela completa (64 pares) já é conferida em
 * TipoSanguineoTest contra uma tabela escrita à mão; aqui ficam os casos nomeados de
 * compatibilidade e de incompatibilidade, com o motivo de cada um.
 */
class MatrizCompatibilidadeAboRhTest {

    @ParameterizedTest(name = "receptor {0} recebe de {1}: {2}")
    @CsvSource({
        "O-,  O-,  mesmo tipo",
        "A+,  A+,  mesmo tipo",
        "A+,  A-,  Rh positivo aceita Rh negativo",
        "A+,  O+,  O não tem antígeno A nem B",
        "B-,  O-,  doador universal",
        "AB+, A+,  receptor universal",
        "AB+, B-,  receptor universal",
        "AB-, A-,  AB tem os dois antígenos, Rh negativo nos dois",
        "AB-, O-,  doador universal"
    })
    void casosCompativeis(String receptor, String doador, String motivo) {
        assertTrue(MatrizCompatibilidadeAboRh.compativel(
                TipoSanguineo.deDescricao(receptor), TipoSanguineo.deDescricao(doador)), motivo);
    }

    @ParameterizedTest(name = "receptor {0} recusa {1}: {2}")
    @CsvSource({
        "A+,  B+,  antígeno B estranho ao receptor A",
        "B-,  A-,  antígeno A estranho ao receptor B",
        "O+,  A+,  O não tem antígeno A",
        "O+,  AB+, O não tem antígeno A nem B",
        "A-,  A+,  Rh negativo não recebe Rh positivo",
        "O-,  O+,  Rh negativo não recebe Rh positivo",
        "AB-, AB+, Rh negativo não recebe Rh positivo",
        "A+,  AB-, antígeno B estranho ao receptor A",
        "B+,  AB+, antígeno A estranho ao receptor B"
    })
    void casosIncompativeis(String receptor, String doador, String motivo) {
        assertFalse(MatrizCompatibilidadeAboRh.compativel(
                TipoSanguineo.deDescricao(receptor), TipoSanguineo.deDescricao(doador)), motivo);
    }

    @ParameterizedTest
    @EnumSource(TipoSanguineo.class)
    void oNegativoDoaParaTodosEAbPositivoRecebeDeTodos(TipoSanguineo tipo) {
        assertTrue(MatrizCompatibilidadeAboRh.compativel(tipo, TipoSanguineo.O_NEGATIVO));
        assertTrue(MatrizCompatibilidadeAboRh.compativel(TipoSanguineo.AB_POSITIVO, tipo));
        assertTrue(MatrizCompatibilidadeAboRh.compativel(tipo, tipo));
    }

    @Test
    void matrizTem27ParesCompativeis() {
        int compativeis = 0;
        for (TipoSanguineo receptor : TipoSanguineo.values()) {
            compativeis += MatrizCompatibilidadeAboRh.doadoresCompativeis(receptor).length;
        }
        assertEquals(27, compativeis);
    }

    @Test
    void doadoresCompativeisVemNaOrdemDasColunas() {
        assertArrayEquals(new TipoSanguineo[] {TipoSanguineo.O_NEGATIVO},
                MatrizCompatibilidadeAboRh.doadoresCompativeis(TipoSanguineo.O_NEGATIVO));
        assertArrayEquals(new TipoSanguineo[] {TipoSanguineo.A_POSITIVO, TipoSanguineo.A_NEGATIVO,
                TipoSanguineo.O_POSITIVO, TipoSanguineo.O_NEGATIVO},
                MatrizCompatibilidadeAboRh.doadoresCompativeis(TipoSanguineo.A_POSITIVO));
        assertArrayEquals(TipoSanguineo.values(),
                MatrizCompatibilidadeAboRh.doadoresCompativeis(TipoSanguineo.AB_POSITIVO));
    }

    @Test
    void semTipoNaoHaCompatibilidade() {
        assertFalse(MatrizCompatibilidadeAboRh.compativel(null, TipoSanguineo.O_NEGATIVO));
        assertFalse(MatrizCompatibilidadeAboRh.compativel(TipoSanguineo.AB_POSITIVO, null));
        assertEquals(0, MatrizCompatibilidadeAboRh.doadoresCompativeis(null).length);
    }
}
