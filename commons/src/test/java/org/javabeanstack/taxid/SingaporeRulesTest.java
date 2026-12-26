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
 * UEN y NRIC / FIN de Singapur.
 *
 * @author Jorge Enciso
 */
public class SingaporeRulesTest {

    private static final String UEN_9 = "12345678A";
    private static final String UEN_10 = "201912345A";
    private static final String UEN_OTHER_10 = "T08LL1234A";
    private static final String NRIC = "S1234567A";

    @Test
    @DisplayName("Devuelve UEN (entidad) y NRIC (persona) en el orden de la ficha (CA1-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("SG");
        assertEquals(List.of("UEN", "NRIC"), types.stream().map(TaxIdType::code).toList());
        assertEquals(types, TaxIds.getTypes("SGP"));
        assertEquals(TaxIdSubject.ENTITY, types.get(0).subject());
        assertEquals(TaxIdSubject.PERSON, types.get(1).subject());
        for (TaxIdType type : types) {
            assertEquals(TaxIdLevel.STRUCTURE, type.level());
            assertFalse(type.checkDigitBlocking());
            assertEquals("", type.mask());
            assertEquals("2026-12-25", type.ruleVersion());
        }
    }

    @Test
    @DisplayName("Valida estructura y rechaza CHARSET, LENGTH y STRUCTURE en UEN y NRIC (CA1-03)")
    public void estructura() {
        assertStructure("SG", "UEN", UEN_9);
        assertStructure("SG", "UEN", UEN_10);
        assertStructure("SG", "UEN", UEN_OTHER_10);
        assertRejected(TaxIdCause.CHARSET, "SG", "UEN", "20191234_A");
        assertRejected(TaxIdCause.CHARSET, "SG", "UEN", "201912345\u0131");
        assertRejected(TaxIdCause.LENGTH, "SG", "UEN", "1234567A");
        assertRejected(TaxIdCause.LENGTH, "SG", "UEN", "2019123456A");
        assertRejected(TaxIdCause.STRUCTURE, "SG", "UEN", "123456789");
        assertRejected(TaxIdCause.STRUCTURE, "SG", "UEN", "20191234A0");

        for (String prefix : List.of("S", "T", "F", "G", "M")) {
            assertStructure("SG", "NRIC", prefix + "1234567A");
        }
        assertRejected(TaxIdCause.CHARSET, "SG", "NRIC", "S1234567$");
        assertRejected(TaxIdCause.CHARSET, "SG", "NRIC", "S1234567\u0131");
        assertRejected(TaxIdCause.LENGTH, "SG", "NRIC", "S123456A");
        assertRejected(TaxIdCause.LENGTH, "SG", "NRIC", "S12345678A");
        assertRejected(TaxIdCause.STRUCTURE, "SG", "NRIC", "A1234567A");
        assertRejected(TaxIdCause.STRUCTURE, "SG", "NRIC", "S12A4567A");
        assertRejected(TaxIdCause.STRUCTURE, "SG", "NRIC", "S12345678");
    }

    @Test
    @DisplayName("UEN: ITR de 10 dígitos (E1-01) y compañía extranjera F + tres espacios (I1-01), formas de la ficha OCDE")
    public void formasDeLaFichaOcde() {
        //"ITR: NNNNNNNNNC or NNNNNNNNNN (10 characters)"
        assertStructure("SG", "UEN", "1234567890");
        assertStructure("SG", "UEN", "123456789C");
        assertDeduced("UEN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("SG", "1234567890", null));

        //"F000NNNNNC or FDDDNNNNNC - for Foreign Companies", D es un espacio
        assertStructure("SG", "UEN", "F00012345A");
        assertStructure("SG", "UEN", "F   12345A");
        assertEquals("F12345A", TaxIds.canonical("SG", "UEN", "F   12345A"));
        assertDeduced("UEN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("SG", "F   12345A", null));

        //7 u 8 caracteres con otra forma siguen siendo un largo incorrecto
        for (String value : List.of("T12345A", "F123456", "F1234AB", "F123456A", "1234567")) {
            assertRejected(TaxIdCause.LENGTH, "SG", "UEN", value);
        }
    }

    @Test
    @DisplayName("Quita separadores habituales y normaliza a mayúsculas ASCII (CA1-04)")
    public void separadores() {
        assertEquals(UEN_10, TaxIds.canonical("SG", "UEN", " 2019-12345-a "));
        assertEquals(NRIC, TaxIds.canonical("SG", "NRIC", " s 1234567-a "));
        assertStructure("SG", "UEN", "t08ll 1234 a");
        assertStructure("SG", "NRIC", "m-1234567-z");
    }

    @Test
    @DisplayName("Deduce UEN por largo/forma y distingue UEN de NRIC por clase de sujeto cuando coinciden (CA1-05)")
    public void deduccion() {
        assertDeduced("UEN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("SG", UEN_10, null));
        assertDeduced("UEN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("SG", UEN_9, null));

        // NRIC de 9 caracteres también cumple el formato permisivo de UEN: decide la clase de sujeto.
        assertDeduced("NRIC", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("SG", NRIC, subject(TaxIdSubject.PERSON)));
        assertDeduced("UEN", TaxIdDeductionSource.SUBJECT,
                TaxIds.deduce("SGP", NRIC, subject(TaxIdSubject.ENTITY)));
        TaxIdDeduction ambiguous = TaxIds.deduce("SG", NRIC, null);
        assertDeduced(null, TaxIdDeductionSource.NONE, ambiguous);
        assertEquals(List.of("UEN", "NRIC"), ambiguous.candidates().stream().map(TaxIdType::code).toList());
    }
}
