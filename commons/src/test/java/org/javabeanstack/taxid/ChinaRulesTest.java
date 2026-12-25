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
 * USCC y TIN anterior de China.
 *
 * @author Jorge Enciso
 */
public class ChinaRulesTest {

    private static final String SYMBOLS = "0123456789ABCDEFGHJKLMNPQRTUWXY";
    private static final String USCC = "91110000000000001H";
    private static final String TIN = "110000000000001";

    /** Cada peso es el anterior por 3, módulo 31; el verificador es 31 menos el resto. */
    private static char checkDigit(String base) {
        int weight = 1;
        int total = 0;
        for (char c : base.toCharArray()) {
            total += SYMBOLS.indexOf(c) * weight;
            weight = weight * 3 % 31;
        }
        return SYMBOLS.charAt((31 - total % 31) % 31);
    }

    @Test
    @DisplayName("USCC de 18 y TIN de 15 son tipos distintos (CA2-03)")
    public void tiposSeparados() {
        assertEquals(List.of("USCC", "TIN"), TaxIds.getTypes("CN").stream().map(TaxIdType::code).toList());
        assertChecked("CN", "USCC", USCC);
        assertStructure("CN", "TIN", TIN);
        assertRejected(TaxIdCause.LENGTH, "CN", "TIN", USCC);
        assertRejected(TaxIdCause.LENGTH, "CN", "USCC", TIN);
    }

    @Test
    @DisplayName("El verificador del USCC solo advierte (CA2-03)")
    public void verificador() {
        Random random = new Random(14L);
        for (int i = 0; i < 2000; i++) {
            String base = random(random, SYMBOLS, 17);
            for (char c : SYMBOLS.toCharArray()) {
                if (c == checkDigit(base)) {
                    assertChecked("CN", "USCC", base + c);
                } else {
                    assertWarning("CN", "USCC", base + c);
                }
            }
        }
        assertFalse(TaxIds.getTypes("CN").get(0).checkDigitBlocking());
    }

    @Test
    @DisplayName("El USCC no admite I, O, S, V ni Z; el TIN admite cualquier letra")
    public void letras() {
        for (String letter : List.of("I", "O", "S", "V", "Z")) {
            assertRejected(TaxIdCause.CHARSET, "CN", "USCC", "9111000000000000" + letter + "H");
            assertStructure("CN", "TIN", "11000000000000" + letter);
        }
        assertRejected(TaxIdCause.CHARSET, "CN", "USCC", "91110000-00000001H");
        assertRejected(TaxIdCause.CHARSET, "CN", "TIN", "11000000000000\uff11");
    }

    @Test
    @DisplayName("Quita espacios y pasa a mayúsculas")
    public void formas() {
        assertEquals(USCC, TaxIds.canonical("CN", "USCC", " 91110000 000000001h "));
    }

    @Test
    @DisplayName("Deducción por largo solo en persona jurídica; física o sin dato, sin tipo")
    public void deduccion() {
        assertDeduced("USCC", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("CN", USCC, subject(TaxIdSubject.ENTITY)));
        assertDeduced("TIN", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("CHN", TIN, subject(TaxIdSubject.ENTITY)));
        for (String value : List.of(USCC, TIN)) {
            assertDeduced(null, TaxIdDeductionSource.NONE,
                    TaxIds.deduce("CN", value, subject(TaxIdSubject.PERSON)));
            assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("CN", value, null));
        }
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("CN", "1234567890", subject(TaxIdSubject.ENTITY)));
    }

    @Test
    @DisplayName("El tipo de documento lo deduce solo en persona jurídica; física o sin dato, sin tipo (DA9, DA17)")
    public void deduccionPorDocumento() {
        for (String value : List.of(USCC, TIN)) {
            String type = USCC.equals(value) ? "USCC" : "TIN";
            assertDeduced(null, TaxIdDeductionSource.NONE,
                    TaxIds.deduce("CN", value, document(type, TaxIdSubject.PERSON)));
            assertDeduced(type, TaxIdDeductionSource.DOCUMENT_TYPE,
                    TaxIds.deduce("CN", value, document(type, TaxIdSubject.ENTITY)));
            assertDeduced(null, TaxIdDeductionSource.NONE,
                    TaxIds.deduce("CN", value, document(type, null)));
            assertDeduced(null, TaxIdDeductionSource.NONE,
                    TaxIds.deduce("CN", value, subject(TaxIdSubject.ANY)));
            assertDeduced(null, TaxIdDeductionSource.NONE,
                    TaxIds.deduce("CN", value, document(type, TaxIdSubject.ANY)));
        }
    }
}
