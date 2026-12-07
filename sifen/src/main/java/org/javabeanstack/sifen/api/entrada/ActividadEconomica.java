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
package org.javabeanstack.sifen.api.entrada;

import java.util.Objects;
import org.javabeanstack.sifen.Provisional;

/**
 * Actividad económica del emisor ({@code gActEco}) en la entrada neutra (plan JBSENT): código y descripción. El
 * emisor lleva de 1 a 9 (JBS-D-31).
 *
 * <p>Inmutable y apta para compartir entre hilos; se crea con {@link #create(String, String)}. Los textos se
 * normalizan con {@code trim()} y un texto vacío es «no cargado» (N4).</p>
 */
@Provisional
public final class ActividadEconomica {
    private final String codigo;
    private final String descripcion;

    private ActividadEconomica(String codigo, String descripcion) {
        this.codigo = Valores.texto(codigo);
        this.descripcion = Valores.texto(descripcion);
    }

    /**
     * Crea una actividad económica.
     *
     * @param codigo el código de la actividad ({@code cActEco}; obligatorio, JBS-D-32).
     * @param descripcion la descripción ({@code dDesActEco}; obligatoria, JBS-D-33).
     * @return la actividad.
     */
    public static ActividadEconomica create(String codigo, String descripcion) {
        return new ActividadEconomica(codigo, descripcion);
    }

    /**
     * Devuelve el código de la actividad ({@code cActEco}).
     *
     * @return el código, o {@code null} si no se cargó.
     */
    public String getCodigo() {
        return codigo;
    }

    /**
     * Devuelve la descripción de la actividad ({@code dDesActEco}).
     *
     * @return la descripción, o {@code null} si no se cargó.
     */
    public String getDescripcion() {
        return descripcion;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ActividadEconomica)) {
            return false;
        }
        ActividadEconomica a = (ActividadEconomica) o;
        return Objects.equals(codigo, a.codigo) && Objects.equals(descripcion, a.descripcion);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigo, descripcion);
    }

    @Override
    public String toString() {
        return "ActividadEconomica[codigo=" + codigo + ", descripcion=" + descripcion + "]";
    }
}
