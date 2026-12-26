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
 * TIN y NINO de Isla de Man.
 *
 * @author Jorge Enciso
 */
public class IsleOfManRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujetos y nivel (CA3-01, CA3-06)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("IM");
        assertEquals(List.of("TIN", "NINO"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdSubject.PERSON, types.get(1).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(1).level());
        assertFalse(types.get(0).checkDigitBlocking());
        assertFalse(types.get(1).checkDigitBlocking());
    }

    @Test
    @DisplayName("Ejemplos de la ficha de TIN y NINO válidos (CA3-02)")
    public void validos() {
        assertStructure("IM", "TIN", "H111111-11");
        assertStructure("IM", "TIN", "C222222");
        assertStructure("IM", "TIN", "x555555-55");
        assertStructure("IM", "NINO", "MA999999A");
        assertStructure("IM", "NINO", "ma999999d");
        assertEquals("H11111111", TaxIds.canonical("IM", "TIN", " h111111-11 "));
        assertEquals("MA999999A", TaxIds.canonical("IM", "NINO", " ma 999999 a "));
    }

    @Test
    @DisplayName("Rechaza CHARSET, LENGTH y STRUCTURE en TIN y NINO (CA3-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "IM", "TIN", "H111111-1*");
        assertRejected(TaxIdCause.LENGTH, "IM", "TIN", "C22222");
        assertRejected(TaxIdCause.LENGTH, "IM", "TIN", "H111111-1");
        assertRejected(TaxIdCause.LENGTH, "IM", "TIN", "H111111-111");
        assertRejected(TaxIdCause.STRUCTURE, "IM", "TIN", "1222222");
        assertRejected(TaxIdCause.STRUCTURE, "IM", "TIN", "H11111A-11");

        assertRejected(TaxIdCause.CHARSET, "IM", "NINO", "MA999999*");
        assertRejected(TaxIdCause.LENGTH, "IM", "NINO", "MA99999A");
        assertRejected(TaxIdCause.LENGTH, "IM", "NINO", "MA9999990A");
        assertRejected(TaxIdCause.STRUCTURE, "IM", "NINO", "MA999999E");
        assertRejected(TaxIdCause.STRUCTURE, "IM", "NINO", "M1999999A");
    }

    @Test
    @DisplayName("Deducción: TIN y NINO (PERSON) por forma (CA3-06, DA1)")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("IM", "H111111-11", null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("IMN", "C222222", null));
        TaxIdDeduction nino = TaxIds.deduce("IM", "MA999999A", subject(TaxIdSubject.PERSON));
        assertDeduced("NINO", TaxIdDeductionSource.FORMAT, nino);
        assertEquals(TaxIdSubject.PERSON, nino.type().subject());
    }
}
