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
 * INN de Rusia.
 *
 * @author Jorge Enciso
 */
public class RussiaRulesTest {

    private static final String INN_10 = "7701234567";
    private static final String INN_12 = "770123456789";

    @Test
    @DisplayName("Devuelve únicamente INN con nivel de estructura (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("RU");
        assertEquals(List.of("INN"), types.stream().map(TaxIdType::code).toList());
        assertEquals(types, TaxIds.getTypes("RUS"));
        TaxIdType inn = types.get(0);
        assertEquals(TaxIdSubject.ANY, inn.subject());
        assertEquals(TaxIdLevel.STRUCTURE, inn.level());
        assertFalse(inn.checkDigitBlocking());
        assertEquals("", inn.mask());
        assertEquals("2026-12-25", inn.ruleVersion());
    }

    @Test
    @DisplayName("Acepta 10 y 12 dígitos; rechaza 11 con LENGTH y caracteres inválidos con CHARSET (CA2-02, CA2-04)")
    public void estructura() {
        assertStructure("RU", "INN", INN_10);
        assertStructure("RU", "INN", INN_12);
        assertRejected(TaxIdCause.LENGTH, "RU", "INN", "770123456");
        assertRejected(TaxIdCause.LENGTH, "RU", "INN", "77012345678");
        assertRejected(TaxIdCause.LENGTH, "RU", "INN", "7701234567890");
        assertRejected(TaxIdCause.CHARSET, "RU", "INN", "770123456A");
        assertRejected(TaxIdCause.CHARSET, "RU", "INN", "7701234567A");
        assertRejected(TaxIdCause.CHARSET, "RU", "INN", "7701234567\uff18");
    }

    @Test
    @DisplayName("Quita separadores habituales al normalizar INN")
    public void separadores() {
        assertEquals(INN_10, TaxIds.canonical("RU", "INN", " 7701-234.567 "));
        assertEquals(INN_12, TaxIds.canonical("RU", "INN", "7701 2345 6789"));
        assertStructure("RU", "INN", "7701-234567");
        assertStructure("RU", "INN", "7701/2345/6789");
    }

    @Test
    @DisplayName("Deduce INN para 10 o 12 dígitos y no deduce para 11")
    public void deduccion() {
        assertDeduced("INN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("RU", INN_10, null));
        assertDeduced("INN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("RUS", INN_12, null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("RU", "77012345678", null));
    }
}
