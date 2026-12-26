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
import static org.javabeanstack.taxid.TaxIdTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * {@code VAT}, {@code ID} y {@code TIN} de Malta ({@code MT}). Usa únicamente valores
 * sintéticos ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class MaltaRulesTest {

    private static final String SYNTHETIC_VAT = "12345678";
    private static final String ALLOWED_ID_LETTERS = "MGAPLHBZ";

    @Test
    @DisplayName("Tipos y orden de Malta: VAT, ID y TIN (CA4-01, E4-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("MT");
        assertEquals(List.of("VAT", "ID", "TIN"), types.stream().map(TaxIdType::code).toList());

        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdSubject.PERSON, types.get(1).subject());
        assertEquals(TaxIdSubject.ENTITY, types.get(2).subject());
        for (TaxIdType type : types) {
            assertEquals(TaxIdLevel.STRUCTURE, type.level(), type.code());
            assertFalse(type.checkDigitBlocking(), type.code());
            assertEquals("", type.mask(), type.code());
            assertEquals("2026-12-25", type.ruleVersion(), type.code());
            assertFalse(type.label().isBlank(), type.code());
            assertFalse(type.hint().isBlank(), type.code());
        }
    }

    @Test
    @DisplayName("VAT (8 dígitos con prefijo MT opcional) e ID (7 dígitos + M/G/A/P/L/H/B/Z o 9 dígitos)")
    public void vatYId() {
        TaxIdResult sinPrefijo = TaxIds.validate("MT", "VAT", SYNTHETIC_VAT);
        assertStructure("MT", "VAT", SYNTHETIC_VAT);
        assertStructure("MT", "VAT", "01234567");

        for (String variante : List.of("MT12345678", "MT 1234 5678", "mt-1234.56/78")) {
            TaxIdResult conPrefijo = TaxIds.validate("MT", "VAT", variante);
            assertEquals(SYNTHETIC_VAT, conPrefijo.canonical(), variante);
            assertEquals(sinPrefijo, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("MT", "VAT", variante, SYNTHETIC_VAT));
            assertTrue(TaxIdAssessment.sameNumber("MT", null, variante, SYNTHETIC_VAT));
        }

        //ID de nacionales malteses: 7 dígitos (con ceros iniciales en IT) + una de M, G, A, P, L, H, B, Z
        for (char letter : ALLOWED_ID_LETTERS.toCharArray()) {
            assertStructure("MT", "ID", "0000123" + letter);
            assertStructure("MT", "ID", "1234567" + Character.toLowerCase(letter));
        }
        assertEquals("0000123M", TaxIds.canonical("MT", "ID", " 0000 123-m "));

        //ID / TIN de no nacionales: 9 dígitos
        assertStructure("MT", "ID", "123456789");
        assertStructure("MT", "ID", "012345678");
    }

    @Test
    @DisplayName("ID sin los ceros iniciales que la ficha permite omitir: mismo número que con ellos (I4-01)")
    public void idSinCerosIniciales() {
        //Ficha CE y OCDE: "(0000)999L till 9999999L", los 4 primeros dígitos se omiten si son 0
        for (String corto : List.of("123M", "1234M", "12345M", "123456M")) {
            assertStructure("MT", "ID", corto);
            String completo = "0".repeat(8 - corto.length()) + corto;
            assertEquals(completo, TaxIds.canonical("MT", "ID", corto), corto);
            assertTrue(TaxIdAssessment.sameNumber("MT", "ID", corto, completo), corto);
            assertTrue(TaxIdAssessment.sameNumber("MT", null, corto, completo), corto);
        }
        assertFalse(TaxIdAssessment.sameNumber("MT", "ID", "1234M", "1234G"));
        assertDeduced("ID", TaxIdDeductionSource.FORMAT, TaxIds.deduce("MT", "1234M", null));
    }

    @Test
    @DisplayName("TIN de una entidad: 9 dígitos, distinto del VAT (E4-01)")
    public void tinDeEntidad() {
        //Ficha OCDE: "999999999, 9 digits, [...] entities resident in Malta for tax purposes"
        assertStructure("MT", "TIN", "123456789");
        assertStructure("MT", "TIN", "012-345-678");
        assertRejected(TaxIdCause.CHARSET, "MT", "TIN", "1234567M");
        assertRejected(TaxIdCause.CHARSET, "MT", "TIN", "MT123456789");
        assertRejected(TaxIdCause.LENGTH, "MT", "TIN", "12345678");
        assertRejected(TaxIdCause.LENGTH, "MT", "TIN", "1234567890");
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH y STRUCTURE en VAT e ID (CA4-03)")
    public void rechazos() {
        //VAT
        assertEquals("MT12345", TaxIds.canonical("MT", "VAT", "MT 12345"));
        assertRejected(TaxIdCause.CHARSET, "MT", "VAT", "MT 12345");
        assertRejected(TaxIdCause.CHARSET, "MT", "VAT", "1234567M");
        assertRejected(TaxIdCause.CHARSET, "MT", "VAT", "1234567\uff18");
        assertRejected(TaxIdCause.LENGTH, "MT", "VAT", "1234567");
        assertRejected(TaxIdCause.LENGTH, "MT", "VAT", "123456789");

        //ID: CHARSET y LENGTH
        assertRejected(TaxIdCause.CHARSET, "MT", "ID", "0000123$");
        assertRejected(TaxIdCause.CHARSET, "MT", "ID", "000012\uff13M");
        assertRejected(TaxIdCause.CHARSET, "MT", "ID", "12345678@");
        assertRejected(TaxIdCause.LENGTH, "MT", "ID", "12M");
        assertRejected(TaxIdCause.LENGTH, "MT", "ID", "1234X");
        assertRejected(TaxIdCause.LENGTH, "MT", "ID", "1234");
        assertRejected(TaxIdCause.LENGTH, "MT", "ID", "1234567890");
        assertRejected(TaxIdCause.LENGTH, "MT", "ID", "MT0000123M");

        //ID en 8 caracteres: 8.º carácter dígito o letra fuera de M G A P L H B Z -> STRUCTURE
        assertRejected(TaxIdCause.STRUCTURE, "MT", "ID", "12345678");
        assertRejected(TaxIdCause.STRUCTURE, "MT", "ID", "M1234567");
        for (char c = 'A'; c <= 'Z'; c++) {
            if (ALLOWED_ID_LETTERS.indexOf(c) < 0) {
                assertRejected(TaxIdCause.STRUCTURE, "MT", "ID", "1234567" + c);
            }
        }

        //ID en 9 caracteres: cualquier letra -> STRUCTURE
        assertRejected(TaxIdCause.STRUCTURE, "MT", "ID", "12345678M");
        assertRejected(TaxIdCause.STRUCTURE, "MT", "ID", "12345678A");
        assertRejected(TaxIdCause.STRUCTURE, "MT", "ID", "M12345678");
    }

    @Test
    @DisplayName("Deducción: VAT e ID por formato; 9 dígitos, ID o TIN según la clase de persona")
    public void deduccion() {
        assertDeduced("VAT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("MT", "MT 12345678", null));
        assertDeduced("VAT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("MLT", SYNTHETIC_VAT, null));
        assertDeduced("ID", TaxIdDeductionSource.FORMAT, TaxIds.deduce("MT", "0000123M", null));
        assertDeduced("ID", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("MT", "123456789", subject(TaxIdSubject.PERSON)));
        assertDeduced("TIN", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("MT", "123456789", subject(TaxIdSubject.ENTITY)));
        TaxIdDeduction sinClase = TaxIds.deduce("MT", "123456789", null);
        assertDeduced(null, TaxIdDeductionSource.NONE, sinClase);
        assertEquals(List.of("ID", "TIN"), sinClase.candidates().stream().map(TaxIdType::code).toList());
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("MT", "1234567X", null));
    }
}
