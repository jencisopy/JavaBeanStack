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
 * NIPT y NID de Albania.
 *
 * @author Jorge Enciso
 */
public class AlbaniaRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujetos y nivel (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("AL");
        assertEquals(List.of("NIPT", "NID"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdSubject.PERSON, types.get(1).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(1).level());
        assertFalse(types.get(0).checkDigitBlocking());
        assertFalse(types.get(1).checkDigitBlocking());
    }

    @Test
    @DisplayName("Ejemplos de la ficha de NIPT y NID válidos y normalizados a mayúsculas (CA2-02)")
    public void validos() {
        assertStructure("AL", "NIPT", "J12345678N");
        assertStructure("AL", "NIPT", "j12345678n");
        assertStructure("AL", "NID", "I05101999Q");
        assertStructure("AL", "NID", "i05101999q");
        assertEquals("J12345678N", TaxIds.canonical("AL", "NIPT", " j1234-5678n "));
        assertEquals("I05101999Q", TaxIds.canonical("AL", "NID", " i0510.1999q "));
    }

    @Test
    @DisplayName("Rechaza CHARSET, LENGTH y STRUCTURE en NIPT y NID (CA2-02)")
    public void negativos() {
        for (String type : List.of("NIPT", "NID")) {
            assertRejected(TaxIdCause.CHARSET, "AL", type, "J12345678*");
            assertRejected(TaxIdCause.LENGTH, "AL", type, "J1234567N");
            assertRejected(TaxIdCause.LENGTH, "AL", type, "J123456789N");
            assertRejected(TaxIdCause.STRUCTURE, "AL", type, "112345678N");
            assertRejected(TaxIdCause.STRUCTURE, "AL", type, "J123456780");
            assertRejected(TaxIdCause.STRUCTURE, "AL", type, "J123A5678N");
        }
    }

    @Test
    @DisplayName("Deducción: jurídica -> NIPT; física contribuyente -> NIPT; física no contribuyente -> sin tipo (CA2-04)")
    public void deduccion() {
        assertDeduced("NIPT", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("AL", "J12345678N", subject(TaxIdSubject.ENTITY)));
        assertDeduced("NIPT", TaxIdDeductionSource.TAXPAYER,
                TaxIds.deduce("ALB", "J12345678N", new TaxIdHints(null, TaxIdSubject.PERSON, true, "NIPT")));
        assertDeduced("NID", TaxIdDeductionSource.DOCUMENT_TYPE,
                TaxIds.deduce("AL", "I05101999Q", new TaxIdHints("NID", TaxIdSubject.PERSON, true, "NIPT")));

        TaxIdDeduction nonTaxpayer = TaxIds.deduce("AL", "I05101999Q",
                new TaxIdHints(null, TaxIdSubject.PERSON, false, "NIPT"));
        assertDeduced(null, TaxIdDeductionSource.NONE, nonTaxpayer);
        assertEquals(List.of("NIPT", "NID"), nonTaxpayer.candidates().stream().map(TaxIdType::code).toList());

        TaxIdDeduction unknown = TaxIds.deduce("AL", "I05101999Q",
                new TaxIdHints(null, TaxIdSubject.PERSON, null, "NIPT"));
        assertDeduced(null, TaxIdDeductionSource.NONE, unknown);
        assertEquals(List.of("NIPT", "NID"), unknown.candidates().stream().map(TaxIdType::code).toList());
    }
}
