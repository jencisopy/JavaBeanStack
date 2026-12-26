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
 * TIN de Uganda.
 *
 * @author Jorge Enciso
 */
public class UgandaRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujeto y nivel (CA1-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("UG");
        assertEquals(List.of("TIN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertFalse(types.get(0).checkDigitBlocking());
    }

    @Test
    @DisplayName("Diez dígitos válidos y normalización de separadores")
    public void validos() {
        assertStructure("UG", "TIN", "1000000001");
        assertStructure("UG", "TIN", "1000-000-001");
        assertEquals("1000000001", TaxIds.canonical("UG", "TIN", " 1000.000/001 "));
    }

    @Test
    @DisplayName("Rechaza caracteres no admitidos y longitudes distintas de 10 (CA1-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "UG", "TIN", "100000000A");
        assertRejected(TaxIdCause.CHARSET, "UG", "TIN", "100000000\uff11");
        assertRejected(TaxIdCause.LENGTH, "UG", "TIN", "100000000");
        assertRejected(TaxIdCause.LENGTH, "UG", "TIN", "10000000012");
        assertRejected(TaxIdCause.LENGTH, "UG", "TIN", "-");
    }

    @Test
    @DisplayName("Deducción: tipo único por formato")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("UG", "1000000001", null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("UGA", "1000000001", subject(TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("UG", "100000000", null));
    }
}
