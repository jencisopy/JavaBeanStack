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
 * TIN de Nigeria.
 *
 * @author Jorge Enciso
 */
public class NigeriaRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujeto y nivel (CA1-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("NG");
        assertEquals(List.of("TIN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertFalse(types.get(0).checkDigitBlocking());
    }

    @Test
    @DisplayName("Ejemplo de la ficha (12 dígitos 8-4) y formato de 10 dígitos (CA1-03)")
    public void validos() {
        assertStructure("NG", "TIN", "12345678-0001");
        assertStructure("NG", "TIN", "123456780001");
        assertStructure("NG", "TIN", "1234567890");
        assertEquals("123456780001", TaxIds.canonical("NG", "TIN", " 12345678-0001 "));
        assertEquals("1234567890", TaxIds.canonical("NG", "TIN", "1234.5678 90"));
    }

    @Test
    @DisplayName("Rechaza caracteres no admitidos y longitudes distintas de 10 y 12 (CA1-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "NG", "TIN", "12345678-000A");
        assertRejected(TaxIdCause.CHARSET, "NG", "TIN", "123456789\uff10");
        assertRejected(TaxIdCause.LENGTH, "NG", "TIN", "123456789");
        assertRejected(TaxIdCause.LENGTH, "NG", "TIN", "12345678901");
        assertRejected(TaxIdCause.LENGTH, "NG", "TIN", "1234567890123");
        assertRejected(TaxIdCause.LENGTH, "NG", "TIN", "-");
    }

    @Test
    @DisplayName("Deducción: tipo único por formato")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("NG", "12345678-0001", null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("NGA", "1234567890", subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("NG", "12345678901", null));
    }
}
