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
 * {@code VAT} y {@code CHY} de Irlanda ({@code IE}). Usa los tres ejemplos oficiales de
 * BMF-AT ({@code 8Z49289F}, {@code 3628739L} y {@code 3628739UA}), el ejemplo
 * de la ficha OCDE ({@code 1497955KA} y {@code CHY 1234}) y bases sintéticas ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class IrelandRulesTest {

    private static final String OFFICIAL_V1 = "8Z49289F";
    private static final String OFFICIAL_V2 = "3628739L";
    private static final String OFFICIAL_V3 = "3628739UA";
    private static final String OECD_TRN_SAMPLE = "1497955KA";

    private static char expectedCheckChar(int remainder) {
        return remainder == 0 ? 'W' : (char) ('A' + remainder - 1);
    }

    @Test
    @DisplayName("Tipos y metadatos de Irlanda: VAT y CHY (CA2-01, D16, I2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("IE");
        assertEquals(List.of("VAT", "CHY"), types.stream().map(TaxIdType::code).toList());
        TaxIdType vat = types.get(0);
        assertEquals(TaxIdSubject.ANY, vat.subject());
        assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, vat.level());
        assertFalse(vat.checkDigitBlocking());
        assertEquals("", vat.mask());
        assertEquals("2026-12-25", vat.ruleVersion());
        assertFalse(vat.label().isBlank());
        assertFalse(vat.hint().isBlank());
        TaxIdType chy = types.get(1);
        assertEquals(TaxIdSubject.ENTITY, chy.subject());
        assertEquals(TaxIdLevel.STRUCTURE, chy.level());
        assertFalse(chy.checkDigitBlocking());
        assertEquals("", chy.mask());
        assertEquals("2026-12-25", chy.ruleVersion());
        assertFalse(chy.label().isBlank());
        assertFalse(chy.hint().isBlank());
    }

    @Test
    @DisplayName("CHY: las letras CHY y de 1 a 5 dígitos, solo en estructura (I2-01)")
    public void chy() {
        //Ficha OCDE: "The letters CHY followed by between 1 and 5 digits", ejemplo CHY 1234
        for (String valido : List.of("CHY 1234", "CHY1234", "chy-1234", "CHY 1", "CHY 12345")) {
            assertStructure("IE", "CHY", valido);
        }
        assertEquals("CHY1234", TaxIds.canonical("IE", "CHY", "chy 1234"));

        assertRejected(TaxIdCause.CHARSET, "IE", "CHY", "CHY+123");
        assertRejected(TaxIdCause.LENGTH, "IE", "CHY", "CHY");
        assertRejected(TaxIdCause.LENGTH, "IE", "CHY", "CHY 123456");
        assertRejected(TaxIdCause.STRUCTURE, "IE", "CHY", "1234");
        assertRejected(TaxIdCause.STRUCTURE, "IE", "CHY", "CHX 1234");
        assertRejected(TaxIdCause.STRUCTURE, "IE", "CHY", OFFICIAL_V2);

        //Las letras son parte del número: no lo confunden con el VAT
        assertRejected(TaxIdCause.STRUCTURE, "IE", "VAT", "CHY 12345");
        assertDeduced("CHY", TaxIdDeductionSource.FORMAT, TaxIds.deduce("IE", "CHY 1234", null));
        assertDeduced("CHY", TaxIdDeductionSource.FORMAT, TaxIds.deduce("IRL", "CHY 12345", null));
    }

    @Test
    @DisplayName("Tres variantes módulo 23 de BMF-AT con ejemplos oficiales y advertencia si falla verificador (CA2-02)")
    public void tresVariantesModulo23() {
        //Variante 1 (forma antigua: dígito + letra/+/* + 5 dígitos + letra)
        for (String v1 : List.of(OFFICIAL_V1, "8+49289F", "8*49289F")) {
            TaxIdResult sinPrefijo = TaxIds.validate("IE", "VAT", v1);
            assertChecked("IE", "VAT", v1);
            TaxIdResult conPrefijo = TaxIds.validate("IE", "VAT", "IE " + v1);
            assertEquals(v1, conPrefijo.canonical(), v1);
            assertEquals(sinPrefijo, conPrefijo, v1);
            assertTrue(TaxIdAssessment.sameNumber("IE", "VAT", "ie-" + v1, v1));
            assertTrue(TaxIdAssessment.sameNumber("IE", null, "IE" + v1, v1));
        }
        assertWarning("IE", "VAT", "8Z49289G");
        assertWarning("IE", "VAT", "8+49289W");
        assertWarning("IE", "VAT", "8*49289Z");

        //Variante 2 (8 caracteres: 7 dígitos + 1 letra)
        TaxIdResult v2SinPrefijo = TaxIds.validate("IE", "VAT", OFFICIAL_V2);
        assertChecked("IE", "VAT", OFFICIAL_V2);
        for (String variante : List.of("IE3628739L", "IE 3628739L", "ie-362.8739/l")) {
            TaxIdResult conPrefijo = TaxIds.validate("IE", "VAT", variante);
            assertEquals(OFFICIAL_V2, conPrefijo.canonical(), variante);
            assertEquals(v2SinPrefijo, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("IE", "VAT", variante, OFFICIAL_V2));
        }
        assertWarning("IE", "VAT", "3628739M");
        assertWarning("IE", "VAT", "3628739Z");

        //Variante 3 (9 caracteres: 7 dígitos + letra verificadora + letra A..I)
        TaxIdResult v3SinPrefijo = TaxIds.validate("IE", "VAT", OFFICIAL_V3);
        assertChecked("IE", "VAT", OFFICIAL_V3);
        assertChecked("IE", "VAT", "IE " + OFFICIAL_V3);
        assertEquals(v3SinPrefijo, TaxIds.validate("IE", "VAT", "ie-3628739ua"));
        assertChecked("IE", "VAT", OECD_TRN_SAMPLE);
        assertWarning("IE", "VAT", "3628739VA");
        //9.ª letra 'W' histórica anterior a 2013 vale 0 en la tabla de BMF-AT (M2-01)
        assertChecked("IE", "VAT", "3628739LW");
        assertChecked("IE", "VAT", "1234567TW");
        assertWarning("IE", "VAT", "3628739UW");
        //9.ª letra fuera de A..I y W: estructura válida y advertencia de verificador no bloqueante
        assertWarning("IE", "VAT", "3628739LZ");
        TaxIdAssessment evaluacion = TaxIdAssessment.of("IE", "VAT", "3628739LZ", null);
        assertFalse(evaluacion.isInvalid());
        assertTrue(evaluacion.isCheckDigitWarning());

        //Barrido sintético independiente sobre las 3 variantes (incluyendo resto 0 -> W)
        Random random = new Random(353L);
        int casosW = 0;
        for (int i = 0; i < 600; i++) {
            String d7 = random(random, DIGITS, 7);
            int r2 = sum(d7, 8, 7, 6, 5, 4, 3, 2) % 23;
            char c8v2 = expectedCheckChar(r2);
            if (c8v2 == 'W') {
                casosW++;
            }
            assertChecked("IE", "VAT", d7 + c8v2);
            assertWarning("IE", "VAT", d7 + (c8v2 == 'A' ? 'B' : 'A'));

            char c9 = (char) ('A' + (i % 9));
            int r3 = (sum(d7, 8, 7, 6, 5, 4, 3, 2) + (c9 - 'A' + 1) * 9) % 23;
            char c8v3 = expectedCheckChar(r3);
            assertChecked("IE", "VAT", d7 + c8v3 + c9);
            assertWarning("IE", "VAT", d7 + (c8v3 == 'A' ? 'B' : 'A') + c9);

            char c1 = d7.charAt(0);
            String d5 = d7.substring(2, 7);
            char middle = i % 3 == 0 ? '+' : (i % 3 == 1 ? '*' : (char) ('A' + i % 26));
            int r1 = ((c1 - '0') * 2 + sum(d5, 7, 6, 5, 4, 3)) % 23;
            char c8v1 = expectedCheckChar(r1);
            assertChecked("IE", "VAT", "" + c1 + middle + d5 + c8v1);
            assertWarning("IE", "VAT", "" + c1 + middle + d5 + (c8v1 == 'A' ? 'B' : 'A'));
        }
        assertTrue(casosW > 0);
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH y STRUCTURE, restringiendo + y * a la 2.ª posición antigua (CA2-03)")
    public void rechazos() {
        assertRejected(TaxIdCause.CHARSET, "IE", "VAT", "3628739$");
        assertRejected(TaxIdCause.CHARSET, "IE", "VAT", "3628739\u0131");
        assertRejected(TaxIdCause.CHARSET, "IE", "VAT", "362873\uff19L");

        assertEquals("IE12345", TaxIds.canonical("IE", "VAT", "IE 12345"));
        assertRejected(TaxIdCause.LENGTH, "IE", "VAT", "IE 12345");
        assertRejected(TaxIdCause.LENGTH, "IE", "VAT", "362873L");
        assertRejected(TaxIdCause.LENGTH, "IE", "VAT", "8+4928F");
        assertRejected(TaxIdCause.LENGTH, "IE", "VAT", "3628739UAA");

        //+ y * pertenecen al charset del tipo, pero fuera de la posición 2 de 8 chars fallan por STRUCTURE
        assertRejected(TaxIdCause.STRUCTURE, "IE", "VAT", "+628739L");
        assertRejected(TaxIdCause.STRUCTURE, "IE", "VAT", "36+8739L");
        assertRejected(TaxIdCause.STRUCTURE, "IE", "VAT", "3628739+");
        assertRejected(TaxIdCause.STRUCTURE, "IE", "VAT", "8+49289FA");
        assertRejected(TaxIdCause.STRUCTURE, "IE", "VAT", "3628739U*");
        assertRejected(TaxIdCause.STRUCTURE, "IE", "VAT", "3628739*A");
        assertRejected(TaxIdCause.STRUCTURE, "IE", "VAT", "12345678");
        assertRejected(TaxIdCause.STRUCTURE, "IE", "VAT", "123456789");
        assertRejected(TaxIdCause.STRUCTURE, "IE", "VAT", "ABCDEFGH");
        assertRejected(TaxIdCause.STRUCTURE, "IE", "VAT", "IE123456");
    }

    @Test
    @DisplayName("Deducción en las tres variantes con y sin prefijo IE")
    public void deduccion() {
        assertDeduced("VAT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("IE", "IE 8Z49289F", null));
        assertDeduced("VAT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("IE", "8+49289F", null));
        assertDeduced("VAT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("IRL", OFFICIAL_V2, null));
        assertDeduced("VAT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("IE", "IE3628739UA", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("IE", "12345678", null));
    }
}
