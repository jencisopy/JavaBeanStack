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
import org.javabeanstack.sifen.core.types.PaisType;
import org.javabeanstack.sifen.core.types.TiTipDoc;

/**
 * El transportista ({@code gCamTrans}) en la entrada neutra (plan JBSENT, Fase 4): contribuyente o no contribuyente,
 * con su domicilio fiscal, el chofer y, si lo hay, el agente.
 *
 * <p>Inmutable y apto para compartir entre hilos; se arma con una fábrica, que fija la naturaleza ({@code iNatTrans}:
 * 1 en {@link #contribuyente(String, String)}, 2 en {@code noContribuyente(...)}), y su {@link Builder}. Valores por
 * omisión que pone {@code build()} y devuelven los getters (D29, D40): el DV del transportista contribuyente, calculado
 * sobre su RUC, y el DV del agente, calculado sobre el RUC del agente. Un DV cargado pasa tal cual y, si está mal, lo
 * informa la validación (E984, JBS-E-190); un RUC que no tiene solo dígitos deja el DV sin calcular. Un código
 * desconocido o un DV que no cabe en el modelo ({@code short}) es un valor no admitido
 * ({@link #getValoresNoAdmitidos()}, D26) y no recibe el valor por omisión (E1-23).</p>
 *
 * <p>Su {@code toString} muestra solo la naturaleza: ni el nombre, ni el RUC, ni los datos del chofer o del agente.</p>
 */
@Provisional
public final class Transportista {
    private final boolean contribuyente;
    private final String ruc;
    private final Integer dv;
    private final TiTipDoc tipoDocumento;
    private final String numeroDocumento;
    private final String nombre;
    private final PaisType nacionalidad;
    private final String domicilioFiscal;
    private final String documentoChofer;
    private final String nombreChofer;
    private final String direccionChofer;
    private final String nombreAgente;
    private final String rucAgente;
    private final Integer dvAgente;
    private final String direccionAgente;
    private final Map<String, String> noAdmitidos;

    private Transportista(Builder b) {
        this.contribuyente = b.contribuyente;
        this.ruc = b.ruc;
        this.dv = contribuyente && b.dv == null && !b.carga.esNoAdmitido("dv") ? Valores.dv(b.ruc) : b.dv;
        this.tipoDocumento = b.tipoDocumento;
        this.numeroDocumento = b.numeroDocumento;
        this.nombre = b.nombre;
        this.nacionalidad = b.nacionalidad;
        this.domicilioFiscal = b.domicilioFiscal;
        this.documentoChofer = b.documentoChofer;
        this.nombreChofer = b.nombreChofer;
        this.direccionChofer = b.direccionChofer;
        this.nombreAgente = b.nombreAgente;
        this.rucAgente = b.rucAgente;
        this.dvAgente = b.dvAgente == null && !b.carga.esNoAdmitido("dvAgente") ? Valores.dv(b.rucAgente) : b.dvAgente;
        this.direccionAgente = b.direccionAgente;
        this.noAdmitidos = b.carga.mapa();
    }

    /**
     * Empieza un transportista contribuyente ({@code iNatTrans} = 1).
     *
     * @param ruc el RUC ({@code dRucTrans}; E983), sin DV ni guion; no se parte.
     * @param nombre el nombre o la razón social ({@code dNomTrans}; JBS-E-181).
     * @return el <i>builder</i>.
     */
    public static Builder contribuyente(String ruc, String nombre) {
        Builder b = new Builder(true);
        b.ruc = Valores.texto(ruc);
        b.nombre = Valores.texto(nombre);
        return b;
    }

    /**
     * Empieza un transportista no contribuyente ({@code iNatTrans} = 2).
     *
     * @param tipoDocumento el tipo de documento ({@code iTipIDTrans}; E985).
     * @param numero el número de documento ({@code dNumIDTrans}; E987).
     * @param nombre el nombre ({@code dNomTrans}; JBS-E-181).
     * @return el <i>builder</i>.
     */
    public static Builder noContribuyente(TiTipDoc tipoDocumento, String numero, String nombre) {
        Builder b = new Builder(false);
        b.tipoDocumento = b.carga.enumerado("tipoDocumento", tipoDocumento);
        b.numeroDocumento = Valores.texto(numero);
        b.nombre = Valores.texto(nombre);
        return b;
    }

    /**
     * Empieza un transportista no contribuyente con el código del tipo de documento (N2). Un código que no existe es
     * un valor no admitido.
     *
     * @param tipoDocumento el código del tipo de documento ({@code iTipIDTrans}).
     * @param numero el número de documento ({@code dNumIDTrans}).
     * @param nombre el nombre ({@code dNomTrans}).
     * @return el <i>builder</i>.
     */
    public static Builder noContribuyente(Integer tipoDocumento, String numero, String nombre) {
        Builder b = new Builder(false);
        b.tipoDocumento = b.carga.codigo("tipoDocumento", TiTipDoc.values(), tipoDocumento, TiTipDoc::getVal);
        b.numeroDocumento = Valores.texto(numero);
        b.nombre = Valores.texto(nombre);
        return b;
    }

    /**
     * Devuelve si el transportista es contribuyente ({@code iNatTrans} = 1) o no ({@code iNatTrans} = 2).
     *
     * @return {@code true} si es contribuyente.
     */
    public boolean isContribuyente() {
        return contribuyente;
    }

    /**
     * Devuelve el RUC del transportista ({@code dRucTrans}), sin DV.
     *
     * @return el RUC, o {@code null} si no se cargó.
     */
    public String getRuc() {
        return ruc;
    }

    /**
     * Devuelve el DV del transportista ({@code dDVTrans}): el cargado o, en el contribuyente, el calculado sobre el RUC
     * (D29, D40).
     *
     * @return el DV, o {@code null} si no hay o no es admitido.
     */
    public Integer getDv() {
        return dv;
    }

    /**
     * Devuelve el tipo de documento del no contribuyente ({@code iTipIDTrans}).
     *
     * @return el tipo, o {@code null} si no se cargó o no es admitido.
     */
    public TiTipDoc getTipoDocumento() {
        return tipoDocumento;
    }

    /**
     * Devuelve el número de documento del no contribuyente ({@code dNumIDTrans}).
     *
     * @return el número, o {@code null} si no se cargó.
     */
    public String getNumeroDocumento() {
        return numeroDocumento;
    }

    /**
     * Devuelve el nombre o la razón social ({@code dNomTrans}).
     *
     * @return el nombre, o {@code null} si no se cargó.
     */
    public String getNombre() {
        return nombre;
    }

    /**
     * Devuelve la nacionalidad ({@code cNacTrans}).
     *
     * @return el país, o {@code null} si no se cargó o no es admitido.
     */
    public PaisType getNacionalidad() {
        return nacionalidad;
    }

    /**
     * Devuelve el domicilio fiscal ({@code dDomFisc}).
     *
     * @return el domicilio, o {@code null} si no se cargó.
     */
    public String getDomicilioFiscal() {
        return domicilioFiscal;
    }

    /**
     * Devuelve el número de documento del chofer ({@code dNumIDChof}).
     *
     * @return el número, o {@code null} si no se cargó.
     */
    public String getDocumentoChofer() {
        return documentoChofer;
    }

    /**
     * Devuelve el nombre del chofer ({@code dNomChof}).
     *
     * @return el nombre, o {@code null} si no se cargó.
     */
    public String getNombreChofer() {
        return nombreChofer;
    }

    /**
     * Devuelve la dirección del chofer ({@code dDirChof}).
     *
     * @return la dirección, o {@code null} si no se cargó.
     */
    public String getDireccionChofer() {
        return direccionChofer;
    }

    /**
     * Devuelve el nombre del agente ({@code dNombAg}).
     *
     * @return el nombre, o {@code null} si no se cargó.
     */
    public String getNombreAgente() {
        return nombreAgente;
    }

    /**
     * Devuelve el RUC del agente ({@code dRucAg}), sin DV.
     *
     * @return el RUC, o {@code null} si no se cargó.
     */
    public String getRucAgente() {
        return rucAgente;
    }

    /**
     * Devuelve el DV del agente ({@code dDVAg}): el cargado o el calculado sobre el RUC del agente (D29, D40).
     *
     * @return el DV, o {@code null} si no hay RUC del agente o no es admitido.
     */
    public Integer getDvAgente() {
        return dvAgente;
    }

    /**
     * Devuelve la dirección del agente ({@code dDirAge}).
     *
     * @return la dirección, o {@code null} si no se cargó.
     */
    public String getDireccionAgente() {
        return direccionAgente;
    }

    /**
     * Devuelve los valores no admitidos (D26): el nombre del dato ({@code tipoDocumento}, {@code dv},
     * {@code dvAgente}, {@code nacionalidad}) y el valor original.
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
        if (!(o instanceof Transportista)) {
            return false;
        }
        Transportista t = (Transportista) o;
        return contribuyente == t.contribuyente && Objects.equals(ruc, t.ruc) && Objects.equals(dv, t.dv)
                && tipoDocumento == t.tipoDocumento && Objects.equals(numeroDocumento, t.numeroDocumento)
                && Objects.equals(nombre, t.nombre) && nacionalidad == t.nacionalidad
                && Objects.equals(domicilioFiscal, t.domicilioFiscal) && Objects.equals(documentoChofer, t.documentoChofer)
                && Objects.equals(nombreChofer, t.nombreChofer) && Objects.equals(direccionChofer, t.direccionChofer)
                && Objects.equals(nombreAgente, t.nombreAgente) && Objects.equals(rucAgente, t.rucAgente)
                && Objects.equals(dvAgente, t.dvAgente) && Objects.equals(direccionAgente, t.direccionAgente)
                && noAdmitidos.equals(t.noAdmitidos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(contribuyente, ruc, dv, tipoDocumento, numeroDocumento, nombre, nacionalidad, domicilioFiscal,
                documentoChofer, nombreChofer, direccionChofer, nombreAgente, rucAgente, dvAgente, direccionAgente,
                noAdmitidos);
    }

    @Override
    public String toString() {
        return "Transportista[" + (contribuyente ? "contribuyente" : "noContribuyente") + Valores.claves(noAdmitidos) + "]";
    }

    /**
     * <i>Builder</i> de {@link Transportista}. Cada método devuelve el mismo <i>builder</i>; la última llamada gana y
     * {@code null} es «no cargado». Un {@code null} literal en un método con varias firmas no compila: se pasa una
     * variable tipada. No es seguro entre hilos; cada {@link #build()} da un objeto independiente.
     */
    public static final class Builder {
        private final Carga carga = new Carga();
        private final boolean contribuyente;
        private String ruc;
        private Integer dv;
        private TiTipDoc tipoDocumento;
        private String numeroDocumento;
        private String nombre;
        private PaisType nacionalidad;
        private String domicilioFiscal;
        private String documentoChofer;
        private String nombreChofer;
        private String direccionChofer;
        private String nombreAgente;
        private String rucAgente;
        private Integer dvAgente;
        private String direccionAgente;

        private Builder(boolean contribuyente) {
            this.contribuyente = contribuyente;
        }

        /**
         * Carga el DV del transportista ({@code dDVTrans}), solo en el contribuyente. Sin cargar, lo calcula
         * {@link #build()}; cargado, pasa tal cual y, si está mal, lo informa la validación (E984).
         *
         * @param dv el DV; uno que no cabe en un {@code short} es un valor no admitido.
         * @return este <i>builder</i>.
         */
        public Builder dv(Integer dv) {
            this.dv = carga.corto("dv", dv);
            return this;
        }

        /**
         * Carga la nacionalidad ({@code cNacTrans}).
         *
         * @param pais el país.
         * @return este <i>builder</i>.
         */
        public Builder nacionalidad(PaisType pais) {
            this.nacionalidad = carga.enumerado("nacionalidad", pais);
            return this;
        }

        /**
         * Carga la nacionalidad con su código del MT ({@code "PRY"}), con {@code trim()} y sin distinguir mayúsculas
         * (N2). Un código que no existe es un valor no admitido.
         *
         * @param pais el código del país.
         * @return este <i>builder</i>.
         */
        public Builder nacionalidad(String pais) {
            this.nacionalidad = carga.codigo("nacionalidad", PaisType.values(), pais);
            return this;
        }

        /**
         * Carga el domicilio fiscal del transportista ({@code dDomFisc}; obligatorio, JBS-E-186).
         *
         * @param domicilio el domicilio.
         * @return este <i>builder</i>.
         */
        public Builder domicilioFiscal(String domicilio) {
            this.domicilioFiscal = Valores.texto(domicilio);
            return this;
        }

        /**
         * Carga los datos del chofer ({@code dNumIDChof}, {@code dNomChof}, {@code dDirChof}; obligatorios, JBS-E-184,
         * -185, -187).
         *
         * @param numeroDocumento el número de documento del chofer.
         * @param nombre el nombre del chofer.
         * @param direccion la dirección del chofer.
         * @return este <i>builder</i>.
         */
        public Builder chofer(String numeroDocumento, String nombre, String direccion) {
            this.documentoChofer = Valores.texto(numeroDocumento);
            this.nombreChofer = Valores.texto(nombre);
            this.direccionChofer = Valores.texto(direccion);
            return this;
        }

        /**
         * Carga los datos del agente ({@code dNombAg}, {@code dRucAg}, {@code dDirAge}; con agente, la dirección es
         * obligatoria, JBS-E-191). El DV del agente, si no se carga con {@link #dvAgente(Integer)}, lo calcula
         * {@link #build()} sobre su RUC.
         *
         * @param nombre el nombre del agente.
         * @param ruc el RUC del agente, sin DV ni guion; no se parte.
         * @param direccion la dirección del agente.
         * @return este <i>builder</i>.
         */
        public Builder agente(String nombre, String ruc, String direccion) {
            this.nombreAgente = Valores.texto(nombre);
            this.rucAgente = Valores.texto(ruc);
            this.direccionAgente = Valores.texto(direccion);
            return this;
        }

        /**
         * Carga el DV del agente ({@code dDVAg}). Sin cargar, lo calcula {@link #build()}; cargado, pasa tal cual y,
         * si está mal, lo informa la validación (JBS-E-190).
         *
         * @param dv el DV; uno que no cabe en un {@code short} es un valor no admitido.
         * @return este <i>builder</i>.
         */
        public Builder dvAgente(Integer dv) {
            this.dvAgente = carga.corto("dvAgente", dv);
            return this;
        }

        /**
         * Construye el transportista, con los DV calculados si no se cargaron (D29, D40). No valida ni lanza por
         * contenido.
         *
         * @return el transportista.
         */
        public Transportista build() {
            return new Transportista(this);
        }
    }
}
