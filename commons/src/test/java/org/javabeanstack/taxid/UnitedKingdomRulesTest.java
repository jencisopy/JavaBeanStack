/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso
* Email: jorge.enciso.r@gmail.com
*
* This library is free software; you can redistribute it and/or
* modify it under the terms of the GNU Lesser General Public
* License as published by the Free Software Foundation; either
* version 3 of the License, or (at your option) any later version.
*
* This library is distributed in the hope that it will be useful,
* but WITHOUT ANY WARRANTY; without even the implied warranty of
* MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
* Lesser General Public License for more details.
*
* You should have received a copy of the GNU Lesser General Public
* License along with this library; if not, write to the Free Software
* Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston,
* MA 02110-1301  USA
 */
package org.javabeanstack.taxid;

import java.util.List;
import java.util.Random;
import static org.javabeanstack.taxid.TaxIdTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * {@code VAT} del Reino Unido ({@code GB}, prefijos {@code GB} y {@code XI}).
 * Usa el ejemplo oficial de BMF-AT ({@code 434031494}) y valores sintéticos
 * ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class UnitedKingdomRulesTest {

    private static final String OFFICIAL_MOD97 = "434031494";
    private static final String SYNTHETIC_MOD9755 = "434031439";
    private static final int[] WEIGHTS_7 = {8, 7, 6, 5, 4, 3, 2};

    @Test
    @DisplayName("Tipos y metadatos del Reino Unido: solo VAT, y XI no es código de país (CA2-01, D9)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("GB");
        assertEquals(List.of("VAT"), types.stream().map(TaxIdType::code).toList());
        TaxIdType vat = types.get(0);
        assertEquals(TaxIdSubject.ANY, vat.subject());
        assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, vat.level());
        assertFalse(vat.checkDigitBlocking());
        assertEquals("", vat.mask());
        assertEquals("2026-12-25", vat.ruleVersion());
        assertFalse(vat.label().isBlank());
        assertFalse(vat.hint().isBlank());

        assertTrue(TaxIds.getTypes("XI").isEmpty());
    }

    @Test
    @DisplayName("Prefijos GB y XI, variantes módulo 97 (R1 y R2), sucursales de 12 dígitos y códigos GD/HA (CA2-02, CA2-05)")
    public void vatPrefijosYVariantes() {
        //1) Ejemplo oficial BMF-AT (R1 = 0) con GB, con XI y sin prefijo
        TaxIdResult sinPrefijo = TaxIds.validate("GB", "VAT", OFFICIAL_MOD97);
        assertChecked("GB", "VAT", OFFICIAL_MOD97);
        for (String variante : List.of(
                "GB434031494",
                "GB 434 0314 94",
                "gb-434.0314/94",
                "XI434031494",
                "XI 434 0314 94",
                "xi-434.0314/94")) {
            TaxIdResult conPrefijo = TaxIds.validate("GB", "VAT", variante);
            assertEquals(OFFICIAL_MOD97, conPrefijo.canonical(), variante);
            assertEquals(sinPrefijo, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("GB", "VAT", variante, OFFICIAL_MOD97));
            assertTrue(TaxIdAssessment.sameNumber("GB", null, variante, OFFICIAL_MOD97));
        }
        assertTrue(TaxIdAssessment.sameNumber("GB", "VAT", "GB 434 0314 94", "XI434031494"));

        //2) Segunda variante MOD9755 (R2 = 0, R1 != 0) y sucursales de 12 dígitos
        assertChecked("GB", "VAT", SYNTHETIC_MOD9755);
        assertChecked("GB", "VAT", "GB " + SYNTHETIC_MOD9755);
        assertChecked("GB", "VAT", "XI " + SYNTHETIC_MOD9755);
        assertChecked("GB", "VAT", OFFICIAL_MOD97 + "001");
        assertChecked("GB", "VAT", "GB 434 0314 94 001");
        assertChecked("GB", "VAT", "XI 434 0314 94 999");
        assertChecked("GB", "VAT", SYNTHETIC_MOD9755 + "001");
        //D11: no se validan rangos reservados ni >000 en sucursal
        assertChecked("GB", "VAT", OFFICIAL_MOD97 + "000");
        assertChecked("GB", "VAT", "010000090");

        //3) Verificador alterado en 9 y 12 dígitos: solo advierte
        for (String invalidoDv : List.of("434031495", "GB434031495", "XI434031495", "434031495001")) {
            assertWarning("GB", "VAT", invalidoDv);
            TaxIdAssessment evaluacion = TaxIdAssessment.of("GB", "VAT", invalidoDv, null);
            assertFalse(evaluacion.isInvalid(), invalidoDv);
            assertTrue(evaluacion.isCheckDigitWarning(), invalidoDv);
        }

        //4) Códigos cortos GD y HA (5 caracteres): hasCheckDigit falso -> solo estructura (sin rangos por D11)
        for (String corto : List.of("GD001", "GB GD001", "XI GD001", "GD600", "HA500", "GB HA500", "XI HA100")) {
            assertStructure("GB", "VAT", corto);
            TaxIdAssessment evaluacion = TaxIdAssessment.of("GB", "VAT", corto, null);
            assertFalse(evaluacion.isInvalid(), corto);
            assertFalse(evaluacion.isCheckDigitWarning(), corto);
        }
        assertEquals("GD001", TaxIds.canonical("GB", "VAT", "XI GD001"));

        //5) Barrido sintético independiente sobre las dos variantes módulo 97
        Random random = new Random(44L);
        for (int i = 0; i < 600; i++) {
            String base7 = random(random, DIGITS, 7);
            int s7 = sum(base7, WEIGHTS_7);
            int c89R1 = (97 - s7 % 97) % 97;
            int c89R2 = (97 - (s7 + 55) % 97) % 97;
            assertChecked("GB", "VAT", base7 + String.format("%02d", c89R1));
            assertChecked("GB", "VAT", base7 + String.format("%02d", c89R2));
            for (int candidate = 0; candidate < 100; candidate++) {
                if (candidate != c89R1 && candidate != c89R2 && (s7 + candidate) % 97 != 0
                        && (s7 + candidate + 55) % 97 != 0) {
                    assertWarning("GB", "VAT", base7 + String.format("%02d", candidate));
                    break;
                }
            }
        }
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH (incluidos largos intermedios 6..8 y 10..11) y STRUCTURE (CA2-03)")
    public void rechazos() {
        assertRejected(TaxIdCause.CHARSET, "GB", "VAT", "43403149$");
        assertRejected(TaxIdCause.CHARSET, "GB", "VAT", "GD00\uff11");

        //Largos fuera de {5, 9, 12}
        assertRejected(TaxIdCause.LENGTH, "GB", "VAT", "GD01");
        assertRejected(TaxIdCause.LENGTH, "GB", "VAT", "123456");
        assertRejected(TaxIdCause.LENGTH, "GB", "VAT", "1234567");
        assertRejected(TaxIdCause.LENGTH, "GB", "VAT", "12345678");
        assertRejected(TaxIdCause.LENGTH, "GB", "VAT", "1234567890");
        assertRejected(TaxIdCause.LENGTH, "GB", "VAT", "12345678901");
        assertRejected(TaxIdCause.LENGTH, "GB", "VAT", "4340314940012");
        assertRejected(TaxIdCause.LENGTH, "GB", "VAT", "XI12345678");

        //Estructura inválida en largos admitidos
        assertRejected(TaxIdCause.STRUCTURE, "GB", "VAT", "12345");
        assertRejected(TaxIdCause.STRUCTURE, "GB", "VAT", "AB001");
        assertRejected(TaxIdCause.STRUCTURE, "GB", "VAT", "GD00A");
        assertRejected(TaxIdCause.STRUCTURE, "GB", "VAT", "43403149A");
        assertRejected(TaxIdCause.STRUCTURE, "GB", "VAT", "43403149400A");
        //GB + 7 dígitos: no recorta GB porque 7 no es largo admitido, y GB1234567 (largo 9) falla por STRUCTURE
        assertEquals("GB1234567", TaxIds.canonical("GB", "VAT", "GB1234567"));
        assertRejected(TaxIdCause.STRUCTURE, "GB", "VAT", "GB1234567");
    }

    @Test
    @DisplayName("Deducción con prefijos GB y XI y sin prefijo en los tres largos")
    public void deduccion() {
        assertDeduced("VAT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("GB", "GB 434 0314 94", null));
        assertDeduced("VAT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("GB", "XI 434 0314 94", null));
        assertDeduced("VAT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("GBR", OFFICIAL_MOD97, null));
        assertDeduced("VAT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("GB", "XI 434 0314 94 001", null));
        assertDeduced("VAT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("GB", "GD001", null));
        assertDeduced("VAT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("GB", "XI HA500", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("GB", "12345678", null));
    }
}
