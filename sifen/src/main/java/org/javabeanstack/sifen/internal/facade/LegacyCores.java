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
package org.javabeanstack.sifen.internal.facade;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;
import org.javabeanstack.sifen.core.SifenConfig;

/**
 * Los motores de la fachada heredada {@code Sifen}, uno por objeto {@link SifenConfig} (plan JBSSIF, Fase 7, §7.2.7;
 * D61). Desde §7.2.7 reemplaza al mapa de conexiones por configuración que tenía la fachada heredada.
 *
 * <p>Mapa débil por identidad: la clave es la {@code SifenConfig} y su igualdad es la de {@code Object}
 * ({@code SifenConfig} no redefine {@code equals}). El valor es un {@link ClientCore} heredado, con su conexión
 * propia, que <b>no guarda la configuración</b>: la recibe en cada llamada. Dos objetos de configuración distintos
 * nunca comparten contexto TLS (E3-31). Así la entrada se libera cuando la aplicación suelta la configuración.
 * Sin configuración no hay motor guardado: la validación corta antes, y {@link #of(SifenConfig)} con {@code null}
 * devuelve uno nuevo, sin guardarlo.</p>
 *
 * <p>Es uno de los estáticos de la fachada heredada que D61 enumera (CA7-04).</p>
 */
public final class LegacyCores {
    private static final Map<SifenConfig, ClientCore> BY_CONFIG = Collections.synchronizedMap(new WeakHashMap<>());

    private LegacyCores() {
    }

    /**
     * El motor de este objeto de configuración, creado si hace falta.
     *
     * @param config configuración.
     * @return el motor heredado de esa configuración.
     */
    public static ClientCore of(SifenConfig config) {
        if (config == null) {
            return ClientCore.legacy();
        }
        return BY_CONFIG.computeIfAbsent(config, k -> ClientCore.legacy());
    }

    /**
     * Suelta el motor de este objeto de configuración y lo cierra ({@link ClientCore#close(SifenConfig)}): cierra su
     * conexión y suelta y vacía el almacén de validar y firmar de esa configuración. No hace nada si no había motor.
     *
     * @param config configuración.
     */
    public static void release(SifenConfig config) {
        if (config == null) {
            return;
        }
        ClientCore core = BY_CONFIG.remove(config);
        if (core != null) {
            core.close(config);
        }
    }
}
