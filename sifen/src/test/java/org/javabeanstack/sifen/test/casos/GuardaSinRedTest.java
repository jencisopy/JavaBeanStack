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
package org.javabeanstack.sifen.test.casos;

import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/** La guarda «sin red» de la suite se dispara (plan MKSIF, M8-105). */
public class GuardaSinRedTest {

    /** El caso que la motivó: {@code checkConnection} con la URL de fábrica, y una prueba que tolera la falla. */
    @Test
    public void laUrlDeFabricaHaceFallarLaPrueba() throws Exception {
        ResolverDePrueba.bloquear(true); // aunque la extensión no esté registrada, esta prueba no sale a la red
        try (ISifenClient c = SifenClient.create(FixturesSifen.configuracionConValidacion())) {
            for (int i = 0; i < 2; i++) { // dos veces: la segunda no puede salir de la caché de nombres
                Assertions.assertFalse(c.checkConnection().isOk());
                AssertionError e = Assertions.assertThrows(AssertionError.class, GuardaSinRed::verificar);
                Assertions.assertTrue(e.getMessage().contains("sifen-test.set.gov.py"), e.getMessage());
            }
        }
        GuardaSinRed.verificar(); // ya se informó: no le falla a la prueba siguiente
    }

    /** Lo local y los nombres de prueba no la disparan. */
    @Test
    public void loLocalNoLaDispara() throws Exception {
        Assertions.assertTrue(java.net.InetAddress.getByName("localhost").isLoopbackAddress());
        Assertions.assertThrows(java.net.UnknownHostException.class, () -> java.net.InetAddress.getByName("algo.invalid"));
        GuardaSinRed.verificar();
    }
}
