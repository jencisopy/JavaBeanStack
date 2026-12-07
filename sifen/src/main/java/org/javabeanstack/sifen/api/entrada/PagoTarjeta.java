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
import org.javabeanstack.sifen.core.types.TiDenTarj;
import org.javabeanstack.sifen.core.types.TiForProPa;

/**
 * Datos de la tarjeta de un pago ({@code gPagTarCD}) en la entrada neutra (plan JBSENT): denominación, forma de
 * procesamiento, procesadora, código de autorización, titular y últimos dígitos. Va en un {@link Pago} de tipo
 * tarjeta de crédito o de débito ({@code Pago.Builder.tarjeta(...)}, E620).
 *
 * <p>Inmutable y apta para compartir entre hilos; se arma con {@code create(...)} y su {@link Builder}. El DV de la
 * procesadora, si no se carga, lo calcula {@code build()} sobre su RUC y {@link #getDvProcesadora()} lo devuelve
 * (D29, D40). Un código desconocido o un número que no cabe en el modelo es un valor no admitido
 * ({@link #getValoresNoAdmitidos()}, D26). Su {@code toString} muestra solo la denominación.</p>
 */
@Provisional
public final class PagoTarjeta {
    private final TiDenTarj denominacion;
    private final String descripcionDenominacion;
    private final TiForProPa formaProcesamiento;
    private final String razonSocialProcesadora;
    private final String rucProcesadora;
    private final Integer dvProcesadora;
    private final Long codigoAutorizacion;
    private final String titular;
    private final Integer ultimosDigitos;
    private final Map<String, String> noAdmitidos;

    private PagoTarjeta(Builder b) {
        this.denominacion = b.denominacion;
        this.descripcionDenominacion = b.descripcionDenominacion;
        this.formaProcesamiento = b.formaProcesamiento;
        this.razonSocialProcesadora = b.razonSocialProcesadora;
        this.rucProcesadora = b.rucProcesadora;
        this.dvProcesadora = b.dvProcesadora == null && !b.carga.esNoAdmitido("dvProcesadora")
                ? Valores.dv(b.rucProcesadora) : b.dvProcesadora;
        this.codigoAutorizacion = b.codigoAutorizacion;
        this.titular = b.titular;
        this.ultimosDigitos = b.ultimosDigitos;
        this.noAdmitidos = b.carga.mapa();
    }

    /**
     * Empieza los datos de una tarjeta.
     *
     * @param denominacion la denominación ({@code iDenTarj}; obligatoria, JBS-E-36).
     * @param formaProcesamiento la forma de procesamiento ({@code iForProPa}; obligatoria, JBS-E-40).
     * @return el <i>builder</i>.
     */
    public static Builder create(TiDenTarj denominacion, TiForProPa formaProcesamiento) {
        Builder b = new Builder();
        b.denominacion = b.carga.enumerado("denominacion", denominacion);
        b.formaProcesamiento = b.carga.enumerado("formaProcesamiento", formaProcesamiento);
        return b;
    }

    /**
     * Empieza los datos de una tarjeta con los códigos del MT (N2). Un código que no existe es un valor no admitido.
     *
     * @param denominacion el código de la denominación ({@code iDenTarj}).
     * @param formaProcesamiento el código de la forma de procesamiento ({@code iForProPa}).
     * @return el <i>builder</i>.
     */
    public static Builder create(Integer denominacion, Integer formaProcesamiento) {
        Builder b = new Builder();
        b.denominacion = b.carga.codigo("denominacion", TiDenTarj.values(), denominacion, TiDenTarj::getVal);
        b.formaProcesamiento = b.carga.codigo("formaProcesamiento", TiForProPa.values(), formaProcesamiento,
                TiForProPa::getVal);
        return b;
    }

    /**
     * Devuelve la denominación de la tarjeta ({@code iDenTarj}).
     *
     * @return la denominación, o {@code null} si no se cargó o no es admitida.
     */
    public TiDenTarj getDenominacion() {
        return denominacion;
    }

    /**
     * Devuelve la descripción de la denominación ({@code dDesDenTarj}).
     *
     * @return la descripción, o {@code null} si no se cargó.
     */
    public String getDescripcionDenominacion() {
        return descripcionDenominacion;
    }

    /**
     * Devuelve la forma de procesamiento ({@code iForProPa}).
     *
     * @return la forma, o {@code null} si no se cargó o no es admitida.
     */
    public TiForProPa getFormaProcesamiento() {
        return formaProcesamiento;
    }

    /**
     * Devuelve la razón social de la procesadora ({@code dRSProTar}).
     *
     * @return la razón social, o {@code null} si no se cargó.
     */
    public String getRazonSocialProcesadora() {
        return razonSocialProcesadora;
    }

    /**
     * Devuelve el RUC de la procesadora ({@code dRUCProTar}), sin DV.
     *
     * @return el RUC, o {@code null} si no se cargó.
     */
    public String getRucProcesadora() {
        return rucProcesadora;
    }

    /**
     * Devuelve el DV de la procesadora ({@code dDVProTar}): el cargado o, si no se cargó, el calculado sobre su RUC
     * (D29, D40).
     *
     * @return el DV, o {@code null} si no se cargó y el RUC falta o no tiene solo dígitos, o si no es admitido.
     */
    public Integer getDvProcesadora() {
        return dvProcesadora;
    }

    /**
     * Devuelve el código de autorización de la operación ({@code dCodAuOpe}).
     *
     * @return el código, o {@code null} si no se cargó.
     */
    public Long getCodigoAutorizacion() {
        return codigoAutorizacion;
    }

    /**
     * Devuelve el nombre del titular ({@code dNomTit}).
     *
     * @return el nombre, o {@code null} si no se cargó.
     */
    public String getTitular() {
        return titular;
    }

    /**
     * Devuelve los últimos dígitos de la tarjeta ({@code dNumTarj}).
     *
     * @return los dígitos, o {@code null} si no se cargaron o no son admitidos.
     */
    public Integer getUltimosDigitos() {
        return ultimosDigitos;
    }

    /**
     * Devuelve los valores no admitidos (D26): el nombre del dato y el valor original.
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
        if (!(o instanceof PagoTarjeta)) {
            return false;
        }
        PagoTarjeta t = (PagoTarjeta) o;
        return denominacion == t.denominacion && Objects.equals(descripcionDenominacion, t.descripcionDenominacion)
                && formaProcesamiento == t.formaProcesamiento
                && Objects.equals(razonSocialProcesadora, t.razonSocialProcesadora)
                && Objects.equals(rucProcesadora, t.rucProcesadora) && Objects.equals(dvProcesadora, t.dvProcesadora)
                && Objects.equals(codigoAutorizacion, t.codigoAutorizacion) && Objects.equals(titular, t.titular)
                && Objects.equals(ultimosDigitos, t.ultimosDigitos) && noAdmitidos.equals(t.noAdmitidos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(denominacion, descripcionDenominacion, formaProcesamiento, razonSocialProcesadora,
                rucProcesadora, dvProcesadora, codigoAutorizacion, titular, ultimosDigitos, noAdmitidos);
    }

    @Override
    public String toString() {
        return "PagoTarjeta[denominacion=" + Valores.nombre(denominacion) + Valores.claves(noAdmitidos) + "]";
    }

    /**
     * <i>Builder</i> de {@link PagoTarjeta}. Cada método devuelve el mismo <i>builder</i>; la última llamada gana y
     * {@code null} es «no cargado». No es seguro entre hilos; se puede reusar: cada {@link #build()} da un objeto
     * independiente.
     */
    public static final class Builder {
        private final Carga carga = new Carga();
        private TiDenTarj denominacion;
        private String descripcionDenominacion;
        private TiForProPa formaProcesamiento;
        private String razonSocialProcesadora;
        private String rucProcesadora;
        private Integer dvProcesadora;
        private Long codigoAutorizacion;
        private String titular;
        private Integer ultimosDigitos;

        private Builder() {
        }

        /**
         * Carga la descripción de la denominación ({@code dDesDenTarj}; con el código 99, E622).
         *
         * @param texto la descripción.
         * @return este <i>builder</i>.
         */
        public Builder descripcionDenominacion(String texto) {
            this.descripcionDenominacion = Valores.texto(texto);
            return this;
        }

        /**
         * Carga la procesadora de la tarjeta ({@code dRSProTar}, {@code dRUCProTar}). El RUC va sin DV ni guion; no
         * se parte.
         *
         * @param razonSocial la razón social de la procesadora.
         * @param ruc el RUC de la procesadora, sin DV.
         * @return este <i>builder</i>.
         */
        public Builder procesadora(String razonSocial, String ruc) {
            this.razonSocialProcesadora = Valores.texto(razonSocial);
            this.rucProcesadora = Valores.texto(ruc);
            return this;
        }

        /**
         * Carga el DV de la procesadora ({@code dDVProTar}). Sin cargar, lo calcula {@link #build()}; cargado, pasa
         * tal cual y, si está mal, lo informa la validación (E624).
         *
         * @param dv el DV; uno que no cabe en un {@code short} es un valor no admitido.
         * @return este <i>builder</i>.
         */
        public Builder dvProcesadora(Integer dv) {
            this.dvProcesadora = carga.corto("dvProcesadora", dv);
            return this;
        }

        /**
         * Carga el código de autorización de la operación ({@code dCodAuOpe}; de 6 a 10 dígitos, JBS-E-41).
         *
         * @param codigo el código.
         * @return este <i>builder</i>.
         */
        public Builder codigoAutorizacion(Integer codigo) {
            this.codigoAutorizacion = carga.entero("codigoAutorizacion", codigo == null ? null : Long.valueOf(codigo));
            return this;
        }

        /**
         * Carga el código de autorización de la operación ({@code dCodAuOpe}), para los de 10 dígitos. Un literal
         * {@code int} va a la firma {@code Integer}.
         *
         * @param codigo el código.
         * @return este <i>builder</i>.
         */
        public Builder codigoAutorizacion(Long codigo) {
            this.codigoAutorizacion = carga.entero("codigoAutorizacion", codigo);
            return this;
        }

        /**
         * Carga el nombre del titular ({@code dNomTit}).
         *
         * @param nombre el nombre.
         * @return este <i>builder</i>.
         */
        public Builder titular(String nombre) {
            this.titular = Valores.texto(nombre);
            return this;
        }

        /**
         * Carga los últimos dígitos de la tarjeta ({@code dNumTarj}). Un «0123» se carga como 123 (JBS-E-43).
         *
         * @param digitos los dígitos; uno que no cabe en un {@code short} es un valor no admitido.
         * @return este <i>builder</i>.
         */
        public Builder ultimosDigitos(Integer digitos) {
            this.ultimosDigitos = carga.corto("ultimosDigitos", digitos);
            return this;
        }

        /**
         * Construye los datos de la tarjeta, con el DV de la procesadora calculado si no se cargó. No valida ni
         * lanza por contenido.
         *
         * @return los datos de la tarjeta.
         */
        public PagoTarjeta build() {
            return new PagoTarjeta(this);
        }
    }
}
