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
 * {@code AFM} de Grecia ({@code GR}, prefijos {@code EL} y {@code GR}). Usa
 * únicamente valores sintéticos ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class GreeceRulesTest {

    private static final String SYNTHETIC_AFM = "123456789";

    @Test
    @DisplayName("Tipos de Grecia bajo GR/GRC y ausencia de EL como código de país (CA4-01, CA4-04, D8, D16)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("GR");
        assertEquals(List.of("AFM"), types.stream().map(TaxIdType::code).toList());
        assertEquals(types, TaxIds.getTypes("GRC"));

        TaxIdType afm = types.get(0);
        assertEquals("GR", afm.country());
        assertEquals(TaxIdSubject.ANY, afm.subject());
        assertEquals(TaxIdLevel.STRUCTURE, afm.level());
        assertFalse(afm.checkDigitBlocking());
        assertEquals("", afm.mask());
        assertEquals("2026-12-25", afm.ruleVersion());
        assertFalse(afm.label().isBlank());
        assertFalse(afm.hint().isBlank());

        assertTrue(TaxIds.getTypes("EL").isEmpty());
        TaxIdResult comoPaisEl = TaxIds.validate("EL", "AFM", SYNTHETIC_AFM);
        assertEquals(TaxIdStatus.UNSUPPORTED, comoPaisEl.status());
        assertEquals(TaxIdCause.COUNTRY_UNKNOWN, comoPaisEl.cause());
    }

    @Test
    @DisplayName("Prefijos EL y GR producen la misma forma canónica y sameNumber verdadero (CA4-04)")
    public void afmPrefijosElYGr() {
        TaxIdResult sinPrefijo = TaxIds.validate("GR", "AFM", SYNTHETIC_AFM);
        assertStructure("GR", "AFM", SYNTHETIC_AFM);
        assertStructure("GR", "AFM", "012345678");

        assertEquals(SYNTHETIC_AFM, TaxIds.canonical("GR", "AFM", "EL123456789"));
        assertEquals(SYNTHETIC_AFM, TaxIds.canonical("GR", "AFM", "GR123456789"));
        assertTrue(TaxIdAssessment.sameNumber("GR", "AFM", "EL123456789", "GR123456789"));
        assertTrue(TaxIdAssessment.sameNumber("GR", null, "EL123456789", "GR123456789"));

        for (String variante : List.of(
                "EL123456789", "EL 123 456 789", "el-123.456/789",
                "GR123456789", "GR 123 456 789", "gr-123.456/789")) {
            TaxIdResult conPrefijo = TaxIds.validate("GR", "AFM", variante);
            assertEquals(SYNTHETIC_AFM, conPrefijo.canonical(), variante);
            assertEquals(sinPrefijo, conPrefijo, variante);
            assertTrue(TaxIdAssessment.sameNumber("GR", "AFM", variante, SYNTHETIC_AFM));
            assertTrue(TaxIdAssessment.sameNumber("GR", null, variante, SYNTHETIC_AFM));
        }
    }

    @Test
    @DisplayName("Rechazos por CHARSET y LENGTH en AFM (CA4-03)")
    public void rechazos() {
        assertEquals("EL12345", TaxIds.canonical("GR", "AFM", "EL 12345"));
        assertRejected(TaxIdCause.CHARSET, "GR", "AFM", "EL 12345");
        assertEquals("GR12345", TaxIds.canonical("GR", "AFM", "GR 12345"));
        assertRejected(TaxIdCause.CHARSET, "GR", "AFM", "GR 12345");
        assertEquals("EL1234567", TaxIds.canonical("GR", "AFM", "EL1234567"));
        assertRejected(TaxIdCause.CHARSET, "GR", "AFM", "EL1234567");
        assertRejected(TaxIdCause.CHARSET, "GR", "AFM", "12345678A");
        assertRejected(TaxIdCause.CHARSET, "GR", "AFM", "12345678\uff19");
        assertRejected(TaxIdCause.LENGTH, "GR", "AFM", "12345678");
        assertRejected(TaxIdCause.LENGTH, "GR", "AFM", "1234567890");
    }

    @Test
    @DisplayName("Deducción en Grecia con prefijos EL y GR y sin prefijo")
    public void deduccion() {
        assertDeduced("AFM", TaxIdDeductionSource.FORMAT, TaxIds.deduce("GR", "EL123456789", null));
        assertDeduced("AFM", TaxIdDeductionSource.FORMAT, TaxIds.deduce("GR", "GR 123 456 789", null));
        assertDeduced("AFM", TaxIdDeductionSource.FORMAT, TaxIds.deduce("GRC", SYNTHETIC_AFM, null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("EL", SYNTHETIC_AFM, null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("GR", "12345678", null));
    }
}
