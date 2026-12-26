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
 * TIN y FIN de Azerbaiyán.
 *
 * @author Jorge Enciso
 */
public class AzerbaijanRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujetos y nivel (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("AZ");
        assertEquals(List.of("TIN", "FIN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdSubject.PERSON, types.get(1).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(1).level());
        assertFalse(types.get(0).checkDigitBlocking());
        assertFalse(types.get(1).checkDigitBlocking());
    }

    @Test
    @DisplayName("Ejemplos de la ficha de TIN y FIN válidos; cero permitido en FIN (CA2-02)")
    public void validos() {
        assertStructure("AZ", "TIN", "1525855852");
        assertStructure("AZ", "TIN", "1325678851");
        assertStructure("AZ", "FIN", "5VBK5VR");
        assertStructure("AZ", "FIN", "5vbk5vr");
        assertStructure("AZ", "FIN", "50BK5V0");
        assertEquals("5VBK5VR", TaxIds.canonical("AZ", "FIN", " 5vbk-5vr "));
    }

    @Test
    @DisplayName("Rechaza CHARSET, LENGTH y STRUCTURE; FIN con letra O da STRUCTURE (CA2-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "AZ", "TIN", "132567885A");
        assertRejected(TaxIdCause.LENGTH, "AZ", "TIN", "132567881");
        assertRejected(TaxIdCause.LENGTH, "AZ", "TIN", "13256788512");
        for (String last : List.of("0", "3", "4", "5", "6", "7", "8", "9")) {
            assertRejected(TaxIdCause.STRUCTURE, "AZ", "TIN", "132567885" + last);
        }

        assertRejected(TaxIdCause.CHARSET, "AZ", "FIN", "5VBK5V*");
        assertRejected(TaxIdCause.LENGTH, "AZ", "FIN", "5VBK5V");
        assertRejected(TaxIdCause.LENGTH, "AZ", "FIN", "5VBK5VR1");
        assertRejected(TaxIdCause.STRUCTURE, "AZ", "FIN", "5OBK5VR");
        assertRejected(TaxIdCause.STRUCTURE, "AZ", "FIN", "5obk5vr");
    }

    @Test
    @DisplayName("Deducción: 10 dígitos TIN y 7 caracteres FIN (PERSON) (DA1)")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("AZ", "1325678851", null));
        TaxIdDeduction fin = TaxIds.deduce("AZE", "5VBK5VR", subject(TaxIdSubject.PERSON));
        assertDeduced("FIN", TaxIdDeductionSource.FORMAT, fin);
        assertEquals(TaxIdSubject.PERSON, fin.type().subject());
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("AZ", "5OBK5VR", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("AZ", "1325678859", null));
    }
}
