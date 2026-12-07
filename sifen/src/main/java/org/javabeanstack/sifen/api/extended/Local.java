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
package org.javabeanstack.sifen.api.extended;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.javabeanstack.sifen.Provisional;

/**
 * Un local del transporte en la entrada neutra: el de salida de la mercadería ({@code gCamSal})
 * o uno de entrega ({@code gCamEnt}). El mismo tipo sirve para los dos: va a un grupo o al otro según entre por
 * {@code Transporte.Builder.salida(...)} o por {@code Transporte.Builder.entrega(...)} (S9).
 *
 * <p>Inmutable y apto para compartir entre hilos; se arma con {@link #create(String, Ubicacion)} y su {@link Builder}.
 * La dirección y el número de casa van en dos métodos, como en el emisor, el receptor y el vendedor (D28); sin número
 * de casa la librería escribe 0. El número de casa del local va a un {@code short} del modelo: uno mayor que 32767 no
 * cabe y es un valor no admitido ({@link #getValoresNoAdmitidos()}, D26, D39, I1-01).</p>
 *
 * <p>Su {@code toString} muestra el departamento y la ciudad, sin la dirección ni el teléfono.</p>
 */
@Provisional
public final class Local {
    private final String direccion;
    private final Integer numeroCasa;
    private final String complementoDireccion1;
    private final String complementoDireccion2;
    private final Ubicacion ubicacion;
    private final String telefono;
    private final Map<String, String> noAdmitidos;

    private Local(Builder b) {
        this.direccion = b.direccion;
        this.numeroCasa = b.numeroCasa;
        this.complementoDireccion1 = b.complementoDireccion1;
        this.complementoDireccion2 = b.complementoDireccion2;
        this.ubicacion = b.ubicacion;
        this.telefono = b.telefono;
        Map<String, String> todos = new LinkedHashMap<>(b.carga.mapa());
        if (ubicacion != null) {
            Valores.conPrefijo(todos, "ubicacion", ubicacion.getValoresNoAdmitidos());
        }
        this.noAdmitidos = Valores.mapa(todos);
    }

    /**
     * Copia del local con otro teléfono, para el gestor de eventos (diseño, «Orden dentro de {@code build()}», paso
     * 4). Lo demás pasa tal cual, con sus valores no admitidos (el teléfono es un texto, que nunca es un valor no
     * admitido).
     */
    private Local(Local o, String telefono) {
        this.direccion = o.direccion;
        this.numeroCasa = o.numeroCasa;
        this.complementoDireccion1 = o.complementoDireccion1;
        this.complementoDireccion2 = o.complementoDireccion2;
        this.ubicacion = o.ubicacion;
        this.telefono = telefono;
        this.noAdmitidos = o.noAdmitidos;
    }

    /** Copia con otro teléfono (gestor de eventos). */
    Local conTelefono(String valor) {
        return new Local(this, valor);
    }

    /**
     * Empieza un local.
     *
     * @param direccion la dirección ({@code dDirLocSal} o {@code dDirLocEnt}; obligatoria, JBS-E-152 o JBS-E-162).
     * @param ubicacion el departamento, el distrito y la ciudad ({@code cDep*}, {@code cDis*}, {@code cCiu*} y sus
     *        descripciones; obligatorios el departamento y la ciudad, JBS-E-156, -159, -160 o JBS-E-166, -169, -170).
     * @return el <i>builder</i>.
     */
    public static Builder create(String direccion, Ubicacion ubicacion) {
        Builder b = new Builder();
        b.direccion = Valores.texto(direccion);
        b.ubicacion = ubicacion;
        return b;
    }

    /**
     * Devuelve la dirección ({@code dDirLocSal} o {@code dDirLocEnt}).
     *
     * @return la dirección, o {@code null} si no se cargó.
     */
    public String getDireccion() {
        return direccion;
    }

    /**
     * Devuelve el número de casa ({@code dNumCasSal} o {@code dNumCasEnt}). Sin número, la librería escribe 0 (D28).
     *
     * @return el número, o {@code null} si no se cargó o no es admitido.
     */
    public Integer getNumeroCasa() {
        return numeroCasa;
    }

    /**
     * Devuelve el primer complemento de la dirección ({@code dComp1Sal} o {@code dComp1Ent}).
     *
     * @return el complemento, o {@code null} si no se cargó.
     */
    public String getComplementoDireccion1() {
        return complementoDireccion1;
    }

    /**
     * Devuelve el segundo complemento de la dirección ({@code dComp2Sal} o {@code dComp2Ent}).
     *
     * @return el complemento, o {@code null} si no se cargó.
     */
    public String getComplementoDireccion2() {
        return complementoDireccion2;
    }

    /**
     * Devuelve la ubicación del local.
     *
     * @return la ubicación, o {@code null} si no se cargó.
     */
    public Ubicacion getUbicacion() {
        return ubicacion;
    }

    /**
     * Devuelve el teléfono ({@code dTelSal} o {@code dTelEnt}).
     *
     * @return el teléfono, o {@code null} si no se cargó.
     */
    public String getTelefono() {
        return telefono;
    }

    /**
     * Devuelve los valores no admitidos (D26) del local y de su ubicación ({@code numeroCasa},
     * {@code ubicacion.distrito}), con el valor original.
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
        if (!(o instanceof Local)) {
            return false;
        }
        Local l = (Local) o;
        return Objects.equals(direccion, l.direccion) && Objects.equals(numeroCasa, l.numeroCasa)
                && Objects.equals(complementoDireccion1, l.complementoDireccion1)
                && Objects.equals(complementoDireccion2, l.complementoDireccion2) && Objects.equals(ubicacion, l.ubicacion)
                && Objects.equals(telefono, l.telefono) && noAdmitidos.equals(l.noAdmitidos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(direccion, numeroCasa, complementoDireccion1, complementoDireccion2, ubicacion, telefono,
                noAdmitidos);
    }

    @Override
    public String toString() {
        return "Local[departamento=" + (ubicacion == null ? null : Valores.nombre(ubicacion.getDepartamento()))
                + ", ciudad=" + (ubicacion == null ? null : ubicacion.getCiudad())
                + Valores.claves(noAdmitidos) + "]";
    }

    /**
     * <i>Builder</i> de {@link Local}. Cada método devuelve el mismo <i>builder</i>; la última llamada gana y
     * {@code null} es «no cargado». No es seguro entre hilos; cada {@link #build()} da un objeto independiente.
     */
    public static final class Builder {
        private final Carga carga = new Carga();
        private String direccion;
        private Integer numeroCasa;
        private String complementoDireccion1;
        private String complementoDireccion2;
        private Ubicacion ubicacion;
        private String telefono;

        private Builder() {
        }

        /**
         * Carga el número de casa ({@code dNumCasSal} o {@code dNumCasEnt}). Sin número, la librería escribe 0 (D28).
         *
         * @param numero el número; uno que no cabe en un {@code short} (mayor que 32767) es un valor no admitido
         *        (D39, I1-01).
         * @return este <i>builder</i>.
         */
        public Builder numeroCasa(Integer numero) {
            this.numeroCasa = carga.corto("numeroCasa", numero);
            return this;
        }

        /**
         * Carga los complementos de la dirección ({@code dComp1Sal}/{@code dComp2Sal} o {@code dComp1Ent}/{@code dComp2Ent}).
         *
         * @param uno el primer complemento.
         * @param dos el segundo complemento.
         * @return este <i>builder</i>.
         */
        public Builder complementoDireccion(String uno, String dos) {
            this.complementoDireccion1 = Valores.texto(uno);
            this.complementoDireccion2 = Valores.texto(dos);
            return this;
        }

        /**
         * Carga el teléfono ({@code dTelSal} o {@code dTelEnt}).
         *
         * @param telefono el teléfono.
         * @return este <i>builder</i>.
         */
        public Builder telefono(String telefono) {
            this.telefono = Valores.texto(telefono);
            return this;
        }

        /**
         * Construye el local. No valida ni lanza por contenido.
         *
         * @return el local.
         */
        public Local build() {
            return new Local(this);
        }
    }
}
