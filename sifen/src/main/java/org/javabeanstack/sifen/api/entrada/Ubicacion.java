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

import java.util.Map;
import java.util.Objects;
import org.javabeanstack.sifen.Provisional;
import org.javabeanstack.sifen.core.types.TDepartamento;

/**
 * Departamento, distrito y ciudad de un domicilio de la entrada neutra (plan JBSENT): del emisor, del receptor, de los
 * locales del transporte y del vendedor y el lugar de la transacción de la autofactura. Las descripciones del distrito y de la ciudad las da la aplicación (la
 * librería no tiene la tabla de la DNIT); la del departamento la deriva la librería del código al convertir.
 *
 * <p>Inmutable y apta para compartir entre hilos; se crea con {@code create(...)}. Un código de departamento que no
 * existe o un distrito que no cabe en el modelo ({@code short}) no lanzan: el getter devuelve {@code null} y el valor
 * original queda en {@link #getValoresNoAdmitidos()} (D26), que la validación informa como error.</p>
 *
 * <p>Un {@code null} literal en el departamento no compila, por ambigüedad entre las dos firmas: se pasa una
 * variable tipada.</p>
 */
@Provisional
public final class Ubicacion {
    private final TDepartamento departamento;
    private final Integer distrito;
    private final String descripcionDistrito;
    private final Integer ciudad;
    private final String descripcionCiudad;
    private final Map<String, String> noAdmitidos;

    private Ubicacion(TDepartamento departamento, Integer distrito, String descripcionDistrito, Integer ciudad,
            String descripcionCiudad, Carga carga) {
        this.departamento = departamento;
        this.distrito = carga.corto("distrito", distrito);
        this.descripcionDistrito = Valores.texto(descripcionDistrito);
        this.ciudad = carga.entero("ciudad", ciudad);
        this.descripcionCiudad = Valores.texto(descripcionCiudad);
        this.noAdmitidos = carga.mapa();
    }

    /**
     * Crea una ubicación sin distrito.
     *
     * @param departamento el departamento ({@code cDep*}).
     * @param ciudad el código de la ciudad ({@code cCiu*}).
     * @param descripcionCiudad la descripción de la ciudad ({@code dDesCiu*}).
     * @return la ubicación.
     */
    public static Ubicacion create(TDepartamento departamento, Integer ciudad, String descripcionCiudad) {
        return create(departamento, null, null, ciudad, descripcionCiudad);
    }

    /**
     * Crea una ubicación sin distrito, con el código del departamento (N2).
     *
     * @param departamento el código del departamento ({@code cDep*}); uno que no existe es un valor no admitido.
     * @param ciudad el código de la ciudad ({@code cCiu*}).
     * @param descripcionCiudad la descripción de la ciudad ({@code dDesCiu*}).
     * @return la ubicación.
     */
    public static Ubicacion create(Integer departamento, Integer ciudad, String descripcionCiudad) {
        return create(departamento, null, null, ciudad, descripcionCiudad);
    }

    /**
     * Crea una ubicación con distrito.
     *
     * @param departamento el departamento ({@code cDep*}).
     * @param distrito el código del distrito ({@code cDis*}); uno que no cabe en un {@code short} es un valor no
     *        admitido.
     * @param descripcionDistrito la descripción del distrito ({@code dDesDis*}).
     * @param ciudad el código de la ciudad ({@code cCiu*}).
     * @param descripcionCiudad la descripción de la ciudad ({@code dDesCiu*}).
     * @return la ubicación.
     */
    public static Ubicacion create(TDepartamento departamento, Integer distrito, String descripcionDistrito,
            Integer ciudad, String descripcionCiudad) {
        Carga carga = new Carga();
        return new Ubicacion(carga.enumerado("departamento", departamento), distrito, descripcionDistrito, ciudad,
                descripcionCiudad, carga);
    }

    /**
     * Crea una ubicación con distrito, con el código del departamento (N2).
     *
     * @param departamento el código del departamento ({@code cDep*}); uno que no existe es un valor no admitido.
     * @param distrito el código del distrito ({@code cDis*}); uno que no cabe en un {@code short} es un valor no
     *        admitido.
     * @param descripcionDistrito la descripción del distrito ({@code dDesDis*}).
     * @param ciudad el código de la ciudad ({@code cCiu*}).
     * @param descripcionCiudad la descripción de la ciudad ({@code dDesCiu*}).
     * @return la ubicación.
     */
    public static Ubicacion create(Integer departamento, Integer distrito, String descripcionDistrito,
            Integer ciudad, String descripcionCiudad) {
        Carga carga = new Carga();
        TDepartamento d = carga.codigo("departamento", TDepartamento.values(), departamento, TDepartamento::getVal);
        return new Ubicacion(d, distrito, descripcionDistrito, ciudad, descripcionCiudad, carga);
    }

    /**
     * Devuelve el departamento ({@code cDep*}).
     *
     * @return el departamento, o {@code null} si no se cargó o no es admitido.
     */
    public TDepartamento getDepartamento() {
        return departamento;
    }

    /**
     * Devuelve el código del distrito ({@code cDis*}).
     *
     * @return el distrito, o {@code null} si no se cargó o no es admitido.
     */
    public Integer getDistrito() {
        return distrito;
    }

    /**
     * Devuelve la descripción del distrito ({@code dDesDis*}).
     *
     * @return la descripción, o {@code null} si no se cargó.
     */
    public String getDescripcionDistrito() {
        return descripcionDistrito;
    }

    /**
     * Devuelve el código de la ciudad ({@code cCiu*}).
     *
     * @return la ciudad, o {@code null} si no se cargó.
     */
    public Integer getCiudad() {
        return ciudad;
    }

    /**
     * Devuelve la descripción de la ciudad ({@code dDesCiu*}).
     *
     * @return la descripción, o {@code null} si no se cargó.
     */
    public String getDescripcionCiudad() {
        return descripcionCiudad;
    }

    /**
     * Devuelve los valores no admitidos (D26): el nombre del dato ({@code departamento}, {@code distrito}) y el valor
     * original.
     *
     * @return un mapa inmodificable, en orden de carga; vacío si no hay ninguno.
     */
    public Map<String, String> getValoresNoAdmitidos() {
        return noAdmitidos;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Ubicacion)) {
            return false;
        }
        Ubicacion u = (Ubicacion) o;
        return departamento == u.departamento && Objects.equals(distrito, u.distrito)
                && Objects.equals(descripcionDistrito, u.descripcionDistrito) && Objects.equals(ciudad, u.ciudad)
                && Objects.equals(descripcionCiudad, u.descripcionCiudad) && noAdmitidos.equals(u.noAdmitidos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(departamento, distrito, descripcionDistrito, ciudad, descripcionCiudad, noAdmitidos);
    }

    @Override
    public String toString() {
        return "Ubicacion[departamento=" + Valores.nombre(departamento) + ", distrito=" + distrito + ", descripcionDistrito="
                + descripcionDistrito + ", ciudad=" + ciudad + ", descripcionCiudad=" + descripcionCiudad
                + Valores.claves(noAdmitidos) + "]";
    }
}
