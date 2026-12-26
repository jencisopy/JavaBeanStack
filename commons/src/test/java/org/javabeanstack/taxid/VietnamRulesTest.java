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
 * MST y CCCD de Vietnam.
 *
 * @author Jorge Enciso
 */
public class VietnamRulesTest {

    @Test
    @DisplayName("MST y CCCD en orden y con metadatos correctos (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("VN");
        assertEquals(List.of("MST", "CCCD"), types.stream().map(TaxIdType::code).toList());
        assertEquals(List.of("MST", "CCCD"), TaxIds.getTypes("VNM").stream().map(TaxIdType::code).toList());

        TaxIdType mst = types.get(0);
        assertEquals("VN", mst.country());
        assertEquals(TaxIdSubject.ANY, mst.subject());
        assertEquals(TaxIdLevel.STRUCTURE, mst.level());
        assertFalse(mst.checkDigitBlocking());

        TaxIdType cccd = types.get(1);
        assertEquals("VN", cccd.country());
        assertEquals(TaxIdSubject.PERSON, cccd.subject());
        assertEquals(TaxIdLevel.STRUCTURE, cccd.level());
        assertFalse(cccd.checkDigitBlocking());
    }

    @Test
    @DisplayName("MST acepta 10 o 13 dígitos quitando guion y separadores; CCCD acepta 12")
    public void validos() {
        for (String value : List.of("0123456789", "0123456789-001", "0123456789001",
                " 0123 456 789 ", "0123.456.789/001")) {
            assertStructure("VN", "MST", value);
        }
        assertEquals("0123456789001", TaxIds.canonical("VN", "MST", "0123456789-001"));
        assertEquals("0123456789001", TaxIds.validate("VN", "MST", "0123456789-001").display());

        for (String value : List.of("001090000001", "001-090-000-001", " 0010 9000.0001/ ")) {
            assertStructure("VN", "CCCD", value);
        }
        assertEquals("001090000001", TaxIds.canonical("VN", "CCCD", "001-090-000-001"));
    }

    @Test
    @DisplayName("Rechaza por caracteres y longitud en MST y CCCD (CA2-02, CA2-05)")
    public void negativos() {
        // MST
        assertRejected(TaxIdCause.CHARSET, "VN", "MST", "012345678A");
        assertRejected(TaxIdCause.CHARSET, "VN", "MST", "0123456789_001");
        assertRejected(TaxIdCause.CHARSET, "VN", "MST", "\uff10123456789");
        assertRejected(TaxIdCause.LENGTH, "VN", "MST", "012345678");
        assertRejected(TaxIdCause.LENGTH, "VN", "MST", "01234567890");
        assertRejected(TaxIdCause.LENGTH, "VN", "MST", "012345678901");
        assertRejected(TaxIdCause.LENGTH, "VN", "MST", "01234567890012");
        assertRejected(TaxIdCause.LENGTH, "VN", "MST", "---");

        // CCCD
        assertRejected(TaxIdCause.CHARSET, "VN", "CCCD", "00109000000A");
        assertRejected(TaxIdCause.CHARSET, "VN", "CCCD", "001090_000001");
        assertRejected(TaxIdCause.CHARSET, "VN", "CCCD", "\u066001090000001");
        assertRejected(TaxIdCause.LENGTH, "VN", "CCCD", "01234567890");
        assertRejected(TaxIdCause.LENGTH, "VN", "CCCD", "0123456789001");
        assertRejected(TaxIdCause.LENGTH, "VN", "CCCD", "-");
    }

    @Test
    @DisplayName("Deducción de MST (10 y 13 dígitos), CCCD (12 dígitos solo en persona física) y 11 dígitos sin tipo (CA2-05)")
    public void deduccion() {
        // 10 dígitos y 13 con guion deducen MST
        assertDeduced("MST", TaxIdDeductionSource.FORMAT, TaxIds.deduce("VN", "0123456789", null));
        assertDeduced("MST", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("VNM", "0123456789", subject(TaxIdSubject.PERSON)));
        assertDeduced("MST", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("VN", "0123456789", subject(TaxIdSubject.ENTITY)));
        assertDeduced("MST", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("VN", "0123456789-001", null));
        assertDeduced("MST", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("VN", "0123456789-001", subject(TaxIdSubject.ENTITY)));

        // 12 dígitos: CCCD solo en persona física; ningún tipo en persona jurídica ni sin sujeto
        assertDeduced("CCCD", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("VN", "001090000001", subject(TaxIdSubject.PERSON)));
        assertDeduced("CCCD", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("VNM", "001-090-000-001", subject(TaxIdSubject.PERSON)));
        assertDeduced("CCCD", TaxIdDeductionSource.DOCUMENT_TYPE,
                TaxIds.deduce("VN", "001090000001", document("CCCD", TaxIdSubject.PERSON)));

        TaxIdDeduction entity = TaxIds.deduce("VN", "001090000001", subject(TaxIdSubject.ENTITY));
        assertDeduced(null, TaxIdDeductionSource.NONE, entity);
        assertEquals(List.of("CCCD"), entity.candidates().stream().map(TaxIdType::code).toList());

        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("VN", "001090000001", document("CCCD", TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("VN", "001090000001", null));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("VN", "001090000001", subject(null)));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("VN", "001090000001", subject(TaxIdSubject.ANY)));

        // 11 dígitos: no deduce ningún tipo y da LENGTH contra ambos tipos
        TaxIdDeduction eleven = TaxIds.deduce("VN", "01234567890", subject(TaxIdSubject.PERSON));
        assertDeduced(null, TaxIdDeductionSource.NONE, eleven);
        assertTrue(eleven.candidates().isEmpty());
        assertRejected(TaxIdCause.LENGTH, "VN", "MST", "01234567890");
        assertRejected(TaxIdCause.LENGTH, "VN", "CCCD", "01234567890");
    }
}
