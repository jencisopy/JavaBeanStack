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
import static org.javabeanstack.taxid.TaxIdTestSupport.random;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Ninguna regla lanza excepción por el contenido del valor.
 *
 * @author Jorge Enciso
 */
public class TaxIdsMalformedInputTest {

    private static final List<String> COUNTRIES = List.of("CL", "UY", "BO", "PE", "CN", "US",
            "CO", "EC", "MX", "CR");
    /** Alterna juegos amplios con otros casi válidos, para llegar al verificador y a la máscara. */
    private static final List<String> SYMBOLS = List.of("0123456789", "0123456789Kk-", "09AHKZ-. ",
            "0Kk-./ \t\n\u0000\u0131\u017f\u0660\uff11\ud83d\u00d1\u212a");
    private static final String RFC_SYMBOLS = "0123456789ABCXYZabcxyz\u00d1\u00f1& -.\u0660\uff11\u0131";

    private static TaxIdHints hints(TaxIdType type, TaxIdSubject subject) {
        return new TaxIdHints(type.code(), subject, true, type.code());
    }

    @Test
    @DisplayName("Valores al azar de 0 a 25 caracteres en todos los tipos de cada país")
    public void sinExcepciones() {
        Random random = new Random(15L);
        for (String country : COUNTRIES) {
            assertFalse(TaxIds.getTypes(country).isEmpty(), country);
            for (TaxIdType type : TaxIds.getTypes(country)) {
                for (int i = 0; i < 10400; i++) {
                    String value = random(random, SYMBOLS.get(i % 4), i / 4 % 26);
                    assertNotNull(TaxIds.validate(country, type.code(), value));
                    assertNotNull(TaxIds.canonical(country, type.code(), value));
                    assertNotNull(TaxIds.deduce(country, value, null));
                    assertNotNull(TaxIds.deduce(country, value, hints(type, TaxIdSubject.PERSON)));
                    assertNotNull(TaxIds.deduce(country, value, hints(type, TaxIdSubject.ENTITY)));
                    assertNotNull(TaxIds.deduce(country, value, hints(type, null)));
                }
            }
        }
    }

    @Test
    @DisplayName("RFC con un carácter cambiado, quitado o repetido")
    public void rfcCasiValido() {
        Random random = new Random(24L);
        TaxIdType rfc = TaxIds.getTypes("MX").get(0);
        int valid = 0;
        for (int i = 0; i < 20000; i++) {
            StringBuilder value = new StringBuilder(i % 2 == 0 ? "ABC010203AB9" : "\u00d1&CD010203AB8");
            int position = random.nextInt(value.length());
            switch (i / 2 % 3) {
                case 0 -> value.setCharAt(position, random(random, RFC_SYMBOLS, 1).charAt(0));
                case 1 -> value.deleteCharAt(position);
                default -> value.insert(position, value.charAt(position));
            }
            if (TaxIds.validate("MX", "RFC", value.toString()).status() == TaxIdStatus.VALID) {
                valid++;
            }
            assertNotNull(TaxIds.deduce("MX", value.toString(), hints(rfc, TaxIdSubject.PERSON)));
        }
        assertTrue(valid > 1000, "Casi ninguno llega al verificador: " + valid);
    }
}
