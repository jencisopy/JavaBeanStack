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
 * BIR de Trinidad y Tobago.
 *
 * @author Jorge Enciso
 */
public class TrinidadAndTobagoRulesTest {

    @Test
    @DisplayName("Tipos del país en orden y metadatos (CA1-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("TT");
        assertEquals(List.of("BIR"), types.stream().map(TaxIdType::code).toList());
        assertEquals(List.of("BIR"), TaxIds.getTypes("TTO").stream().map(TaxIdType::code).toList());
        TaxIdType bir = types.get(0);
        assertEquals("TT", bir.country());
        assertEquals(TaxIdSubject.ANY, bir.subject());
        assertEquals(TaxIdLevel.STRUCTURE, bir.level());
        assertFalse(bir.checkDigitBlocking());
    }

    @Test
    @DisplayName("Diez dígitos, quitando separadores y conservando ceros")
    public void validos() {
        for (String value : List.of("0000000000", "1234567890", "123-456-7890", " 012.345/6789 ")) {
            assertStructure("TT", "BIR", value);
        }
        assertEquals("0123456789", TaxIds.canonical("TT", "BIR", " 012-345-6789 "));
        assertEquals("0123456789", TaxIds.validate("TT", "BIR", "012-345-6789").display());
    }

    @Test
    @DisplayName("Rechaza por caracteres y longitud (CA1-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "TT", "BIR", "123456789A");
        assertRejected(TaxIdCause.CHARSET, "TT", "BIR", "123_4567890");
        assertRejected(TaxIdCause.CHARSET, "TT", "BIR", "\uff11234567890");
        assertRejected(TaxIdCause.LENGTH, "TT", "BIR", "123456789");
        assertRejected(TaxIdCause.LENGTH, "TT", "BIR", "12345678901");
        assertRejected(TaxIdCause.LENGTH, "TT", "BIR", "-");
    }

    @Test
    @DisplayName("Deducción: tipo único")
    public void deduccion() {
        assertDeduced("BIR", TaxIdDeductionSource.FORMAT, TaxIds.deduce("TT", "1234567890", null));
        assertDeduced("BIR", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("TTO", "123-456-7890", subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("TT", "123456789", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("TT", "12345678901", null));
    }
}
