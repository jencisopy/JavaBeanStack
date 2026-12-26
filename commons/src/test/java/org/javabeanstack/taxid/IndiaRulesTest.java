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
 * Permanent Account Number (PAN) de la India.
 *
 * @author Jorge Enciso
 */
public class IndiaRulesTest {

    /** Ejemplo oficial de la ficha OCDE de la India. */
    private static final String OFFICIAL_PAN = "AFZPK7190K";

    @Test
    @DisplayName("Devuelve únicamente PAN con nivel de estructura (CA1-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("IN");
        assertEquals(List.of("PAN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(types, TaxIds.getTypes("IND"));
        TaxIdType pan = types.get(0);
        assertEquals(TaxIdSubject.ANY, pan.subject());
        assertEquals(TaxIdLevel.STRUCTURE, pan.level());
        assertFalse(pan.checkDigitBlocking());
        assertEquals("", pan.mask());
        assertEquals("2026-12-25", pan.ruleVersion());
    }

    @Test
    @DisplayName("Valida 5 letras, 4 números y 1 letra; rechaza CHARSET, LENGTH y STRUCTURE (CA1-03)")
    public void estructura() {
        assertStructure("IN", "PAN", OFFICIAL_PAN);
        assertStructure("IN", "PAN", "ABCDE0000Z");

        assertRejected(TaxIdCause.CHARSET, "IN", "PAN", "AFZPK7190$");
        assertRejected(TaxIdCause.CHARSET, "IN", "PAN", "AFZPK7190\u0131");
        assertRejected(TaxIdCause.LENGTH, "IN", "PAN", "12345");
        assertRejected(TaxIdCause.LENGTH, "IN", "PAN", "AFZPK7190");
        assertRejected(TaxIdCause.LENGTH, "IN", "PAN", "AFZPK7190KK");

        // Posiciones fijas incumplidas con largo y charset válidos.
        assertRejected(TaxIdCause.STRUCTURE, "IN", "PAN", "1FZPK7190K");
        assertRejected(TaxIdCause.STRUCTURE, "IN", "PAN", "AFZPKA190K");
        assertRejected(TaxIdCause.STRUCTURE, "IN", "PAN", "AFZPK71901");
    }

    @Test
    @DisplayName("Quita separadores y normaliza a mayúsculas ASCII (CA1-04)")
    public void separadores() {
        assertEquals(OFFICIAL_PAN, TaxIds.canonical("IN", "PAN", " afzpk-7190-k "));
        assertEquals(OFFICIAL_PAN, TaxIds.canonical("IN", "PAN", "AFZPK 7190.K"));
        assertStructure("IN", "PAN", "afzpk 7190 k");
    }

    @Test
    @DisplayName("Deduce PAN por formato solo cuando cumple la estructura (CA1-05)")
    public void deduccion() {
        assertDeduced("PAN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("IN", OFFICIAL_PAN, null));
        assertDeduced("PAN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("IND", "afzpk-7190-k", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("IN", "1234567890", null));
    }
}
