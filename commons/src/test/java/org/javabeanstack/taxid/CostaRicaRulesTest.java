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
 * Cédula jurídica de Costa Rica.
 *
 * @author Jorge Enciso
 */
public class CostaRicaRulesTest {

    @Test
    @DisplayName("Consecutivo numérico y alfanumérico, sin dígito verificador (CA3-02)")
    public void consecutivo() {
        for (String value : List.of("3-999-000001", "3999000001", "3-999-A00001", "3999ABCDEF", "0-000-00000Z")) {
            assertStructure("CR", "CJ", value);
        }
        assertEquals(TaxIdLevel.STRUCTURE, TaxIds.getTypes("CR").get(0).level());
        assertEquals(1, TaxIds.getTypes("CR").size());
    }

    @Test
    @DisplayName("Quita guiones y espacios, pasa a mayúsculas y presenta con máscara")
    public void formas() {
        assertEquals("3999A00001", TaxIds.canonical("CR", "CJ", " 3-999 a00001 "));
        assertEquals("3-999-A00001", TaxIds.validate("CR", "CJ", "3999a00001").display());
    }

    @Test
    @DisplayName("Rechaza por caracteres, longitud y letras en los cuatro primeros")
    public void estructura() {
        assertRejected(TaxIdCause.CHARSET, "CR", "CJ", "3.999.000001");
        assertRejected(TaxIdCause.CHARSET, "CR", "CJ", "3-999-\u00d100001");
        assertRejected(TaxIdCause.LENGTH, "CR", "CJ", "399900001");
        assertRejected(TaxIdCause.LENGTH, "CR", "CJ", "39990000011");
        assertRejected(TaxIdCause.STRUCTURE, "CR", "CJ", "3-99A-000001");
    }

    @Test
    @DisplayName("Deducción solo en persona jurídica; física o sin dato, sin tipo")
    public void deduccion() {
        for (String value : List.of("3-999-000001", "3-999-A00001")) {
            assertDeduced("CJ", TaxIdDeductionSource.SUBJECT,
                    TaxIds.deduce("CR", value, subject(TaxIdSubject.ENTITY)));
            assertDeduced(null, TaxIdDeductionSource.NONE,
                    TaxIds.deduce("CRI", value, subject(TaxIdSubject.PERSON)));
            assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("CR", value, null));
        }
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("CR", "100000000", subject(TaxIdSubject.ENTITY)));
    }

    @Test
    @DisplayName("El tipo de documento lo deduce solo en persona jurídica; física o sin dato, sin tipo (DA9, DA17)")
    public void deduccionPorDocumento() {
        for (String value : List.of("3-999-000001", "3-999-A00001")) {
            assertDeduced(null, TaxIdDeductionSource.NONE,
                    TaxIds.deduce("CR", value, document("CJ", TaxIdSubject.PERSON)));
            assertDeduced("CJ", TaxIdDeductionSource.DOCUMENT_TYPE,
                    TaxIds.deduce("CR", value, document("CJ", TaxIdSubject.ENTITY)));
            assertDeduced(null, TaxIdDeductionSource.NONE,
                    TaxIds.deduce("CR", value, document("CJ", null)));
            assertDeduced(null, TaxIdDeductionSource.NONE,
                    TaxIds.deduce("CR", value, subject(TaxIdSubject.ANY)));
            assertDeduced(null, TaxIdDeductionSource.NONE,
                    TaxIds.deduce("CR", value, document("CJ", TaxIdSubject.ANY)));
        }
    }
}
