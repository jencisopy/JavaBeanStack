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
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Ninguna regla lanza excepción por el contenido del valor.
 *
 * @author Jorge Enciso
 */
public class TaxIdsMalformedInputTest {

    private static final List<String> COUNTRIES = List.of("CL", "UY", "BO", "PE", "CN", "US");
    /** Alterna juegos amplios con otros casi válidos, para llegar al verificador y a la máscara. */
    private static final List<String> SYMBOLS = List.of("0123456789", "0123456789Kk-", "09AHKZ-. ",
            "0Kk-./ \t\n\u0000\u0131\u017f\u0660\uff11\ud83d\u00d1\u212a");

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
                }
            }
        }
    }
}
