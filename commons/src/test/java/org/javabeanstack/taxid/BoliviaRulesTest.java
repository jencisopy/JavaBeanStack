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
 * NIT de Bolivia.
 *
 * @author Jorge Enciso
 */
public class BoliviaRulesTest {

    @Test
    @DisplayName("Persona natural, jurídica, extranjera y números sin esos códigos (CA2-02)")
    public void variantes() {
        for (String value : List.of("1000000021", "1000000011", "1000000041", "1000000000")) {
            assertStructure("BO", "NIT", value);
        }
    }

    @Test
    @DisplayName("El rango de 5 a 12 del formulario no rechaza (CA2-02)")
    public void longitud() {
        for (int length = 1; length <= 20; length++) {
            assertStructure("BO", "NIT", "1".repeat(length));
        }
    }

    @Test
    @DisplayName("Quita espacios, puntos y guiones; conserva los ceros")
    public void formas() {
        assertEquals("0100000021", TaxIds.canonical("BO", "NIT", " 0.100-000 021 "));
    }

    @Test
    @DisplayName("Solo dígitos ASCII")
    public void estructura() {
        assertRejected(TaxIdCause.CHARSET, "BO", "NIT", "10000000A1");
        assertRejected(TaxIdCause.CHARSET, "BO", "NIT", "\u0661\u0662\u0663\u0664\u0665");
        assertRejected(TaxIdCause.LENGTH, "BO", "NIT", "-");
    }

    @Test
    @DisplayName("Deducción: tipo único")
    public void deduccion() {
        assertDeduced("NIT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("BO", "1000000021", null));
        assertDeduced("NIT", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("BOL", "123", subject(TaxIdSubject.PERSON)));
    }
}
