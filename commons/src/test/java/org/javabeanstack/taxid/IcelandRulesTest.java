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
import java.util.Random;
import static org.javabeanstack.taxid.TaxIdTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Kennitala (KT) de Islandia.
 *
 * @author Jorge Enciso
 */
public class IcelandRulesTest {

    private static final int[] WEIGHTS = {3, 2, 7, 6, 5, 4, 3, 2};

    @Test
    @DisplayName("Tipos declarados en orden, sujeto y nivel con verificador no bloqueante (CA2-01)")
    public void tipos() {
        List<TaxIdType> types = TaxIds.getTypes("IS");
        assertEquals(List.of("KT"), types.stream().map(TaxIdType::code).toList());
        assertEquals(TaxIdSubject.ANY, types.get(0).subject());
        assertEquals(TaxIdLevel.STRUCTURE_AND_CHECK_DIGIT, types.get(0).level());
        assertFalse(types.get(0).checkDigitBlocking());
    }

    @Test
    @DisplayName("Verificador correcto, alterado solo advierte y casos límite mod 11 (CA2-03)")
    public void verificador() {
        // Caso general: 3*0+2*1+7*0+6*1+5*3+4*0+3*2+2*1 = 31; 31 mod 11 = 9 -> d9 = 2
        assertChecked("IS", "KT", "0101302129");
        assertChecked("IS", "KT", "010130-2129");
        assertWarning("IS", "KT", "0101302139");
        assertWarning("IS", "KT", "010130-2109");

        // Caso resto 0 -> d9 = 0
        assertChecked("IS", "KT", "0000000009");
        assertChecked("IS", "KT", "000000-0000");
        assertWarning("IS", "KT", "0000000019");

        // Caso resto 1 (11 - 1 = 10): ningún dígito cierra, pero nunca bloquea (solo advierte)
        for (int d9 = 0; d9 <= 9; d9++) {
            assertWarning("IS", "KT", "00000006" + d9 + "0");
        }

        // Barrido sistemático con números sintéticos
        Random random = new Random(2026L);
        for (int i = 0; i < 500; i++) {
            String base = random(random, DIGITS, 8);
            int remainder = sum(base, WEIGHTS) % 11;
            int expected = (11 - remainder) % 11;
            int century = random.nextInt(10);
            for (int d9 = 0; d9 <= 9; d9++) {
                String value = base + d9 + century;
                if (d9 == expected) {
                    assertChecked("IS", "KT", value);
                } else {
                    assertWarning("IS", "KT", value);
                }
            }
        }
    }

    @Test
    @DisplayName("Con y sin guion da la misma forma canónica (CA2-03)")
    public void formas() {
        assertEquals("0101302129", TaxIds.canonical("IS", "KT", "010130-2129"));
        assertEquals(TaxIds.canonical("IS", "KT", "010130-2129"),
                TaxIds.canonical("IS", "KT", "0101302129"));
    }

    @Test
    @DisplayName("Rechaza CHARSET y LENGTH (CA2-02)")
    public void negativos() {
        assertRejected(TaxIdCause.CHARSET, "IS", "KT", "010130-212A");
        assertRejected(TaxIdCause.CHARSET, "IS", "KT", "010130212\uff19");
        assertRejected(TaxIdCause.LENGTH, "IS", "KT", "010130-212");
        assertRejected(TaxIdCause.LENGTH, "IS", "KT", "010130-21290");
        assertRejected(TaxIdCause.LENGTH, "IS", "KT", "-");
    }

    @Test
    @DisplayName("Deducción: tipo único por formato, incluso si el verificador no coincide")
    public void deduccion() {
        assertDeduced("KT", TaxIdDeductionSource.FORMAT, TaxIds.deduce("IS", "010130-2129", null));
        assertDeduced("KT", TaxIdDeductionSource.FORMAT,
                TaxIds.deduce("ISL", "0101302139", subject(TaxIdSubject.ENTITY)));
        assertDeduced(null, TaxIdDeductionSource.NONE, TaxIds.deduce("IS", "010130212", null));
    }
}
