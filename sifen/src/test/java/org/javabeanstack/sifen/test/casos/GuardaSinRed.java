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

import java.util.Set;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.extension.AfterAllCallback;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * Guarda «sin red» de la suite (plan MKSIF, M8-105): hace fallar a toda prueba que no sea {@code sifen-live} y que
 * intente llegar por nombre a otra máquina, aunque la prueba tolere la falla de conexión. El nombre lo rechaza {@link
 * ResolverDePrueba}, así que tampoco sale nada. Se aplica sola a todas las clases: está registrada en {@code
 * META-INF/services} y la detección automática se activa en {@code junit-platform.properties}.
 */
public class GuardaSinRed implements BeforeAllCallback, BeforeEachCallback, AfterEachCallback, AfterAllCallback {
    private static final String EN_VIVO = "sifen-live";

    @Override
    public void beforeAll(ExtensionContext context) {
        ResolverDePrueba.bloquear(!context.getTags().contains(EN_VIVO));
    }

    @Override
    public void beforeEach(ExtensionContext context) {
        ResolverDePrueba.bloquear(!context.getTags().contains(EN_VIVO));
    }

    @Override
    public void afterEach(ExtensionContext context) {
        verificar();
    }

    @Override
    public void afterAll(ExtensionContext context) {
        verificar();
    }

    static void verificar() {
        Set<String> intentos = ResolverDePrueba.tomarIntentos();
        Assertions.assertTrue(intentos.isEmpty(), () -> "La prueba intentó salir a la red: " + intentos
                + ". Use el simulador, 127.0.0.1 o un nombre " + ResolverDePrueba.SUFIJO);
    }
}
