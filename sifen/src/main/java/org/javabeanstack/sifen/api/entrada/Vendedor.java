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

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.javabeanstack.sifen.Provisional;
import org.javabeanstack.sifen.core.types.TiTipDoc;

/**
 * El vendedor de la autofactura y el lugar de la transacción ({@code gCamAE}) en la entrada neutra (plan JBSENT,
 * Fase 4). En la autofactura el receptor es el propio emisor y lo carga la aplicación con
 * {@code Receptor.contribuyente(...)}; la constancia va con {@code DocumentoAsociado.constancia(...)} (D17).
 *
 * <p>Inmutable y apto para compartir entre hilos; se arma con una fábrica, que fija la naturaleza ({@code iNatVen}: 1 en
 * {@code noContribuyente(...)}, 2 en {@code extranjero(...)}), y su {@link Builder}. La dirección y el número de casa
 * van en dos métodos (D28); sin número de casa la librería escribe 0. Un código desconocido es un valor no admitido
 * ({@link #getValoresNoAdmitidos()}, D26), con la ruta de su ubicación ({@code ubicacion.departamento},
 * {@code ubicacionTransaccion.distrito}).</p>
 *
 * <p>Su {@code toString} muestra solo la naturaleza: ni el nombre, ni el documento, ni la dirección.</p>
 */
@Provisional
public final class Vendedor {
    private final boolean extranjero;
    private final TiTipDoc tipoDocumento;
    private final String numeroDocumento;
    private final String nombre;
    private final String direccion;
    private final Integer numeroCasa;
    private final Ubicacion ubicacion;
    private final String direccionTransaccion;
    private final Ubicacion ubicacionTransaccion;
    private final Map<String, String> noAdmitidos;

    private Vendedor(Builder b) {
        this.extranjero = b.extranjero;
        this.tipoDocumento = b.tipoDocumento;
        this.numeroDocumento = b.numeroDocumento;
        this.nombre = b.nombre;
        this.direccion = b.direccion;
        this.numeroCasa = b.numeroCasa;
        this.ubicacion = b.ubicacion;
        this.direccionTransaccion = b.direccionTransaccion;
        this.ubicacionTransaccion = b.ubicacionTransaccion;
        Map<String, String> todos = new LinkedHashMap<>(b.carga.mapa());
        if (ubicacion != null) {
            Valores.conPrefijo(todos, "ubicacion", ubicacion.getValoresNoAdmitidos());
        }
        if (ubicacionTransaccion != null) {
            Valores.conPrefijo(todos, "ubicacionTransaccion", ubicacionTransaccion.getValoresNoAdmitidos());
        }
        this.noAdmitidos = Valores.mapa(todos);
    }

    /**
     * Empieza un vendedor no contribuyente ({@code iNatVen} = 1).
     *
     * @param tipoDocumento el tipo de documento ({@code iTipIDVen}; en la autofactura, JBS-E-12).
     * @param numero el número de documento ({@code dNumIDVen}; JBS-E-14).
     * @param nombre el nombre ({@code dNomVen}; JBS-E-15).
     * @return el <i>builder</i>.
     */
    public static Builder noContribuyente(TiTipDoc tipoDocumento, String numero, String nombre) {
        Builder b = new Builder(false);
        b.tipoDocumento = b.carga.enumerado("tipoDocumento", tipoDocumento);
        return b.conDocumento(numero, nombre);
    }

    /**
     * Empieza un vendedor no contribuyente con el código del tipo de documento (N2). Un código que no existe es un
     * valor no admitido.
     *
     * @param tipoDocumento el código del tipo de documento ({@code iTipIDVen}).
     * @param numero el número de documento ({@code dNumIDVen}).
     * @param nombre el nombre ({@code dNomVen}).
     * @return el <i>builder</i>.
     */
    public static Builder noContribuyente(Integer tipoDocumento, String numero, String nombre) {
        Builder b = new Builder(false);
        b.tipoDocumento = b.carga.codigo("tipoDocumento", TiTipDoc.values(), tipoDocumento, TiTipDoc::getVal);
        return b.conDocumento(numero, nombre);
    }

    /**
     * Empieza un vendedor extranjero ({@code iNatVen} = 2).
     *
     * @param tipoDocumento el tipo de documento ({@code iTipIDVen}; en la autofactura, JBS-E-12).
     * @param numero el número de documento ({@code dNumIDVen}; JBS-E-14).
     * @param nombre el nombre ({@code dNomVen}; JBS-E-15).
     * @return el <i>builder</i>.
     */
    public static Builder extranjero(TiTipDoc tipoDocumento, String numero, String nombre) {
        Builder b = new Builder(true);
        b.tipoDocumento = b.carga.enumerado("tipoDocumento", tipoDocumento);
        return b.conDocumento(numero, nombre);
    }

    /**
     * Empieza un vendedor extranjero con el código del tipo de documento (N2). Un código que no existe es un valor no
     * admitido.
     *
     * @param tipoDocumento el código del tipo de documento ({@code iTipIDVen}).
     * @param numero el número de documento ({@code dNumIDVen}).
     * @param nombre el nombre ({@code dNomVen}).
     * @return el <i>builder</i>.
     */
    public static Builder extranjero(Integer tipoDocumento, String numero, String nombre) {
        Builder b = new Builder(true);
        b.tipoDocumento = b.carga.codigo("tipoDocumento", TiTipDoc.values(), tipoDocumento, TiTipDoc::getVal);
        return b.conDocumento(numero, nombre);
    }

    /**
     * Devuelve si el vendedor es extranjero ({@code iNatVen} = 2) o no contribuyente ({@code iNatVen} = 1).
     *
     * @return {@code true} si es extranjero.
     */
    public boolean isExtranjero() {
        return extranjero;
    }

    /**
     * Devuelve el tipo de documento ({@code iTipIDVen}).
     *
     * @return el tipo, o {@code null} si no se cargó o no es admitido.
     */
    public TiTipDoc getTipoDocumento() {
        return tipoDocumento;
    }

    /**
     * Devuelve el número de documento ({@code dNumIDVen}).
     *
     * @return el número, o {@code null} si no se cargó.
     */
    public String getNumeroDocumento() {
        return numeroDocumento;
    }

    /**
     * Devuelve el nombre ({@code dNomVen}).
     *
     * @return el nombre, o {@code null} si no se cargó.
     */
    public String getNombre() {
        return nombre;
    }

    /**
     * Devuelve la dirección ({@code dDirVen}).
     *
     * @return la dirección, o {@code null} si no se cargó.
     */
    public String getDireccion() {
        return direccion;
    }

    /**
     * Devuelve el número de casa ({@code dNumCasVen}). Sin número, la librería escribe 0 (D28).
     *
     * @return el número, o {@code null} si no se cargó.
     */
    public Integer getNumeroCasa() {
        return numeroCasa;
    }

    /**
     * Devuelve la ubicación del domicilio del vendedor ({@code cDepVen}, {@code cDisVen}, {@code cCiuVen} y sus
     * descripciones).
     *
     * @return la ubicación, o {@code null} si no se cargó.
     */
    public Ubicacion getUbicacion() {
        return ubicacion;
    }

    /**
     * Devuelve la dirección del lugar de la transacción ({@code dDirProv}).
     *
     * @return la dirección, o {@code null} si no se cargó.
     */
    public String getDireccionTransaccion() {
        return direccionTransaccion;
    }

    /**
     * Devuelve la ubicación del lugar de la transacción ({@code cDepProv}, {@code cDisProv}, {@code cCiuProv} y sus
     * descripciones).
     *
     * @return la ubicación, o {@code null} si no se cargó.
     */
    public Ubicacion getUbicacionTransaccion() {
        return ubicacionTransaccion;
    }

    /**
     * Devuelve los valores no admitidos (D26) del vendedor y de sus dos ubicaciones ({@code tipoDocumento},
     * {@code ubicacion.distrito}, {@code ubicacionTransaccion.departamento}), con el valor original.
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
        if (!(o instanceof Vendedor)) {
            return false;
        }
        Vendedor v = (Vendedor) o;
        return extranjero == v.extranjero && tipoDocumento == v.tipoDocumento
                && Objects.equals(numeroDocumento, v.numeroDocumento) && Objects.equals(nombre, v.nombre)
                && Objects.equals(direccion, v.direccion) && Objects.equals(numeroCasa, v.numeroCasa)
                && Objects.equals(ubicacion, v.ubicacion) && Objects.equals(direccionTransaccion, v.direccionTransaccion)
                && Objects.equals(ubicacionTransaccion, v.ubicacionTransaccion) && noAdmitidos.equals(v.noAdmitidos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(extranjero, tipoDocumento, numeroDocumento, nombre, direccion, numeroCasa, ubicacion,
                direccionTransaccion, ubicacionTransaccion, noAdmitidos);
    }

    @Override
    public String toString() {
        return "Vendedor[" + (extranjero ? "extranjero" : "noContribuyente") + Valores.claves(noAdmitidos) + "]";
    }

    /**
     * <i>Builder</i> de {@link Vendedor}. Cada método devuelve el mismo <i>builder</i>; la última llamada gana y
     * {@code null} es «no cargado». No es seguro entre hilos; cada {@link #build()} da un objeto independiente.
     */
    public static final class Builder {
        private final Carga carga = new Carga();
        private final boolean extranjero;
        private TiTipDoc tipoDocumento;
        private String numeroDocumento;
        private String nombre;
        private String direccion;
        private Integer numeroCasa;
        private Ubicacion ubicacion;
        private String direccionTransaccion;
        private Ubicacion ubicacionTransaccion;

        private Builder(boolean extranjero) {
            this.extranjero = extranjero;
        }

        /** Carga el número de documento y el nombre de la fábrica. */
        private Builder conDocumento(String numero, String nombre) {
            this.numeroDocumento = Valores.texto(numero);
            this.nombre = Valores.texto(nombre);
            return this;
        }

        /**
         * Carga la dirección del vendedor ({@code dDirVen}; en la autofactura, JBS-E-16). El número de casa va aparte
         * (D28).
         *
         * @param direccion la dirección.
         * @return este <i>builder</i>.
         */
        public Builder direccion(String direccion) {
            this.direccion = Valores.texto(direccion);
            return this;
        }

        /**
         * Carga el número de casa ({@code dNumCasVen}). Sin número, la librería escribe 0 (D28).
         *
         * @param numero el número.
         * @return este <i>builder</i>.
         */
        public Builder numeroCasa(Integer numero) {
            this.numeroCasa = carga.entero("numeroCasa", numero);
            return this;
        }

        /**
         * Carga la ubicación del domicilio del vendedor (en la autofactura, JBS-E-18, JBS-E-20, E315).
         *
         * @param ubicacion la ubicación.
         * @return este <i>builder</i>.
         */
        public Builder ubicacion(Ubicacion ubicacion) {
            this.ubicacion = ubicacion;
            return this;
        }

        /**
         * Carga el lugar de la transacción ({@code dDirProv} y {@code cDepProv}, {@code cDisProv}, {@code cCiuProv} con
         * sus descripciones; en la autofactura, JBS-E-21, -22, -24, E322).
         *
         * @param direccion la dirección del lugar de la transacción.
         * @param ubicacion la ubicación del lugar de la transacción.
         * @return este <i>builder</i>.
         */
        public Builder lugarTransaccion(String direccion, Ubicacion ubicacion) {
            this.direccionTransaccion = Valores.texto(direccion);
            this.ubicacionTransaccion = ubicacion;
            return this;
        }

        /**
         * Construye el vendedor. No valida ni lanza por contenido.
         *
         * @return el vendedor.
         */
        public Vendedor build() {
            return new Vendedor(this);
        }
    }
}
