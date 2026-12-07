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

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import org.javabeanstack.sifen.Provisional;
import org.javabeanstack.sifen.core.types.PaisType;
import org.javabeanstack.sifen.core.types.TcRelMerc;
import org.javabeanstack.sifen.core.types.TcUniMed;
import org.javabeanstack.sifen.core.types.TiAfecIVA;

/**
 * Un ítem del documento en la entrada neutra (plan JBSENT): cuatro grupos del MT en uno ({@code gCamItem},
 * {@code gValorItem}, {@code gValorRestaItem} y {@code gCamIVA}).
 *
 * <p>Inmutable y apto para compartir entre hilos; se arma con {@link #create(String, String)} y su
 * {@link Builder}, o se deriva de otro con {@link #create(Item)} (D32). Importes y cantidades con
 * {@code BigDecimal} y los atajos {@code String} y {@code long} (D14); el precio unitario ya incluye el IVA. El IVA se
 * carga con {@code afectacionIva}, {@code tasaIva} y {@code proporcionIva} o con los atajos {@code iva10()},
 * {@code iva5()}, {@code exento()} y {@code exonerado()} (D31).</p>
 *
 * <p>Valores por omisión que pone {@code build()} y devuelven los getters (D40): unidad de medida {@code UNI};
 * descuento y descuento global en 0 si el ítem tiene precio unitario; proporción del IVA 100 con afectación gravada.
 * Un dato cargado con un valor no admitido no recibe valor por omisión (E1-23): queda {@code null} y el original en
 * {@link #getValoresNoAdmitidos()} (D26). La relevancia de la mercadería ({@code cRelMerc}, {@code dCanQuiMer},
 * {@code dPorQuiMer}) es solo de la nota de remisión (JBS-E-75).</p>
 *
 * <p>Su {@code toString} muestra el código, la cantidad, el precio unitario y la afectación del IVA.</p>
 */
@Provisional
public final class Item {
    /** Proporción gravada por omisión y de los atajos {@code iva10()} e {@code iva5()}. */
    private static final BigDecimal CIEN = BigDecimal.valueOf(100);

    private final String codigo;
    private final String descripcion;
    private final TcUniMed unidadMedida;
    private final BigDecimal cantidad;
    private final BigDecimal precioUnitario;
    private final BigDecimal tipoCambio;
    private final TiAfecIVA afectacionIva;
    private final BigDecimal tasaIva;
    private final BigDecimal proporcionIva;
    private final BigDecimal descuento;
    private final BigDecimal descuentoGlobal;
    private final BigDecimal anticipo;
    private final BigDecimal anticipoGlobal;
    private final String cdcAnticipo;
    private final Integer partidaArancelaria;
    private final Integer ncm;
    private final Long gtin;
    private final Long gtinPaquete;
    private final PaisType paisOrigen;
    private final String info;
    private final TcRelMerc relevanciaMercaderia;
    private final BigDecimal cantidadQuiebraMerma;
    private final BigDecimal porcentajeQuiebraMerma;
    private final Map<String, String> noAdmitidos;

    private Item(Builder b) {
        Carga c = b.carga;
        this.codigo = b.codigo;
        this.descripcion = b.descripcion;
        this.unidadMedida = b.unidadMedida == null && !c.esNoAdmitido("unidadMedida") ? TcUniMed.UNI : b.unidadMedida;
        this.cantidad = b.cantidad;
        this.precioUnitario = b.precioUnitario;
        this.tipoCambio = b.tipoCambio;
        this.afectacionIva = b.afectacionIva;
        this.tasaIva = b.tasaIva;
        this.proporcionIva = b.proporcionIva == null && b.afectacionIva == TiAfecIVA.GRAVADO
                && !c.esNoAdmitido("proporcionIva") ? CIEN : b.proporcionIva;
        boolean conPrecio = b.precioUnitario != null;
        this.descuento = conPrecio && b.descuento == null && !c.esNoAdmitido("descuento") ? BigDecimal.ZERO : b.descuento;
        this.descuentoGlobal = conPrecio && b.descuentoGlobal == null && !c.esNoAdmitido("descuentoGlobal")
                ? BigDecimal.ZERO : b.descuentoGlobal;
        this.anticipo = b.anticipo;
        this.anticipoGlobal = b.anticipoGlobal;
        this.cdcAnticipo = b.cdcAnticipo;
        this.partidaArancelaria = b.partidaArancelaria;
        this.ncm = b.ncm;
        this.gtin = b.gtin;
        this.gtinPaquete = b.gtinPaquete;
        this.paisOrigen = b.paisOrigen;
        this.info = b.info;
        this.relevanciaMercaderia = b.relevanciaMercaderia;
        this.cantidadQuiebraMerma = b.cantidadQuiebraMerma;
        this.porcentajeQuiebraMerma = b.porcentajeQuiebraMerma;
        this.noAdmitidos = c.mapa();
    }

    /**
     * Empieza un ítem.
     *
     * @param codigo el código interno del producto o servicio ({@code dCodInt}; obligatorio, JBS-E-58).
     * @param descripcion la descripción ({@code dDesProSer}; obligatoria, JBS-E-68). En pruebas, el primer ítem lleva
     *        la leyenda de JBS-E-70.
     * @return el <i>builder</i>.
     */
    public static Builder create(String codigo, String descripcion) {
        Builder b = new Builder();
        b.codigo = Valores.texto(codigo);
        b.descripcion = Valores.texto(descripcion);
        return b;
    }

    /**
     * Empieza un ítem con todos los datos de otro, para cambiar alguno (D32): la nota parcial es
     * {@code Item.create(item).cantidad(1).build()}. Copia también los valores por omisión y los valores no
     * admitidos de {@code base}, que viajan como cargados. Para no arrastrar los valores que puso otra entrada, se
     * parte del ítem que armó el integrador y no de {@code getItems()} de otra entrada.
     *
     * @param base el ítem del que se parte.
     * @return el <i>builder</i>, con los datos de {@code base}.
     * @throws IllegalArgumentException si {@code base} es {@code null} (D43).
     */
    public static Builder create(Item base) {
        if (base == null) {
            throw new IllegalArgumentException("Item.create: el parámetro \"base\" es nulo. Pase el ítem del que se "
                    + "parte, o use Item.create(codigo, descripcion) para uno nuevo.");
        }
        Builder b = new Builder();
        b.carga.copiar(base.noAdmitidos);
        b.codigo = base.codigo;
        b.descripcion = base.descripcion;
        b.unidadMedida = base.unidadMedida;
        b.cantidad = base.cantidad;
        b.precioUnitario = base.precioUnitario;
        b.tipoCambio = base.tipoCambio;
        b.afectacionIva = base.afectacionIva;
        b.tasaIva = base.tasaIva;
        b.proporcionIva = base.proporcionIva;
        b.descuento = base.descuento;
        b.descuentoGlobal = base.descuentoGlobal;
        b.anticipo = base.anticipo;
        b.anticipoGlobal = base.anticipoGlobal;
        b.cdcAnticipo = base.cdcAnticipo;
        b.partidaArancelaria = base.partidaArancelaria;
        b.ncm = base.ncm;
        b.gtin = base.gtin;
        b.gtinPaquete = base.gtinPaquete;
        b.paisOrigen = base.paisOrigen;
        b.info = base.info;
        b.relevanciaMercaderia = base.relevanciaMercaderia;
        b.cantidadQuiebraMerma = base.cantidadQuiebraMerma;
        b.porcentajeQuiebraMerma = base.porcentajeQuiebraMerma;
        return b;
    }

    /**
     * Una copia de este ítem con la relevancia de la mercadería «sin tolerancia» (D42): 1 (tolerancia de quiebra), 0 y
     * 0. Solo si el ítem no trae ninguno de los tres datos, ni cargado ni con un valor no admitido (E1-23): si trae
     * alguno, no se completa nada y lo que falte lo informa la validación (E715, E717). La usa {@code EntradaDE.build()}
     * solo en la nota de remisión.
     *
     * @return este mismo ítem si trae alguno de los tres datos; si no, uno nuevo con los tres.
     */
    Item conRelevanciaPorOmision() {
        if (relevanciaMercaderia != null || cantidadQuiebraMerma != null || porcentajeQuiebraMerma != null
                || noAdmitidos.containsKey("relevanciaMercaderia") || noAdmitidos.containsKey("cantidadQuiebraMerma")
                || noAdmitidos.containsKey("porcentajeQuiebraMerma")) {
            return this;
        }
        Builder b = create(this);
        b.relevanciaMercaderia = TcRelMerc.TOLERANCIA_DE_QUIEBRA;
        b.cantidadQuiebraMerma = BigDecimal.ZERO;
        b.porcentajeQuiebraMerma = BigDecimal.ZERO;
        return b.build();
    }

    /**
     * Devuelve el código interno ({@code dCodInt}).
     *
     * @return el código, o {@code null} si no se cargó.
     */
    public String getCodigo() {
        return codigo;
    }

    /**
     * Devuelve la descripción ({@code dDesProSer}).
     *
     * @return la descripción, o {@code null} si no se cargó.
     */
    public String getDescripcion() {
        return descripcion;
    }

    /**
     * Devuelve la unidad de medida ({@code cUniMed}): la cargada o {@code UNI} (D40).
     *
     * @return la unidad, o {@code null} si se cargó un código no admitido.
     */
    public TcUniMed getUnidadMedida() {
        return unidadMedida;
    }

    /**
     * Devuelve la cantidad ({@code dCantProSer}), con la escala con que se cargó.
     *
     * @return la cantidad, o {@code null} si no se cargó o no es admitida.
     */
    public BigDecimal getCantidad() {
        return cantidad;
    }

    /**
     * Devuelve el precio unitario con IVA incluido ({@code dPUniProSer}).
     *
     * @return el precio, o {@code null} si no se cargó o no es admitido.
     */
    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }

    /**
     * Devuelve el tipo de cambio del ítem ({@code dTiCamIt}).
     *
     * @return el tipo de cambio, o {@code null} si no se cargó o no es admitido.
     */
    public BigDecimal getTipoCambio() {
        return tipoCambio;
    }

    /**
     * Devuelve la afectación del IVA ({@code iAfecIVA}).
     *
     * @return la afectación, o {@code null} si no se cargó o no es admitida.
     */
    public TiAfecIVA getAfectacionIva() {
        return afectacionIva;
    }

    /**
     * Devuelve la tasa del IVA ({@code dTasaIVA}).
     *
     * @return la tasa, o {@code null} si no se cargó o no es admitida.
     */
    public BigDecimal getTasaIva() {
        return tasaIva;
    }

    /**
     * Devuelve la proporción gravada del IVA ({@code dPropIVA}): la cargada o 100 con afectación gravada (D40).
     *
     * @return la proporción, o {@code null} si no hay o no es admitida.
     */
    public BigDecimal getProporcionIva() {
        return proporcionIva;
    }

    /**
     * Devuelve el descuento por unidad ({@code dDescItem}): el cargado o 0 si el ítem tiene precio unitario (D40).
     *
     * @return el descuento, o {@code null} si no hay o no es admitido.
     */
    public BigDecimal getDescuento() {
        return descuento;
    }

    /**
     * Devuelve el descuento global por unidad ({@code dDescGloItem}): el cargado o 0 si el ítem tiene precio
     * unitario (D40).
     *
     * @return el descuento, o {@code null} si no hay o no es admitido.
     */
    public BigDecimal getDescuentoGlobal() {
        return descuentoGlobal;
    }

    /**
     * Devuelve el anticipo por unidad ({@code dAntPreUniIt}).
     *
     * @return el anticipo, o {@code null} si no se cargó o no es admitido.
     */
    public BigDecimal getAnticipo() {
        return anticipo;
    }

    /**
     * Devuelve el anticipo global por unidad ({@code dAntGloPreUniIt}).
     *
     * @return el anticipo, o {@code null} si no se cargó o no es admitido.
     */
    public BigDecimal getAnticipoGlobal() {
        return anticipoGlobal;
    }

    /**
     * Devuelve el CDC del anticipo ({@code dCDCAnticipo}).
     *
     * @return el CDC, o {@code null} si no se cargó.
     */
    public String getCdcAnticipo() {
        return cdcAnticipo;
    }

    /**
     * Devuelve la partida arancelaria ({@code dParAranc}).
     *
     * @return la partida, o {@code null} si no se cargó o no es admitida.
     */
    public Integer getPartidaArancelaria() {
        return partidaArancelaria;
    }

    /**
     * Devuelve el código NCM ({@code dNCM}).
     *
     * @return el código, o {@code null} si no se cargó.
     */
    public Integer getNcm() {
        return ncm;
    }

    /**
     * Devuelve el GTIN del producto ({@code dGtin}).
     *
     * @return el GTIN, o {@code null} si no se cargó o no es admitido.
     */
    public Long getGtin() {
        return gtin;
    }

    /**
     * Devuelve el GTIN del paquete ({@code dGtinPq}).
     *
     * @return el GTIN, o {@code null} si no se cargó o no es admitido.
     */
    public Long getGtinPaquete() {
        return gtinPaquete;
    }

    /**
     * Devuelve el país de origen ({@code cPaisOrig}).
     *
     * @return el país, o {@code null} si no se cargó o no es admitido.
     */
    public PaisType getPaisOrigen() {
        return paisOrigen;
    }

    /**
     * Devuelve la información de interés del ítem ({@code dInfItem}).
     *
     * @return el texto, o {@code null} si no se cargó.
     */
    public String getInfo() {
        return info;
    }

    /**
     * Devuelve la relevancia de la mercadería ({@code cRelMerc}), solo de la nota de remisión.
     *
     * @return la relevancia, o {@code null} si no se cargó o no es admitida.
     */
    public TcRelMerc getRelevanciaMercaderia() {
        return relevanciaMercaderia;
    }

    /**
     * Devuelve la cantidad de quiebra o merma ({@code dCanQuiMer}), solo de la nota de remisión.
     *
     * @return la cantidad, o {@code null} si no se cargó o no es admitida.
     */
    public BigDecimal getCantidadQuiebraMerma() {
        return cantidadQuiebraMerma;
    }

    /**
     * Devuelve el porcentaje de quiebra o merma ({@code dPorQuiMer}), solo de la nota de remisión.
     *
     * @return el porcentaje, o {@code null} si no se cargó o no es admitido.
     */
    public BigDecimal getPorcentajeQuiebraMerma() {
        return porcentajeQuiebraMerma;
    }

    /**
     * Devuelve los valores no admitidos (D26): el nombre del dato ({@code unidadMedida}, {@code cantidad}) y el valor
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
        if (!(o instanceof Item)) {
            return false;
        }
        Item i = (Item) o;
        return Objects.equals(codigo, i.codigo) && Objects.equals(descripcion, i.descripcion)
                && unidadMedida == i.unidadMedida && Objects.equals(cantidad, i.cantidad)
                && Objects.equals(precioUnitario, i.precioUnitario) && Objects.equals(tipoCambio, i.tipoCambio)
                && afectacionIva == i.afectacionIva && Objects.equals(tasaIva, i.tasaIva)
                && Objects.equals(proporcionIva, i.proporcionIva) && Objects.equals(descuento, i.descuento)
                && Objects.equals(descuentoGlobal, i.descuentoGlobal) && Objects.equals(anticipo, i.anticipo)
                && Objects.equals(anticipoGlobal, i.anticipoGlobal) && Objects.equals(cdcAnticipo, i.cdcAnticipo)
                && Objects.equals(partidaArancelaria, i.partidaArancelaria) && Objects.equals(ncm, i.ncm)
                && Objects.equals(gtin, i.gtin) && Objects.equals(gtinPaquete, i.gtinPaquete)
                && paisOrigen == i.paisOrigen && Objects.equals(info, i.info)
                && relevanciaMercaderia == i.relevanciaMercaderia
                && Objects.equals(cantidadQuiebraMerma, i.cantidadQuiebraMerma)
                && Objects.equals(porcentajeQuiebraMerma, i.porcentajeQuiebraMerma) && noAdmitidos.equals(i.noAdmitidos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigo, descripcion, unidadMedida, cantidad, precioUnitario, tipoCambio, afectacionIva,
                tasaIva, proporcionIva, descuento, descuentoGlobal, anticipo, anticipoGlobal, cdcAnticipo,
                partidaArancelaria, ncm, gtin, gtinPaquete, paisOrigen, info, relevanciaMercaderia,
                cantidadQuiebraMerma, porcentajeQuiebraMerma, noAdmitidos);
    }

    @Override
    public String toString() {
        return "Item[codigo=" + codigo + ", cantidad=" + cantidad + ", precioUnitario=" + precioUnitario
                + ", afectacionIva=" + Valores.nombre(afectacionIva) + Valores.claves(noAdmitidos) + "]";
    }

    /**
     * <i>Builder</i> de {@link Item}. Cada método devuelve el mismo <i>builder</i>; la última llamada gana y
     * {@code null} es «no cargado». Un {@code null} literal en un método con varias firmas no compila: se pasa una
     * variable tipada. No es seguro entre hilos; cada {@link #build()} da un objeto independiente.
     */
    public static final class Builder {
        private final Carga carga = new Carga();
        private String codigo;
        private String descripcion;
        private TcUniMed unidadMedida;
        private BigDecimal cantidad;
        private BigDecimal precioUnitario;
        private BigDecimal tipoCambio;
        private TiAfecIVA afectacionIva;
        private BigDecimal tasaIva;
        private BigDecimal proporcionIva;
        private BigDecimal descuento;
        private BigDecimal descuentoGlobal;
        private BigDecimal anticipo;
        private BigDecimal anticipoGlobal;
        private String cdcAnticipo;
        private Integer partidaArancelaria;
        private Integer ncm;
        private Long gtin;
        private Long gtinPaquete;
        private PaisType paisOrigen;
        private String info;
        private TcRelMerc relevanciaMercaderia;
        private BigDecimal cantidadQuiebraMerma;
        private BigDecimal porcentajeQuiebraMerma;

        private Builder() {
        }

        /**
         * Carga la unidad de medida ({@code cUniMed}). Sin cargar, es {@code UNI} (D40).
         *
         * @param unidad la unidad.
         * @return este <i>builder</i>.
         */
        public Builder unidadMedida(TcUniMed unidad) {
            this.unidadMedida = carga.enumerado("unidadMedida", unidad);
            return this;
        }

        /**
         * Carga la unidad de medida con su código del MT ({@code 77} es {@code UNI}; N2). Un código que no existe es
         * un valor no admitido y no recibe {@code UNI}.
         *
         * @param unidad el código.
         * @return este <i>builder</i>.
         */
        public Builder unidadMedida(Integer unidad) {
            this.unidadMedida = carga.codigo("unidadMedida", TcUniMed.values(), unidad, TcUniMed::getVal);
            return this;
        }

        /**
         * Carga la cantidad ({@code dCantProSer}; obligatoria, JBS-E-72).
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param cantidad el valor, con su escala; {@code null} es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder cantidad(BigDecimal cantidad) {
            this.cantidad = carga.importe("cantidad", cantidad);
            return this;
        }

        /**
         * Atajo de texto (N5) de {@code cantidad(BigDecimal)}, con punto decimal. {@code "100.000"} es cien; un texto
         * con coma, separador de miles o letras no lanza: es un valor no admitido.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param cantidad el valor; {@code null} o vacío es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder cantidad(String cantidad) {
            this.cantidad = carga.importe("cantidad", cantidad);
            return this;
        }

        /**
         * Atajo entero (N5) de {@code cantidad(BigDecimal)}, sin decimales. Un {@code Long} nulo lanza
         * {@code NullPointerException} al llamar, por el <i>unboxing</i>: para un valor que puede ser nulo, la firma
         * {@code BigDecimal}.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param cantidad el valor.
         * @return este <i>builder</i>.
         */
        public Builder cantidad(long cantidad) {
            this.cantidad = carga.importe("cantidad", cantidad);
            return this;
        }

        /**
         * Carga el precio unitario con IVA incluido ({@code dPUniProSer}; salvo en la remisión, E720).
         * Sin precio no hay {@code gValorItem}.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param precioUnitario el valor, con su escala; {@code null} es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder precioUnitario(BigDecimal precioUnitario) {
            this.precioUnitario = carga.importe("precioUnitario", precioUnitario);
            return this;
        }

        /**
         * Atajo de texto (N5) de {@code precioUnitario(BigDecimal)}, con punto decimal. {@code "100.000"} es cien; un texto
         * con coma, separador de miles o letras no lanza: es un valor no admitido.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param precioUnitario el valor; {@code null} o vacío es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder precioUnitario(String precioUnitario) {
            this.precioUnitario = carga.importe("precioUnitario", precioUnitario);
            return this;
        }

        /**
         * Atajo entero (N5) de {@code precioUnitario(BigDecimal)}, sin decimales. Un {@code Long} nulo lanza
         * {@code NullPointerException} al llamar, por el <i>unboxing</i>: para un valor que puede ser nulo, la firma
         * {@code BigDecimal}.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param precioUnitario el valor.
         * @return este <i>builder</i>.
         */
        public Builder precioUnitario(long precioUnitario) {
            this.precioUnitario = carga.importe("precioUnitario", precioUnitario);
            return this;
        }

        /**
         * Carga el tipo de cambio del ítem ({@code dTiCamIt}; con cambio por ítem, E725).
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param tipoCambio el valor, con su escala; {@code null} es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder tipoCambio(BigDecimal tipoCambio) {
            this.tipoCambio = carga.importe("tipoCambio", tipoCambio);
            return this;
        }

        /**
         * Atajo de texto (N5) de {@code tipoCambio(BigDecimal)}, con punto decimal. {@code "100.000"} es cien; un texto
         * con coma, separador de miles o letras no lanza: es un valor no admitido.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param tipoCambio el valor; {@code null} o vacío es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder tipoCambio(String tipoCambio) {
            this.tipoCambio = carga.importe("tipoCambio", tipoCambio);
            return this;
        }

        /**
         * Atajo entero (N5) de {@code tipoCambio(BigDecimal)}, sin decimales. Un {@code Long} nulo lanza
         * {@code NullPointerException} al llamar, por el <i>unboxing</i>: para un valor que puede ser nulo, la firma
         * {@code BigDecimal}.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param tipoCambio el valor.
         * @return este <i>builder</i>.
         */
        public Builder tipoCambio(long tipoCambio) {
            this.tipoCambio = carga.importe("tipoCambio", tipoCambio);
            return this;
        }

        /**
         * Carga la afectación del IVA ({@code iAfecIVA}; en factura y notas, E730). Cambia solo ese dato.
         *
         * @param afectacion la afectación.
         * @return este <i>builder</i>.
         */
        public Builder afectacionIva(TiAfecIVA afectacion) {
            this.afectacionIva = carga.enumerado("afectacionIva", afectacion);
            return this;
        }

        /**
         * Carga la afectación del IVA con su código del MT (N2). Un código que no existe es un valor no admitido.
         *
         * @param afectacion el código.
         * @return este <i>builder</i>.
         */
        public Builder afectacionIva(Integer afectacion) {
            this.afectacionIva = carga.codigo("afectacionIva", TiAfecIVA.values(), afectacion, TiAfecIVA::getVal);
            return this;
        }

        /**
         * Carga la tasa del IVA ({@code dTasaIVA}: 0, 5 o 10, sin decimales, JBS-E-92).
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param tasaIva el valor, con su escala; {@code null} es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder tasaIva(BigDecimal tasaIva) {
            this.tasaIva = carga.importe("tasaIva", tasaIva);
            return this;
        }

        /**
         * Atajo de texto (N5) de {@code tasaIva(BigDecimal)}, con punto decimal. {@code "100.000"} es cien; un texto
         * con coma, separador de miles o letras no lanza: es un valor no admitido.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param tasaIva el valor; {@code null} o vacío es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder tasaIva(String tasaIva) {
            this.tasaIva = carga.importe("tasaIva", tasaIva);
            return this;
        }

        /**
         * Atajo entero (N5) de {@code tasaIva(BigDecimal)}, sin decimales. Un {@code Long} nulo lanza
         * {@code NullPointerException} al llamar, por el <i>unboxing</i>: para un valor que puede ser nulo, la firma
         * {@code BigDecimal}.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param tasaIva el valor.
         * @return este <i>builder</i>.
         */
        public Builder tasaIva(long tasaIva) {
            this.tasaIva = carga.importe("tasaIva", tasaIva);
            return this;
        }

        /**
         * Carga la proporción gravada del IVA ({@code dPropIVA}; sin cargar, 100 con afectación gravada, D40).
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param proporcionIva el valor, con su escala; {@code null} es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder proporcionIva(BigDecimal proporcionIva) {
            this.proporcionIva = carga.importe("proporcionIva", proporcionIva);
            return this;
        }

        /**
         * Atajo de texto (N5) de {@code proporcionIva(BigDecimal)}, con punto decimal. {@code "100.000"} es cien; un texto
         * con coma, separador de miles o letras no lanza: es un valor no admitido.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param proporcionIva el valor; {@code null} o vacío es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder proporcionIva(String proporcionIva) {
            this.proporcionIva = carga.importe("proporcionIva", proporcionIva);
            return this;
        }

        /**
         * Atajo entero (N5) de {@code proporcionIva(BigDecimal)}, sin decimales. Un {@code Long} nulo lanza
         * {@code NullPointerException} al llamar, por el <i>unboxing</i>: para un valor que puede ser nulo, la firma
         * {@code BigDecimal}.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param proporcionIva el valor.
         * @return este <i>builder</i>.
         */
        public Builder proporcionIva(long proporcionIva) {
            this.proporcionIva = carga.importe("proporcionIva", proporcionIva);
            return this;
        }

        /**
         * Atajo del IVA del 10 %: afectación gravada (1), tasa 10 y proporción 100, sin decimales.
         *
         * @return este <i>builder</i>.
         */
        public Builder iva10() {
            return iva(TiAfecIVA.GRAVADO, BigDecimal.TEN, CIEN);
        }

        /**
         * Atajo del IVA del 5 %: afectación gravada (1), tasa 5 y proporción 100, sin decimales.
         *
         * @return este <i>builder</i>.
         */
        public Builder iva5() {
            return iva(TiAfecIVA.GRAVADO, BigDecimal.valueOf(5), CIEN);
        }

        /**
         * Atajo del ítem exento: afectación exenta (3), tasa 0 y proporción 0 (E733a, E734).
         *
         * @return este <i>builder</i>.
         */
        public Builder exento() {
            return iva(TiAfecIVA.EXENTO, BigDecimal.ZERO, BigDecimal.ZERO);
        }

        /**
         * Atajo del ítem exonerado: afectación exonerada (2), tasa 0 y proporción 0 (E733a, E734).
         *
         * @return este <i>builder</i>.
         */
        public Builder exonerado() {
            return iva(TiAfecIVA.EXONERADO, BigDecimal.ZERO, BigDecimal.ZERO);
        }

        private Builder iva(TiAfecIVA afectacion, BigDecimal tasa, BigDecimal proporcion) {
            this.afectacionIva = carga.enumerado("afectacionIva", afectacion);
            this.tasaIva = carga.importe("tasaIva", tasa);
            this.proporcionIva = carga.importe("proporcionIva", proporcion);
            return this;
        }

        /**
         * Carga el descuento por unidad ({@code dDescItem}; sin cargar y con precio, 0, D40).
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param descuento el valor, con su escala; {@code null} es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder descuento(BigDecimal descuento) {
            this.descuento = carga.importe("descuento", descuento);
            return this;
        }

        /**
         * Atajo de texto (N5) de {@code descuento(BigDecimal)}, con punto decimal. {@code "100.000"} es cien; un texto
         * con coma, separador de miles o letras no lanza: es un valor no admitido.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param descuento el valor; {@code null} o vacío es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder descuento(String descuento) {
            this.descuento = carga.importe("descuento", descuento);
            return this;
        }

        /**
         * Atajo entero (N5) de {@code descuento(BigDecimal)}, sin decimales. Un {@code Long} nulo lanza
         * {@code NullPointerException} al llamar, por el <i>unboxing</i>: para un valor que puede ser nulo, la firma
         * {@code BigDecimal}.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param descuento el valor.
         * @return este <i>builder</i>.
         */
        public Builder descuento(long descuento) {
            this.descuento = carga.importe("descuento", descuento);
            return this;
        }

        /**
         * Carga el descuento global por unidad ({@code dDescGloItem}; sin cargar y con precio, 0, D40).
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param descuentoGlobal el valor, con su escala; {@code null} es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder descuentoGlobal(BigDecimal descuentoGlobal) {
            this.descuentoGlobal = carga.importe("descuentoGlobal", descuentoGlobal);
            return this;
        }

        /**
         * Atajo de texto (N5) de {@code descuentoGlobal(BigDecimal)}, con punto decimal. {@code "100.000"} es cien; un texto
         * con coma, separador de miles o letras no lanza: es un valor no admitido.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param descuentoGlobal el valor; {@code null} o vacío es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder descuentoGlobal(String descuentoGlobal) {
            this.descuentoGlobal = carga.importe("descuentoGlobal", descuentoGlobal);
            return this;
        }

        /**
         * Atajo entero (N5) de {@code descuentoGlobal(BigDecimal)}, sin decimales. Un {@code Long} nulo lanza
         * {@code NullPointerException} al llamar, por el <i>unboxing</i>: para un valor que puede ser nulo, la firma
         * {@code BigDecimal}.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param descuentoGlobal el valor.
         * @return este <i>builder</i>.
         */
        public Builder descuentoGlobal(long descuentoGlobal) {
            this.descuentoGlobal = carga.importe("descuentoGlobal", descuentoGlobal);
            return this;
        }

        /**
         * Carga el anticipo por unidad ({@code dAntPreUniIt}).
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param anticipo el valor, con su escala; {@code null} es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder anticipo(BigDecimal anticipo) {
            this.anticipo = carga.importe("anticipo", anticipo);
            return this;
        }

        /**
         * Atajo de texto (N5) de {@code anticipo(BigDecimal)}, con punto decimal. {@code "100.000"} es cien; un texto
         * con coma, separador de miles o letras no lanza: es un valor no admitido.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param anticipo el valor; {@code null} o vacío es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder anticipo(String anticipo) {
            this.anticipo = carga.importe("anticipo", anticipo);
            return this;
        }

        /**
         * Atajo entero (N5) de {@code anticipo(BigDecimal)}, sin decimales. Un {@code Long} nulo lanza
         * {@code NullPointerException} al llamar, por el <i>unboxing</i>: para un valor que puede ser nulo, la firma
         * {@code BigDecimal}.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param anticipo el valor.
         * @return este <i>builder</i>.
         */
        public Builder anticipo(long anticipo) {
            this.anticipo = carga.importe("anticipo", anticipo);
            return this;
        }

        /**
         * Carga el anticipo global por unidad ({@code dAntGloPreUniIt}).
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param anticipoGlobal el valor, con su escala; {@code null} es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder anticipoGlobal(BigDecimal anticipoGlobal) {
            this.anticipoGlobal = carga.importe("anticipoGlobal", anticipoGlobal);
            return this;
        }

        /**
         * Atajo de texto (N5) de {@code anticipoGlobal(BigDecimal)}, con punto decimal. {@code "100.000"} es cien; un texto
         * con coma, separador de miles o letras no lanza: es un valor no admitido.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param anticipoGlobal el valor; {@code null} o vacío es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder anticipoGlobal(String anticipoGlobal) {
            this.anticipoGlobal = carga.importe("anticipoGlobal", anticipoGlobal);
            return this;
        }

        /**
         * Atajo entero (N5) de {@code anticipoGlobal(BigDecimal)}, sin decimales. Un {@code Long} nulo lanza
         * {@code NullPointerException} al llamar, por el <i>unboxing</i>: para un valor que puede ser nulo, la firma
         * {@code BigDecimal}.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param anticipoGlobal el valor.
         * @return este <i>builder</i>.
         */
        public Builder anticipoGlobal(long anticipoGlobal) {
            this.anticipoGlobal = carga.importe("anticipoGlobal", anticipoGlobal);
            return this;
        }

        /**
         * Carga el CDC del anticipo ({@code dCDCAnticipo}; con anticipo, JBS-E-78).
         *
         * @param cdc el CDC.
         * @return este <i>builder</i>.
         */
        public Builder cdcAnticipo(String cdc) {
            this.cdcAnticipo = Valores.texto(cdc);
            return this;
        }

        /**
         * Carga la partida arancelaria ({@code dParAranc}).
         *
         * @param partida la partida; una que no cabe en un {@code short} es un valor no admitido.
         * @return este <i>builder</i>.
         */
        public Builder partidaArancelaria(Integer partida) {
            this.partidaArancelaria = carga.corto("partidaArancelaria", partida);
            return this;
        }

        /**
         * Carga el código NCM ({@code dNCM}).
         *
         * @param codigo el código.
         * @return este <i>builder</i>.
         */
        public Builder ncm(Integer codigo) {
            this.ncm = carga.entero("ncm", codigo);
            return this;
        }

        /**
         * Carga el GTIN del producto ({@code dGtin}). Un {@code Long} nulo lanza {@code NullPointerException} al
         * llamar, por el <i>unboxing</i>: para un valor que puede ser nulo, la firma {@code String}.
         *
         * @param codigo el GTIN.
         * @return este <i>builder</i>.
         */
        public Builder gtin(long codigo) {
            this.gtin = carga.entero("gtin", Long.valueOf(codigo));
            return this;
        }

        /**
         * Carga el GTIN del producto como texto (N6): pasa a número si son solo dígitos; con otro carácter es un valor
         * no admitido.
         *
         * @param codigo el GTIN; {@code null} o vacío es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder gtin(String codigo) {
            this.gtin = carga.gtin("gtin", codigo);
            return this;
        }

        /**
         * Carga el GTIN del paquete ({@code dGtinPq}). Un {@code Long} nulo lanza {@code NullPointerException} al
         * llamar, por el <i>unboxing</i>: para un valor que puede ser nulo, la firma {@code String}.
         *
         * @param codigo el GTIN.
         * @return este <i>builder</i>.
         */
        public Builder gtinPaquete(long codigo) {
            this.gtinPaquete = carga.entero("gtinPaquete", Long.valueOf(codigo));
            return this;
        }

        /**
         * Carga el GTIN del paquete como texto (N6): pasa a número si son solo dígitos; con otro carácter es un valor
         * no admitido.
         *
         * @param codigo el GTIN; {@code null} o vacío es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder gtinPaquete(String codigo) {
            this.gtinPaquete = carga.gtin("gtinPaquete", codigo);
            return this;
        }

        /**
         * Carga el país de origen ({@code cPaisOrig}).
         *
         * @param pais el país.
         * @return este <i>builder</i>.
         */
        public Builder paisOrigen(PaisType pais) {
            this.paisOrigen = carga.enumerado("paisOrigen", pais);
            return this;
        }

        /**
         * Carga el país de origen con su código del MT ({@code "PRY"}), con {@code trim()} y sin distinguir
         * mayúsculas (N2). Un código que no existe es un valor no admitido.
         *
         * @param pais el código del país.
         * @return este <i>builder</i>.
         */
        public Builder paisOrigen(String pais) {
            this.paisOrigen = carga.codigo("paisOrigen", PaisType.values(), pais);
            return this;
        }

        /**
         * Carga la información de interés del ítem ({@code dInfItem}).
         *
         * @param texto el texto.
         * @return este <i>builder</i>.
         */
        public Builder info(String texto) {
            this.info = Valores.texto(texto);
            return this;
        }

        /**
         * Carga la relevancia de la mercadería ({@code cRelMerc}; obligatoria en la remisión, E715; prohibida fuera de
         * ella, JBS-E-75): 1 tolerancia de quiebra, 2 tolerancia de merma.
         *
         * @param relevancia la relevancia.
         * @return este <i>builder</i>.
         */
        public Builder relevanciaMercaderia(TcRelMerc relevancia) {
            this.relevanciaMercaderia = carga.enumerado("relevanciaMercaderia", relevancia);
            return this;
        }

        /**
         * Carga la relevancia de la mercadería con su código del MT (N2). Un código que no existe es un valor no
         * admitido.
         *
         * @param relevancia el código.
         * @return este <i>builder</i>.
         */
        public Builder relevanciaMercaderia(Integer relevancia) {
            this.relevanciaMercaderia = carga.codigo("relevanciaMercaderia", TcRelMerc.values(), relevancia,
                    TcRelMerc::getVal);
            return this;
        }

        /**
         * Carga la cantidad de quiebra o merma ({@code dCanQuiMer}; en la remisión, E717).
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param cantidadQuiebraMerma el valor, con su escala; {@code null} es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder cantidadQuiebraMerma(BigDecimal cantidadQuiebraMerma) {
            this.cantidadQuiebraMerma = carga.importe("cantidadQuiebraMerma", cantidadQuiebraMerma);
            return this;
        }

        /**
         * Atajo de texto (N5) de {@code cantidadQuiebraMerma(BigDecimal)}, con punto decimal. {@code "100.000"} es cien; un texto
         * con coma, separador de miles o letras no lanza: es un valor no admitido.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param cantidadQuiebraMerma el valor; {@code null} o vacío es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder cantidadQuiebraMerma(String cantidadQuiebraMerma) {
            this.cantidadQuiebraMerma = carga.importe("cantidadQuiebraMerma", cantidadQuiebraMerma);
            return this;
        }

        /**
         * Atajo entero (N5) de {@code cantidadQuiebraMerma(BigDecimal)}, sin decimales. Un {@code Long} nulo lanza
         * {@code NullPointerException} al llamar, por el <i>unboxing</i>: para un valor que puede ser nulo, la firma
         * {@code BigDecimal}.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param cantidadQuiebraMerma el valor.
         * @return este <i>builder</i>.
         */
        public Builder cantidadQuiebraMerma(long cantidadQuiebraMerma) {
            this.cantidadQuiebraMerma = carga.importe("cantidadQuiebraMerma", cantidadQuiebraMerma);
            return this;
        }

        /**
         * Carga el porcentaje de quiebra o merma ({@code dPorQuiMer}, de 0 a 100; en la remisión, E717).
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param porcentajeQuiebraMerma el valor, con su escala; {@code null} es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder porcentajeQuiebraMerma(BigDecimal porcentajeQuiebraMerma) {
            this.porcentajeQuiebraMerma = carga.importe("porcentajeQuiebraMerma", porcentajeQuiebraMerma);
            return this;
        }

        /**
         * Atajo de texto (N5) de {@code porcentajeQuiebraMerma(BigDecimal)}, con punto decimal. {@code "100.000"} es cien; un texto
         * con coma, separador de miles o letras no lanza: es un valor no admitido.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param porcentajeQuiebraMerma el valor; {@code null} o vacío es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder porcentajeQuiebraMerma(String porcentajeQuiebraMerma) {
            this.porcentajeQuiebraMerma = carga.importe("porcentajeQuiebraMerma", porcentajeQuiebraMerma);
            return this;
        }

        /**
         * Atajo entero (N5) de {@code porcentajeQuiebraMerma(BigDecimal)}, sin decimales. Un {@code Long} nulo lanza
         * {@code NullPointerException} al llamar, por el <i>unboxing</i>: para un valor que puede ser nulo, la firma
         * {@code BigDecimal}.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param porcentajeQuiebraMerma el valor.
         * @return este <i>builder</i>.
         */
        public Builder porcentajeQuiebraMerma(long porcentajeQuiebraMerma) {
            this.porcentajeQuiebraMerma = carga.importe("porcentajeQuiebraMerma", porcentajeQuiebraMerma);
            return this;
        }

        /**
         * Construye el ítem, con los valores por omisión de D40 en lo que no se cargó. No valida ni lanza por
         * contenido.
         *
         * @return el ítem.
         */
        public Item build() {
            return new Item(this);
        }
    }
}
