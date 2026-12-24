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

import static org.javabeanstack.taxid.TaxIdTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * EIN de los Estados Unidos.
 *
 * @author Jorge Enciso
 */
public class UnitedStatesRulesTest {

    @Test
    @DisplayName("Nueve dígitos, con o sin guion; llega solo a estructura (CA2-03)")
    public void estructuraSolamente() {
        for (String value : new String[]{"12-3456789", "123456789", "00-0000000", "99 9999999"}) {
            assertStructure("US", "EIN", value);
        }
        assertEquals(TaxIdLevel.STRUCTURE, TaxIds.getTypes("US").get(0).level());
        assertEquals(1, TaxIds.getTypes("US").size());
    }

    @Test
    @DisplayName("Forma canónica sin guion y presentación con máscara")
    public void formas() {
        assertEquals("123456789", TaxIds.canonical("US", "EIN", " 12-3456789 "));
        assertEquals("12-3456789", TaxIds.validate("US", "EIN", "123456789").display());
    }

    @Test
    @DisplayName("La máscara de un SSN o un ITIN no es un EIN")
    public void mascaraAjena() {
        assertRejected(TaxIdCause.STRUCTURE, "US", "EIN", "000-00-0000");
        assertRejected(TaxIdCause.STRUCTURE, "US", "EIN", "900-00-0000");
        assertRejected(TaxIdCause.STRUCTURE, "US", "EIN", "123-456789");
        assertRejected(TaxIdCause.STRUCTURE, "US", "EIN", "-");
    }

    @Test
    @DisplayName("Rechaza por longitud y caracteres")
    public void negativos() {
        assertRejected(TaxIdCause.LENGTH, "US", "EIN", "12345678");
        assertRejected(TaxIdCause.LENGTH, "US", "EIN", "1234567890");
        assertRejected(TaxIdCause.CHARSET, "US", "EIN", "12-345678A");
        assertRejected(TaxIdCause.CHARSET, "US", "EIN", "12.3456789");
    }

    @Test
    @DisplayName("Deducción: por máscara; sin guion, solo en persona jurídica")
    public void deduccion() {
        assertDeduced("EIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("US", "12-3456789", subject(TaxIdSubject.PERSON)));
        assertDeduced("EIN", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("USA", "123456789", subject(TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("US", "123456789", subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("US", "123456789", null));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("US", "000-00-0000", subject(TaxIdSubject.ENTITY)));
    }

    @Test
    @DisplayName("El tipo de documento lo deduce solo en persona jurídica; física o sin dato, sin tipo (DA9, DA17)")
    public void deduccionPorDocumento() {
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("US", "123456789", document("EIN", TaxIdSubject.PERSON)));
        assertDeduced("EIN", TaxIdDeductionSource.DOCUMENT_TYPE,
                TaxIds.deduce("US", "123456789", document("EIN", TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("US", "123456789", document("EIN", null)));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("US", "123456789", subject(TaxIdSubject.ANY)));
        assertDeduced(null, TaxIdDeductionSource.NONE,
                TaxIds.deduce("US", "123456789", document("EIN", TaxIdSubject.ANY)));
        assertDeduced("EIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("US", "12-3456789", document("EIN", TaxIdSubject.PERSON)));
        assertDeduced("EIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("US", "12-3456789", document("EIN", null)));
    }
}
