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
 * TIN de Catar (GTA y QFC).
 *
 * @author Jorge Enciso
 */
public class QatarRulesTest {

    private static final String GTA_TIN = "5000123456";
    /** Ejemplo oficial de la ficha OCDE para entidades QFC. */
    private static final String QFC_TIN = "T00001";

    @Test
    @DisplayName("Devuelve únicamente TIN con nivel de estructura (CA3-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("QA");
        assertEquals(List.of("TIN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(types, TaxIds.getTypes("QAT"));
        TaxIdType tin = types.get(0);
        assertEquals(TaxIdSubject.ANY, tin.subject());
        assertEquals(TaxIdLevel.STRUCTURE, tin.level());
        assertFalse(tin.checkDigitBlocking());
        assertEquals("", tin.mask());
        assertEquals("2026-12-25", tin.ruleVersion());
    }

    @Test
    @DisplayName("Acepta 10 dígitos empezando con 5 o T + 5 dígitos; rechaza CHARSET, LENGTH y STRUCTURE (CA3-02)")
    public void estructura() {
        assertStructure("QA", "TIN", GTA_TIN);
        assertStructure("QA", "TIN", QFC_TIN);

        assertRejected(TaxIdCause.CHARSET, "QA", "TIN", "500012345$");
        assertRejected(TaxIdCause.CHARSET, "QA", "TIN", "T0000\uff11");
        assertRejected(TaxIdCause.CHARSET, "QA", "TIN", "5000_123456");

        assertRejected(TaxIdCause.LENGTH, "QA", "TIN", "T0001");
        assertRejected(TaxIdCause.LENGTH, "QA", "TIN", "5000123");
        assertRejected(TaxIdCause.LENGTH, "QA", "TIN", "50001234");
        assertRejected(TaxIdCause.LENGTH, "QA", "TIN", "500012345");
        assertRejected(TaxIdCause.LENGTH, "QA", "TIN", "50001234567");

        // Posiciones fijas incumplidas con largo (6 o 10) y charset válidos.
        assertRejected(TaxIdCause.STRUCTURE, "QA", "TIN", "4000123456");
        assertRejected(TaxIdCause.STRUCTURE, "QA", "TIN", "500012345A");
        assertRejected(TaxIdCause.STRUCTURE, "QA", "TIN", "X00001");
        assertRejected(TaxIdCause.STRUCTURE, "QA", "TIN", "500001");
        assertRejected(TaxIdCause.STRUCTURE, "QA", "TIN", "T0000A");
    }

    @Test
    @DisplayName("Quita separadores habituales y normaliza a mayúsculas ASCII")
    public void separadores() {
        assertEquals(GTA_TIN, TaxIds.canonical("QA", "TIN", " 5000-123.456 "));
        assertEquals(QFC_TIN, TaxIds.canonical("QA", "TIN", " t-00001 "));
        assertStructure("QA", "TIN", "t 00001");
        assertStructure("QA", "TIN", "5000 123 456");
    }

    @Test
    @DisplayName("Deduce TIN por formato para ambas variantes")
    public void deduccion() {
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("QA", GTA_TIN, null));
        assertDeduced("TIN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("QAT", "t00001", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("QA", "4000123456", null));
    }
}
