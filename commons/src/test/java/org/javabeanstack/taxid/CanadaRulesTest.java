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
 * BN de Canadá.
 *
 * @author Jorge Enciso
 */
public class CanadaRulesTest {

    @Test
    @DisplayName("Solo BN de entidad; sin SIN (CA1-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("CA");
        assertEquals(List.of("BN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(List.of("BN"), TaxIds.getTypes("CAN").stream().map(TaxIdType::code).toList());
        TaxIdType bn = types.get(0);
        assertEquals("CA", bn.country());
        assertEquals(TaxIdSubject.ENTITY, bn.subject());
        assertEquals(TaxIdLevel.STRUCTURE, bn.level());
        assertFalse(bn.checkDigitBlocking());
        assertEquals(TaxIdCause.TYPE_UNKNOWN, TaxIds.validate("CA", "SIN", "123456789").cause());
    }

    @Test
    @DisplayName("Nueve dígitos, quitando separadores y conservando ceros")
    public void validos() {
        for (String value : List.of("123456789", "000000000", "123 456 789", "123-456-789", "123.456/789")) {
            assertStructure("CA", "BN", value);
        }
        assertEquals("001234567", TaxIds.canonical("CA", "BN", " 001-234 567 "));
        assertEquals("001234567", TaxIds.validate("CA", "BN", "001-234-567").display());
    }

    @Test
    @DisplayName("Rechaza por caracteres y longitud (CA1-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "CA", "BN", "12345678A");
        assertRejected(TaxIdCause.CHARSET, "CA", "BN", "123_456789");
        assertRejected(TaxIdCause.CHARSET, "CA", "BN", "\u066123456789");
        assertRejected(TaxIdCause.CHARSET, "CA", "BN", "\uff1123456789");
        assertRejected(TaxIdCause.LENGTH, "CA", "BN", "12345678");
        assertRejected(TaxIdCause.LENGTH, "CA", "BN", "1234567890");
        assertRejected(TaxIdCause.LENGTH, "CA", "BN", "---");
    }

    @Test
    @DisplayName("No deduce BN para persona física ni sin dato; sí para persona jurídica (CA1-06)")
    public void deduccion() {
        TaxIdDeduction person = TaxIds.deduce("CA", "123456789", subject(TaxIdSubject.PERSON));
        assertDeduced(null, TaxIdDeductionSource.NONE, person);
        assertEquals(List.of("BN"), person.candidates().stream().map(TaxIdType::code).toList());

        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("CA", "123456789", document("BN", TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("CA", "123456789", null));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("CA", "123456789", subject(TaxIdSubject.ANY)));

        assertDeduced("BN", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("CAN", "123456789", subject(TaxIdSubject.ENTITY)));
        assertDeduced("BN", TaxIdDeductionSource.DOCUMENT_TYPE,
                TaxIds.deduce("CA", "123456789", document("BN", TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("CA", "12345678", subject(TaxIdSubject.ENTITY)));
    }
}
