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

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.javabeanstack.sifen.Provisional;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TiTiPago;

/**
 * Una forma de pago del contado o de la entrega inicial de un crédito ({@code gPaConEIni}) en la entrada neutra:
 * tipo, monto, moneda, tipo de cambio y, según el tipo, los datos de la tarjeta o del cheque.
 *
 * <p>Inmutable y apta para compartir entre hilos; se arma con {@code create(tipo)} y su {@link Builder} (D31: el tipo
 * y el monto van en métodos distintos). Sin moneda propia, la del pago es la de la operación: la pone
 * {@code Comprobante.build()} en una instancia nueva, que devuelve {@code comprobante.getPagos()}; este objeto no cambia
 * (D40). Un código desconocido o un monto en texto que no es un número es un valor no admitido
 * ({@link #getValoresNoAdmitidos()}, D26).</p>
 */
@Provisional
public final class Pago {
    private final TiTiPago tipo;
    private final String descripcion;
    private final BigDecimal monto;
    private final CMondT moneda;
    private final BigDecimal tipoCambio;
    private final PagoTarjeta tarjeta;
    private final PagoCheque cheque;
    private final Map<String, String> propios;
    private final Map<String, String> noAdmitidos;

    private Pago(Builder b) {
        this.tipo = b.tipo;
        this.descripcion = b.descripcion;
        this.monto = b.monto;
        this.moneda = b.moneda;
        this.tipoCambio = b.tipoCambio;
        this.tarjeta = b.tarjeta;
        this.cheque = b.cheque;
        this.propios = b.carga.mapa();
        Map<String, String> todos = new LinkedHashMap<>(propios);
        if (tarjeta != null) {
            Valores.conPrefijo(todos, "tarjeta", tarjeta.getValoresNoAdmitidos());
        }
        this.noAdmitidos = Valores.mapa(todos);
    }

    /**
     * Empieza un pago.
     *
     * @param tipo el tipo de pago ({@code iTiPago}; obligatorio, JBS-E-31).
     * @return el <i>builder</i>.
     */
    public static Builder create(TiTiPago tipo) {
        Builder b = new Builder();
        b.tipo = b.carga.enumerado("tipo", tipo);
        return b;
    }

    /**
     * Empieza un pago con el código del tipo de pago del MT (N2). Un código que no existe es un valor no admitido.
     *
     * @param tipo el código del tipo de pago ({@code iTiPago}).
     * @return el <i>builder</i>.
     */
    public static Builder create(Integer tipo) {
        Builder b = new Builder();
        b.tipo = b.carga.codigo("tipo", TiTiPago.values(), tipo, TiTiPago::getVal);
        return b;
    }

    /**
     * Una copia de este pago con la moneda de la operación, si no tiene moneda propia ni un valor no admitido en
     * ella (D40). La usa {@code Comprobante.build()}.
     *
     * @param monedaOperacion la moneda de la operación.
     * @return este mismo pago si no hay nada que completar; si no, uno nuevo.
     */
    Pago conMoneda(CMondT monedaOperacion) {
        if (moneda != null || monedaOperacion == null || propios.containsKey("moneda")) {
            return this;
        }
        Builder b = new Builder();
        b.carga.copiar(propios);
        b.tipo = tipo;
        b.descripcion = descripcion;
        b.monto = monto;
        b.moneda = monedaOperacion;
        b.tipoCambio = tipoCambio;
        b.tarjeta = tarjeta;
        b.cheque = cheque;
        return new Pago(b);
    }

    /**
     * Devuelve el tipo de pago ({@code iTiPago}).
     *
     * @return el tipo, o {@code null} si no se cargó o no es admitido.
     */
    public TiTiPago getTipo() {
        return tipo;
    }

    /**
     * Devuelve la descripción del tipo de pago ({@code dDesTiPag}).
     *
     * @return la descripción, o {@code null} si no se cargó.
     */
    public String getDescripcion() {
        return descripcion;
    }

    /**
     * El monto que se cargó ({@code dMonTiPag}); {@code null} si no se cargó. El pago de
     * {@code contadoEfectivo()} no es un {@code Pago}: su monto lo pone la librería al convertir.
     *
     * @return el monto, con la escala con que se cargó, o {@code null}.
     */
    public BigDecimal getMonto() {
        return monto;
    }

    /**
     * Devuelve la moneda del pago ({@code cMoneTiPag}): la cargada o, en un pago leído del comprobante
     * ({@code comprobante.getPagos()}), la de la operación si no se cargó (D40).
     *
     * @return la moneda, o {@code null} si no hay ninguna o no es admitida.
     */
    public CMondT getMoneda() {
        return moneda;
    }

    /**
     * Devuelve el tipo de cambio del pago ({@code dTiCamTiPag}).
     *
     * @return el tipo de cambio, o {@code null} si no se cargó o no es admitido.
     */
    public BigDecimal getTipoCambio() {
        return tipoCambio;
    }

    /**
     * Devuelve los datos de la tarjeta ({@code gPagTarCD}).
     *
     * @return la tarjeta, o {@code null} si no se cargó.
     */
    public PagoTarjeta getTarjeta() {
        return tarjeta;
    }

    /**
     * Devuelve los datos del cheque ({@code gPagCheq}).
     *
     * @return el cheque, o {@code null} si no se cargó.
     */
    public PagoCheque getCheque() {
        return cheque;
    }

    /**
     * Devuelve los valores no admitidos (D26) del pago y de su tarjeta ({@code tarjeta.denominacion}), con el valor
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
        if (!(o instanceof Pago)) {
            return false;
        }
        Pago p = (Pago) o;
        return tipo == p.tipo && Objects.equals(descripcion, p.descripcion) && Objects.equals(monto, p.monto)
                && moneda == p.moneda && Objects.equals(tipoCambio, p.tipoCambio) && Objects.equals(tarjeta, p.tarjeta)
                && Objects.equals(cheque, p.cheque) && noAdmitidos.equals(p.noAdmitidos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tipo, descripcion, monto, moneda, tipoCambio, tarjeta, cheque, noAdmitidos);
    }

    @Override
    public String toString() {
        return "Pago[tipo=" + Valores.nombre(tipo) + ", moneda=" + Valores.nombre(moneda) + ", monto=" + monto + Valores.claves(noAdmitidos) + "]";
    }

    /**
     * <i>Builder</i> de {@link Pago}. Cada método devuelve el mismo <i>builder</i>; la última llamada gana y
     * {@code null} es «no cargado». Un {@code null} literal en un método con varias firmas no compila: se pasa una
     * variable tipada. No es seguro entre hilos; cada {@link #build()} da un objeto independiente.
     */
    public static final class Builder {
        private final Carga carga = new Carga();
        private TiTiPago tipo;
        private String descripcion;
        private BigDecimal monto;
        private CMondT moneda;
        private BigDecimal tipoCambio;
        private PagoTarjeta tarjeta;
        private PagoCheque cheque;

        private Builder() {
        }

        /**
         * Carga el monto del pago ({@code dMonTiPag}; obligatorio, JBS-E-32).
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param monto el monto, con su escala.
         * @return este <i>builder</i>.
         */
        public Builder monto(BigDecimal monto) {
            this.monto = carga.importe("monto", monto);
            return this;
        }

        /**
         * Carga el monto del pago como texto (N5), con punto decimal. {@code "100.000"} es cien; un texto con coma o
         * separador de miles es un valor no admitido.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param monto el monto.
         * @return este <i>builder</i>.
         */
        public Builder monto(String monto) {
            this.monto = carga.importe("monto", monto);
            return this;
        }

        /**
         * Carga el monto del pago, sin decimales (N5). Un {@code Long} nulo lanza {@code NullPointerException} al
         * llamar, por el <i>unboxing</i>: para un valor que puede ser nulo, la firma {@code BigDecimal}.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param monto el monto.
         * @return este <i>builder</i>.
         */
        public Builder monto(long monto) {
            this.monto = carga.importe("monto", monto);
            return this;
        }

        /**
         * Carga la descripción del tipo de pago ({@code dDesTiPag}; con el código 99, E607).
         *
         * @param texto la descripción.
         * @return este <i>builder</i>.
         */
        public Builder descripcion(String texto) {
            this.descripcion = Valores.texto(texto);
            return this;
        }

        /**
         * Carga la moneda del pago ({@code cMoneTiPag}). Sin cargar, es la de la operación (D40).
         *
         * @param moneda la moneda.
         * @return este <i>builder</i>.
         */
        public Builder moneda(CMondT moneda) {
            this.moneda = carga.enumerado("moneda", moneda);
            return this;
        }

        /**
         * Carga la moneda del pago con su código del MT ({@code "PYG"}), con {@code trim()} y sin distinguir
         * mayúsculas (N2). Un código que no existe es un valor no admitido y no recibe la moneda de la operación.
         *
         * @param moneda el código de la moneda.
         * @return este <i>builder</i>.
         */
        public Builder moneda(String moneda) {
            this.moneda = carga.codigo("moneda", CMondT.values(), moneda);
            return this;
        }

        /**
         * Carga el tipo de cambio del pago ({@code dTiCamTiPag}; con moneda distinta de PYG, E611).
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param cambio el tipo de cambio.
         * @return este <i>builder</i>.
         */
        public Builder tipoCambio(BigDecimal cambio) {
            this.tipoCambio = carga.importe("tipoCambio", cambio);
            return this;
        }

        /**
         * Carga el tipo de cambio del pago como texto (N5).
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param cambio el tipo de cambio, con punto decimal.
         * @return este <i>builder</i>.
         */
        public Builder tipoCambio(String cambio) {
            this.tipoCambio = carga.importe("tipoCambio", cambio);
            return this;
        }

        /**
         * Carga el tipo de cambio del pago, sin decimales (N5).
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param cambio el tipo de cambio.
         * @return este <i>builder</i>.
         */
        public Builder tipoCambio(long cambio) {
            this.tipoCambio = carga.importe("tipoCambio", cambio);
            return this;
        }

        /**
         * Carga los datos de la tarjeta ({@code gPagTarCD}; tipos de pago 3 y 4, E620).
         *
         * @param tarjeta la tarjeta.
         * @return este <i>builder</i>.
         */
        public Builder tarjeta(PagoTarjeta tarjeta) {
            this.tarjeta = tarjeta;
            return this;
        }

        /**
         * Carga los datos del cheque ({@code gPagCheq}; tipo de pago 2, E630).
         *
         * @param cheque el cheque.
         * @return este <i>builder</i>.
         */
        public Builder cheque(PagoCheque cheque) {
            this.cheque = cheque;
            return this;
        }

        /**
         * Construye el pago. No valida ni lanza por contenido.
         *
         * @return el pago.
         */
        public Pago build() {
            return new Pago(this);
        }
    }
}
