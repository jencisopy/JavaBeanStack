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
 * PIN de Kenia.
 *
 * @author Jorge Enciso
 */
public class KenyaRulesTest {

    @Test
    @DisplayName("Tipos declarados en orden, sujeto y nivel (CA1-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("KE");
        assertEquals(List.of("PIN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdLevel.STRUCTURE, types.get(0).level());
        assertFalse(types.get(0).checkDigitBlocking());
    }

    @Test
    @DisplayName("Ejemplos de la ficha, minúsculas y forma canónica en mayúsculas (CA1-03)")
    public void validos() {
        assertStructure("KE", "PIN", "P123456789X");
        assertStructure("KE", "PIN", "A123456789X");
        assertStructure("KE", "PIN", "p123456789x");
        assertStructure("KE", "PIN", "Z000000000M");
        assertEquals("P123456789X", TaxIds.canonical("KE", "PIN", " p123456789x "));
        assertEquals("P123456789X", TaxIds.validate("KE", "PIN", "p123456789x").canonical());
    }

    @Test
    @DisplayName("Rechaza caracteres no admitidos, largo y posiciones fijas incumplidas (CA1-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "KE", "PIN", "P123456789*");
        assertRejected(TaxIdCause.CHARSET, "KE", "PIN", "P123456789\u00d1");
        assertRejected(TaxIdCause.LENGTH, "KE", "PIN", "P12345678X");
        assertRejected(TaxIdCause.LENGTH, "KE", "PIN", "P1234567890X");
        assertRejected(TaxIdCause.STRUCTURE, "KE", "PIN", "1123456789X");
        assertRejected(TaxIdCause.STRUCTURE, "KE", "PIN", "P1234567890");
        assertRejected(TaxIdCause.STRUCTURE, "KE", "PIN", "P1234A6789X");
    }

    @Test
    @DisplayName("Deducción: tipo único por formato")
    public void deduccion() {
        assertDeduced("PIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("KE", "p123456789x", null));
        assertDeduced("PIN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("KEN", "A123456789X", subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("KE", "1123456789X", null));
    }
}
