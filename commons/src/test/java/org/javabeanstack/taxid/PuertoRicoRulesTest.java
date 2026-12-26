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
 * EIN de Puerto Rico.
 *
 * @author Jorge Enciso
 */
public class PuertoRicoRulesTest {

    @Test
    @DisplayName("Tipos del país en orden y metadatos; sin SSN (CA1-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("PR");
        assertEquals(List.of("EIN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(List.of("EIN"), TaxIds.getTypes("PRI").stream().map(TaxIdType::code).toList());
        TaxIdType ein = types.get(0);
        assertEquals("PR", ein.country());
        assertEquals(TaxIdSubject.ANY, ein.subject());
        assertEquals(TaxIdLevel.STRUCTURE, ein.level());
        assertFalse(ein.checkDigitBlocking());
        assertEquals(TaxIdCause.TYPE_UNKNOWN, TaxIds.validate("PR", "SSN", "000-00-0000").cause());
    }

    @Test
    @DisplayName("Nueve dígitos, con o sin guion; llega solo a estructura (CA1-05)")
    public void estructuraSolamente() {
        for (String value : new String[]{"12-3456789", "123456789", "00-0000000", "99 9999999"}) {
            assertStructure("PR", "EIN", value);
            assertEquals("PR", TaxIds.validate("PR", "EIN", value).country());
        }
    }

    @Test
    @DisplayName("Forma canónica sin guion y presentación con máscara (CA1-05)")
    public void formas() {
        assertEquals("123456789", TaxIds.canonical("PR", "EIN", " 12-3456789 "));
        assertEquals("12-3456789", TaxIds.validate("PR", "EIN", "123456789").display());
    }

    @Test
    @DisplayName("La máscara de un SSN o un ITIN no es un EIN (CA1-02, CA1-05)")
    public void mascaraAjena() {
        assertRejected(TaxIdCause.STRUCTURE, "PR", "EIN", "000-00-0000");
        assertRejected(TaxIdCause.STRUCTURE, "PR", "EIN", "900-00-0000");
        assertRejected(TaxIdCause.STRUCTURE, "PR", "EIN", "123-456789");
        assertRejected(TaxIdCause.STRUCTURE, "PR", "EIN", "-");
    }

    @Test
    @DisplayName("Rechaza por longitud y caracteres (CA1-02, CA1-05)")
    public void negativos() {
        assertRejected(TaxIdCause.LENGTH, "PR", "EIN", "12345678");
        assertRejected(TaxIdCause.LENGTH, "PR", "EIN", "1234567890");
        assertRejected(TaxIdCause.CHARSET, "PR", "EIN", "12-345678A");
        assertRejected(TaxIdCause.CHARSET, "PR", "EIN", "12.3456789");
    }

    @Test
    @DisplayName("Deducción: por máscara; sin guion, solo en persona jurídica (CA1-05)")
    public void deduccion() {
        assertDeduced("EIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("PR", "12-3456789", subject(TaxIdSubject.PERSON)));
        assertDeduced("EIN", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("PRI", "123456789", subject(TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("PR", "123456789", subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("PR", "123456789", null));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("PR", "000-00-0000", subject(TaxIdSubject.ENTITY)));
    }

    @Test
    @DisplayName("Paridad completa entre PR y US en validación y deducción (CA1-05)")
    public void paridadConEstadosUnidos() {
        List<String> values = List.of("12-3456789", "123456789", "00-0000000", "99 9999999",
                "000-00-0000", "900-00-0000", "123-456789", "-",
                "12345678", "1234567890", "12-345678A", "12.3456789");
        List<TaxIdHints> hintsList = List.of(
                subject(TaxIdSubject.PERSON),
                subject(TaxIdSubject.ENTITY),
                subject(TaxIdSubject.ANY),
                document("EIN", TaxIdSubject.PERSON),
                document("EIN", TaxIdSubject.ENTITY),
                document("EIN", null),
                document("EIN", TaxIdSubject.ANY));

        for (String value : values) {
            TaxIdResult us = TaxIds.validate("US", "EIN", value);
            TaxIdResult pr = TaxIds.validate("PR", "EIN", value);
            assertEquals("PR", pr.country(), value);
            assertEquals(us.status(), pr.status(), value);
            assertEquals(us.level(), pr.level(), value);
            assertEquals(us.cause(), pr.cause(), value);
            assertEquals(us.canonical(), pr.canonical(), value);
            assertEquals(us.display(), pr.display(), value);
            assertEquals(TaxIds.canonical("US", "EIN", value), TaxIds.canonical("PR", "EIN", value), value);

            TaxIdDeduction usNull = TaxIds.deduce("US", value, null);
            TaxIdDeduction prNull = TaxIds.deduce("PR", value, null);
            assertEquals(usNull.type() == null ? null : usNull.type().code(),
                    prNull.type() == null ? null : prNull.type().code(), value);
            assertEquals(usNull.source(), prNull.source(), value);
            for (TaxIdHints hints : hintsList) {
                TaxIdDeduction usD = TaxIds.deduce("US", value, hints);
                TaxIdDeduction prD = TaxIds.deduce("PR", value, hints);
                assertEquals(usD.type() == null ? null : usD.type().code(),
                        prD.type() == null ? null : prD.type().code(), value);
                assertEquals(usD.source(), prD.source(), value);
            }
        }
    }
}
