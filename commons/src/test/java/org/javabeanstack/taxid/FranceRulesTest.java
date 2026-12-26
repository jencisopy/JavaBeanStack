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
 * {@code VAT}, {@code SIREN} y {@code SPI} de Francia ({@code FR}). Todos los
 * valores de prueba son sintéticos ({@code RNF4}).
 *
 * @author Jorge Enciso
 */
public class FranceRulesTest {

    private static final String SYNTHETIC_VAT_NUM = "12123456789";
    private static final String SYNTHETIC_VAT_ALPHA = "AB123456789";
    private static final String SYNTHETIC_SIREN = "123456789";
    private static final String SYNTHETIC_SPI = "1000000000000";

    @Test
    @DisplayName("Tipos y orden de Francia: VAT, SIREN y SPI (CA1-03)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("FR");
        assertEquals(List.of("VAT", "SIREN", "SPI"), types.stream().map(TaxIdType::code).toList());

        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdSubject.ENTITY, types.get(1).subject());
        assertEquals(TaxIdSubject.PERSON, types.get(2).subject());

        for (TaxIdType type : types) {
            assertEquals(TaxIdLevel.STRUCTURE, type.level(), type.code());
            assertFalse(type.checkDigitBlocking(), type.code());
            assertEquals("", type.mask(), type.code());
            assertEquals("2026-12-25", type.ruleVersion(), type.code());
            assertFalse(type.label().isBlank(), type.code());
            assertFalse(type.hint().isBlank(), type.code());
        }
    }

    @Test
    @DisplayName("VAT con y sin prefijo FR, incluido el caso cuya clave empieza con FR (CA1-01, CA1-02)")
    public void vatConYSinPrefijo() {
        for (String base : List.of(SYNTHETIC_VAT_NUM, SYNTHETIC_VAT_ALPHA, "A1123456789", "1A123456789", "FR123456789")) {
            TaxIdResult sinPrefijo = TaxIds.validate("FR", "VAT", base);
            assertStructure("FR", "VAT", base);
            TaxIdResult conPrefijo = TaxIds.validate("FR", "VAT", "FR " + base);
            assertEquals(base, conPrefijo.canonical(), base);
            assertEquals(sinPrefijo, conPrefijo, base);
            assertTrue(TaxIdAssessment.sameNumber("FR", "VAT", "FR-" + base, base), base);
            assertTrue(TaxIdAssessment.sameNumber("FR", null, "fr " + base, base), base);
        }
        assertEquals("FR12345", TaxIds.canonical("FR", "VAT", "FR 12345"));
    }

    @Test
    @DisplayName("SIREN de 9 dígitos y SPI de 13 dígitos comenzando en 0 a 3, sin prefijo FR")
    public void sirenYSpi() {
        assertStructure("FR", "SIREN", SYNTHETIC_SIREN);
        assertStructure("FR", "SIREN", " 123 456 789 ");
        assertEquals(SYNTHETIC_SIREN, TaxIds.canonical("FR", "SIREN", "123.456.789"));
        assertRejected(TaxIdCause.CHARSET, "FR", "SIREN", "FR" + SYNTHETIC_SIREN);

        for (char first : new char[]{'0', '1', '2', '3'}) {
            String spi = first + "000000000000";
            assertStructure("FR", "SPI", spi);
            assertStructure("FR", "SPI", first + "0 00 000 000 000");
        }
        assertRejected(TaxIdCause.CHARSET, "FR", "SPI", "FR" + SYNTHETIC_SPI);
    }

    @Test
    @DisplayName("Rechazos por CHARSET, LENGTH y STRUCTURE en los tres tipos (CA1-05)")
    public void rechazos() {
        //VAT
        assertRejected(TaxIdCause.CHARSET, "FR", "VAT", "AB12345678$");
        assertRejected(TaxIdCause.CHARSET, "FR", "VAT", "AB12345678\uff19");
        assertRejected(TaxIdCause.LENGTH, "FR", "VAT", "AB12345678");
        assertRejected(TaxIdCause.LENGTH, "FR", "VAT", "AB1234567890");
        assertRejected(TaxIdCause.LENGTH, "FR", "VAT", "FR12345");
        assertRejected(TaxIdCause.STRUCTURE, "FR", "VAT", "AB12345678C");
        assertRejected(TaxIdCause.STRUCTURE, "FR", "VAT", "FR AB12345678C");

        //SIREN
        assertRejected(TaxIdCause.CHARSET, "FR", "SIREN", "12345678A");
        assertRejected(TaxIdCause.CHARSET, "FR", "SIREN", "12345678\uff19");
        assertRejected(TaxIdCause.LENGTH, "FR", "SIREN", "12345678");
        assertRejected(TaxIdCause.LENGTH, "FR", "SIREN", "1234567890");

        //SPI
        assertRejected(TaxIdCause.CHARSET, "FR", "SPI", "100000000000A");
        assertRejected(TaxIdCause.CHARSET, "FR", "SPI", "100000000000\uff10");
        assertRejected(TaxIdCause.LENGTH, "FR", "SPI", "100000000000");
        assertRejected(TaxIdCause.LENGTH, "FR", "SPI", "10000000000000");
        for (char first : new char[]{'4', '5', '6', '7', '8', '9'}) {
            assertRejected(TaxIdCause.STRUCTURE, "FR", "SPI", first + "000000000000");
        }
    }

    @Test
    @DisplayName("Deducción con prefijo y por largo entre VAT, SIREN y SPI (CA1-07)")
    public void deduccion() {
        assertDeduced("VAT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("FR", "FR 12 123456789", null));
        assertDeduced("VAT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("FRA", SYNTHETIC_VAT_NUM, null));
        assertDeduced("VAT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("FR", "FR123456789", null));
        assertDeduced("SIREN", TaxIdDeductionSource.FORMAT, TaxIds.deduce("FR", SYNTHETIC_SIREN, null));
        assertDeduced("SIREN", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("FR", "123 456 789", subject(TaxIdSubject.ENTITY)));
        assertDeduced("SPI", TaxIdDeductionSource.FORMAT, TaxIds.deduce("FR", SYNTHETIC_SPI, null));
        assertDeduced("SPI", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("FR", SYNTHETIC_SPI, subject(TaxIdSubject.PERSON)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("FR", "4000000000000", null));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("FR", "1234567890", null));
    }
}
