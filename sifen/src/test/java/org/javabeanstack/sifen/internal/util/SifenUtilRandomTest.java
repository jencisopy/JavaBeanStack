/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso
* Email: jorge.enciso.r@gmail.com
*        jenciso@javabeanstack.org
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
package org.javabeanstack.sifen.internal.util;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * {@link SifenUtil#generateRandomNumber()}, el {@code dCodSeg} de un DE nuevo, da nueve dígitos entre
 * {@code 000000001} y {@code 999999998} (plan JBSSIF, Fase 7, §7.3.3, M3-18). Desde 2.3.0 se sortea con
 * {@code SecureRandom}; la forma del número no cambia.
 */
class SifenUtilRandomTest {

    @Test
    void randomNumberHasNineDigitsWithinRange() {
        for (int i = 0; i < 1000; i++) {
            // When
            String n = SifenUtil.generateRandomNumber();

            // Then
            Assertions.assertTrue(n.matches("\\d{9}"), n);
            long valor = Long.parseLong(n);
            Assertions.assertTrue(valor >= 1 && valor <= 999_999_998L, n);
        }
    }
}
