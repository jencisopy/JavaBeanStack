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

/**
 * Un vehículo del transporte ({@code gVehTras}) en la entrada neutra (plan JBSENT, Fase 4): tipo, marca, matrícula o
 * número de identificación (chasis), datos adicionales y, en el transporte aéreo, el número de vuelo.
 *
 * <p>Inmutable y apto para compartir entre hilos; se arma con {@link #create(String, String)} y su {@link Builder}.
 * Valor por omisión que pone {@code build()} y devuelve {@link #getTipoIdentificacion()} (D40, «Valores que fija cada
 * fábrica»): el tipo de identificación ({@code dTipIdenVeh}) es 2 si el vehículo tiene matrícula; si no, 1 si tiene
 * número de identificación; sin ninguno de los dos queda sin cargar. Con {@code tipoIdentificacion(...)} va lo
 * cargado; uno que no cabe en el modelo ({@code short}) es un valor no admitido y no recibe el valor por omisión
 * (E1-23).</p>
 *
 * <p>Su {@code toString} muestra el tipo y la marca, sin la matrícula ni la identificación.</p>
 */
@Provisional
public final class Vehiculo {
    /** Tipo de identificación con número de identificación (chasis). */
    private static final int IDENTIFICACION = 1;
    /** Tipo de identificación con matrícula. */
    private static final int MATRICULA = 2;

    private final String tipo;
    private final String marca;
    private final String matricula;
    private final String identificacion;
    private final Integer tipoIdentificacion;
    private final String datosAdicionales;
    private final String numeroVuelo;
    private final Map<String, String> noAdmitidos;

    private Vehiculo(Builder b) {
        this.tipo = b.tipo;
        this.marca = b.marca;
        this.matricula = b.matricula;
        this.identificacion = b.identificacion;
        this.tipoIdentificacion = b.tipoIdentificacion == null && !b.carga.esNoAdmitido("tipoIdentificacion")
                ? deducido(b.matricula, b.identificacion) : b.tipoIdentificacion;
        this.datosAdicionales = b.datosAdicionales;
        this.numeroVuelo = b.numeroVuelo;
        this.noAdmitidos = b.carga.mapa();
    }

    /** El tipo de identificación por omisión: 2 con matrícula; si no, 1 con identificación; si no, ninguno (D40). */
    private static Integer deducido(String matricula, String identificacion) {
        if (matricula != null) {
            return MATRICULA;
        }
        return identificacion != null ? Integer.valueOf(IDENTIFICACION) : null;
    }

    /**
     * Empieza un vehículo.
     *
     * @param tipo el tipo de vehículo ({@code dTiVehTras}; obligatorio, JBS-E-173): «CAMION», «FURGON».
     * @param marca la marca ({@code dMarVeh}; obligatoria, JBS-E-174).
     * @return el <i>builder</i>.
     */
    public static Builder create(String tipo, String marca) {
        Builder b = new Builder();
        b.tipo = Valores.texto(tipo);
        b.marca = Valores.texto(marca);
        return b;
    }

    /**
     * Devuelve el tipo de vehículo ({@code dTiVehTras}).
     *
     * @return el tipo, o {@code null} si no se cargó.
     */
    public String getTipo() {
        return tipo;
    }

    /**
     * Devuelve la marca ({@code dMarVeh}).
     *
     * @return la marca, o {@code null} si no se cargó.
     */
    public String getMarca() {
        return marca;
    }

    /**
     * Devuelve la matrícula ({@code dNroMatVeh}).
     *
     * @return la matrícula, o {@code null} si no se cargó.
     */
    public String getMatricula() {
        return matricula;
    }

    /**
     * Devuelve el número de identificación del vehículo ({@code dNroIDVeh}): el número de chasis.
     *
     * @return el número, o {@code null} si no se cargó.
     */
    public String getIdentificacion() {
        return identificacion;
    }

    /**
     * Devuelve el tipo de identificación ({@code dTipIdenVeh}): el cargado o el deducido por {@code build()}, 2 con
     * matrícula y si no 1 con identificación (D40).
     *
     * @return el tipo, o {@code null} si no hay matrícula ni identificación o si se cargó uno no admitido.
     */
    public Integer getTipoIdentificacion() {
        return tipoIdentificacion;
    }

    /**
     * Devuelve los datos adicionales del vehículo ({@code dAdicVeh}).
     *
     * @return los datos, o {@code null} si no se cargaron.
     */
    public String getDatosAdicionales() {
        return datosAdicionales;
    }

    /**
     * Devuelve el número de vuelo ({@code dNroVuelo}; en el transporte aéreo, E966).
     *
     * @return el número, o {@code null} si no se cargó.
     */
    public String getNumeroVuelo() {
        return numeroVuelo;
    }

    /**
     * Devuelve los valores no admitidos (D26): el nombre del dato ({@code tipoIdentificacion}) y el valor original.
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
        if (!(o instanceof Vehiculo)) {
            return false;
        }
        Vehiculo v = (Vehiculo) o;
        return Objects.equals(tipo, v.tipo) && Objects.equals(marca, v.marca) && Objects.equals(matricula, v.matricula)
                && Objects.equals(identificacion, v.identificacion)
                && Objects.equals(tipoIdentificacion, v.tipoIdentificacion)
                && Objects.equals(datosAdicionales, v.datosAdicionales) && Objects.equals(numeroVuelo, v.numeroVuelo)
                && noAdmitidos.equals(v.noAdmitidos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tipo, marca, matricula, identificacion, tipoIdentificacion, datosAdicionales, numeroVuelo,
                noAdmitidos);
    }

    @Override
    public String toString() {
        return "Vehiculo[tipo=" + tipo + ", marca=" + marca + Valores.claves(noAdmitidos) + "]";
    }

    /**
     * <i>Builder</i> de {@link Vehiculo}. Cada método devuelve el mismo <i>builder</i>; la última llamada gana y
     * {@code null} es «no cargado». No es seguro entre hilos; cada {@link #build()} da un objeto independiente.
     */
    public static final class Builder {
        private final Carga carga = new Carga();
        private String tipo;
        private String marca;
        private String matricula;
        private String identificacion;
        private Integer tipoIdentificacion;
        private String datosAdicionales;
        private String numeroVuelo;

        private Builder() {
        }

        /**
         * Carga la matrícula ({@code dNroMatVeh}; con el tipo de identificación 2, E965). Sin
         * {@code tipoIdentificacion(...)}, el tipo pasa a ser 2 (D40).
         *
         * @param matricula la matrícula.
         * @return este <i>builder</i>.
         */
        public Builder matricula(String matricula) {
            this.matricula = Valores.texto(matricula);
            return this;
        }

        /**
         * Carga el número de identificación del vehículo ({@code dNroIDVeh}; con el tipo de identificación 1, E963): el
         * número de chasis. Sin matrícula ni {@code tipoIdentificacion(...)}, el tipo pasa a ser 1 (D40).
         *
         * @param identificacion el número.
         * @return este <i>builder</i>.
         */
        public Builder identificacion(String identificacion) {
            this.identificacion = Valores.texto(identificacion);
            return this;
        }

        /**
         * Carga el tipo de identificación ({@code dTipIdenVeh}; JBS-E-175): 1 con número de identificación, 2 con
         * matrícula. Sin cargar, lo deduce {@link #build()} (D40).
         *
         * @param tipo el tipo; uno que no cabe en un {@code short} es un valor no admitido.
         * @return este <i>builder</i>.
         */
        public Builder tipoIdentificacion(Integer tipo) {
            this.tipoIdentificacion = carga.corto("tipoIdentificacion", tipo);
            return this;
        }

        /**
         * Carga los datos adicionales del vehículo ({@code dAdicVeh}).
         *
         * @param datos los datos.
         * @return este <i>builder</i>.
         */
        public Builder datosAdicionales(String datos) {
            this.datosAdicionales = Valores.texto(datos);
            return this;
        }

        /**
         * Carga el número de vuelo ({@code dNroVuelo}; en el transporte aéreo, E966).
         *
         * @param numero el número.
         * @return este <i>builder</i>.
         */
        public Builder numeroVuelo(String numero) {
            this.numeroVuelo = Valores.texto(numero);
            return this;
        }

        /**
         * Construye el vehículo, con el tipo de identificación deducido si no se cargó (D40). No valida ni lanza por
         * contenido.
         *
         * @return el vehículo.
         */
        public Vehiculo build() {
            return new Vehiculo(this);
        }
    }
}
