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
import org.javabeanstack.sifen.core.types.PaisType;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.core.types.TiTipDocRec;

/**
 * El receptor del documento ({@code gDatRec}) en la entrada neutra: contribuyente, no contribuyente o
 * innominado, con su tipo de operación, país, dirección, ubicación y contacto.
 *
 * <p>Inmutable y apta para compartir entre hilos; se arma con una fábrica, que fija la naturaleza y lo que se deriva
 * de ella («Valores que fija cada fábrica», D30), y su {@link Builder}:</p>
 * <ul>
 *   <li>{@code contribuyente(...)}: {@code iNatRec} = 1. El DV, si no se carga, lo calcula {@code build()}, y el país,
 *       si no se carga, es {@code PRY} (D40).</li>
 *   <li>{@code noContribuyente(...)}: {@code iNatRec} = 2. Con el tipo de documento innominado completa, en lo que
 *       venga nulo, lo mismo que {@link #innominado()}.</li>
 *   <li>{@link #innominado()}: no contribuyente, tipo de documento innominado, número «0», nombre «Sin Nombre»,
 *       B2C y {@code PRY} (D208f, D203, JBS-D-44, JBS-D-46).</li>
 * </ul>
 * <p>Un código desconocido o un número que no cabe en el modelo es un valor no admitido
 * ({@link #getValoresNoAdmitidos()}, D26). Su {@code toString} muestra solo la naturaleza.</p>
 */
@Provisional
public final class Receptor {
    /** Número de documento del innominado (JBS-D-44). */
    private static final String NUMERO_INNOMINADO = "0";
    /** Nombre del innominado (JBS-D-46). */
    private static final String NOMBRE_INNOMINADO = "Sin Nombre";

    private final boolean contribuyente;
    private final String ruc;
    private final Integer dv;
    private final TiTipCont tipoContribuyente;
    private final TiTipDocRec tipoDocumento;
    private final String descripcionTipoDocumento;
    private final String numeroDocumento;
    private final String razonSocial;
    private final String nombreFantasia;
    private final TiTiOpe tipoOperacion;
    private final PaisType pais;
    private final String direccion;
    private final Integer numeroCasa;
    private final Ubicacion ubicacion;
    private final String telefono;
    private final String celular;
    private final String email;
    private final String codigoCliente;
    private final Map<String, String> noAdmitidos;

    private Receptor(Builder b) {
        this.contribuyente = b.contribuyente;
        this.ruc = b.ruc;
        this.dv = contribuyente && b.dv == null && !b.carga.esNoAdmitido("dv") ? Valores.dv(b.ruc) : b.dv;
        this.tipoContribuyente = b.tipoContribuyente;
        this.tipoDocumento = b.tipoDocumento;
        this.descripcionTipoDocumento = b.descripcionTipoDocumento;
        this.numeroDocumento = b.numeroDocumento;
        this.razonSocial = b.razonSocial;
        this.nombreFantasia = b.nombreFantasia;
        this.tipoOperacion = b.tipoOperacion;
        this.pais = contribuyente && b.pais == null && !b.carga.esNoAdmitido("pais") ? PaisType.PRY : b.pais;
        this.direccion = b.direccion;
        this.numeroCasa = b.numeroCasa;
        this.ubicacion = b.ubicacion;
        this.telefono = b.telefono;
        this.celular = b.celular;
        this.email = b.email;
        this.codigoCliente = b.codigoCliente;
        Map<String, String> todos = new LinkedHashMap<>(b.carga.mapa());
        if (ubicacion != null) {
            Valores.conPrefijo(todos, "ubicacion", ubicacion.getValoresNoAdmitidos());
        }
        this.noAdmitidos = Valores.mapa(todos);
    }

    /**
     * Copia del receptor con los campos del techo del gestor de eventos cambiados (diseño, «Orden dentro de
     * {@code build()}», paso 4). Lo demás pasa tal cual, sin recalcular: el DV, el país y los valores no admitidos ya
     * resueltos. Los valores no admitidos de la ubicación se vuelven a reunir con la ubicación que queda.
     */
    private Receptor(Receptor o, String nombreFantasia, String direccion, Integer numeroCasa, Ubicacion ubicacion,
            String telefono, String celular, String email, String codigoCliente) {
        this.contribuyente = o.contribuyente;
        this.ruc = o.ruc;
        this.dv = o.dv;
        this.tipoContribuyente = o.tipoContribuyente;
        this.tipoDocumento = o.tipoDocumento;
        this.descripcionTipoDocumento = o.descripcionTipoDocumento;
        this.numeroDocumento = o.numeroDocumento;
        this.razonSocial = o.razonSocial;
        this.nombreFantasia = nombreFantasia;
        this.tipoOperacion = o.tipoOperacion;
        this.pais = o.pais;
        this.direccion = direccion;
        this.numeroCasa = numeroCasa;
        this.ubicacion = ubicacion;
        this.telefono = telefono;
        this.celular = celular;
        this.email = email;
        this.codigoCliente = codigoCliente;
        Map<String, String> todos = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : o.noAdmitidos.entrySet()) {
            if (!e.getKey().startsWith("ubicacion.")) {
                todos.put(e.getKey(), e.getValue());
            }
        }
        if (ubicacion != null) {
            Valores.conPrefijo(todos, "ubicacion", ubicacion.getValoresNoAdmitidos());
        }
        this.noAdmitidos = Valores.mapa(todos);
    }

    /** Copia con otro nombre de fantasía (gestor de eventos). */
    Receptor conNombreFantasia(String valor) {
        return new Receptor(this, valor, direccion, numeroCasa, ubicacion, telefono, celular, email, codigoCliente);
    }

    /** Copia con otra dirección (gestor de eventos). */
    Receptor conDireccion(String valor) {
        return new Receptor(this, nombreFantasia, valor, numeroCasa, ubicacion, telefono, celular, email, codigoCliente);
    }

    /** Copia con otro número de casa (gestor de eventos). */
    Receptor conNumeroCasa(Integer valor) {
        return new Receptor(this, nombreFantasia, direccion, valor, ubicacion, telefono, celular, email, codigoCliente);
    }

    /** Copia con otra ubicación (gestor de eventos). */
    Receptor conUbicacion(Ubicacion valor) {
        return new Receptor(this, nombreFantasia, direccion, numeroCasa, valor, telefono, celular, email, codigoCliente);
    }

    /** Copia con otro teléfono (gestor de eventos). */
    Receptor conTelefono(String valor) {
        return new Receptor(this, nombreFantasia, direccion, numeroCasa, ubicacion, valor, celular, email, codigoCliente);
    }

    /** Copia con otro celular (gestor de eventos). */
    Receptor conCelular(String valor) {
        return new Receptor(this, nombreFantasia, direccion, numeroCasa, ubicacion, telefono, valor, email, codigoCliente);
    }

    /** Copia con otro correo (gestor de eventos). */
    Receptor conEmail(String valor) {
        return new Receptor(this, nombreFantasia, direccion, numeroCasa, ubicacion, telefono, celular, valor, codigoCliente);
    }

    /** Copia con otro código de cliente (gestor de eventos). */
    Receptor conCodigoCliente(String valor) {
        return new Receptor(this, nombreFantasia, direccion, numeroCasa, ubicacion, telefono, celular, email, valor);
    }

    /**
     * Empieza un receptor contribuyente ({@code iNatRec} = 1).
     *
     * @param ruc el RUC ({@code dRucRec}; D205), sin DV ni guion; no se parte.
     * @param tipo el tipo de contribuyente ({@code iTiContRec}; D206).
     * @param razonSocial la razón social ({@code dNomRec}; JBS-D-45).
     * @return el <i>builder</i>.
     */
    public static Builder contribuyente(String ruc, TiTipCont tipo, String razonSocial) {
        Builder b = new Builder(true);
        b.ruc = Valores.texto(ruc);
        b.tipoContribuyente = b.carga.enumerado("tipoContribuyente", tipo);
        b.razonSocial = Valores.texto(razonSocial);
        return b;
    }

    /**
     * Empieza un receptor contribuyente con el código del tipo de contribuyente (N2). Un código que no existe es un
     * valor no admitido.
     *
     * @param ruc el RUC ({@code dRucRec}), sin DV ni guion; no se parte.
     * @param tipo el código del tipo de contribuyente ({@code iTiContRec}).
     * @param razonSocial la razón social ({@code dNomRec}).
     * @return el <i>builder</i>.
     */
    public static Builder contribuyente(String ruc, Integer tipo, String razonSocial) {
        Builder b = new Builder(true);
        b.ruc = Valores.texto(ruc);
        b.tipoContribuyente = b.carga.codigo("tipoContribuyente", TiTipCont.values(), tipo, TiTipCont::getVal);
        b.razonSocial = Valores.texto(razonSocial);
        return b;
    }

    /**
     * Empieza un receptor no contribuyente ({@code iNatRec} = 2). Con el tipo innominado completa, en lo que venga
     * nulo, lo mismo que {@link #innominado()} (D30); un número o un nombre distinto se conserva y lo informa la
     * validación (JBS-D-44, JBS-D-46).
     *
     * @param tipoDocumento el tipo de documento ({@code iTipIDRec}; D208).
     * @param numero el número de documento ({@code dNumIDRec}; D210); nulo vale en B2F.
     * @param nombre el nombre ({@code dNomRec}; JBS-D-45).
     * @return el <i>builder</i>.
     */
    public static Builder noContribuyente(TiTipDocRec tipoDocumento, String numero, String nombre) {
        Builder b = new Builder(false);
        b.tipoDocumento = b.carga.enumerado("tipoDocumento", tipoDocumento);
        return b.conDocumento(numero, nombre);
    }

    /**
     * Empieza un receptor no contribuyente con el código del tipo de documento (N2). Un código que no existe es un
     * valor no admitido; el código 5 (innominado) completa lo mismo que {@link #innominado()} en lo que venga nulo.
     *
     * @param tipoDocumento el código del tipo de documento ({@code iTipIDRec}).
     * @param numero el número de documento ({@code dNumIDRec}).
     * @param nombre el nombre ({@code dNomRec}).
     * @return el <i>builder</i>.
     */
    public static Builder noContribuyente(Integer tipoDocumento, String numero, String nombre) {
        Builder b = new Builder(false);
        b.tipoDocumento = b.carga.codigo("tipoDocumento", TiTipDocRec.values(), tipoDocumento, TiTipDocRec::getVal);
        return b.conDocumento(numero, nombre);
    }

    /**
     * Empieza un receptor innominado: no contribuyente, tipo de documento innominado, número «0», nombre
     * «Sin Nombre», tipo de operación B2C y país {@code PRY} (D30). Se pueden cambiar después; un valor que no
     * corresponde lo informa la validación (D208f, D203).
     *
     * @return el <i>builder</i>.
     */
    public static Builder innominado() {
        return noContribuyente(TiTipDocRec.INNOMINADO, null, null);
    }

    /**
     * Devuelve si el receptor es contribuyente ({@code iNatRec} = 1) o no ({@code iNatRec} = 2).
     *
     * @return {@code true} si es contribuyente.
     */
    public boolean isContribuyente() {
        return contribuyente;
    }

    /**
     * Devuelve el RUC ({@code dRucRec}), sin DV.
     *
     * @return el RUC, o {@code null} si no se cargó.
     */
    public String getRuc() {
        return ruc;
    }

    /**
     * Devuelve el DV ({@code dDVRec}): el cargado o, en el contribuyente, el calculado sobre el RUC (D29, D40).
     *
     * @return el DV, o {@code null} si no hay o no es admitido.
     */
    public Integer getDv() {
        return dv;
    }

    /**
     * Devuelve el tipo de contribuyente ({@code iTiContRec}).
     *
     * @return el tipo, o {@code null} si no se cargó o no es admitido.
     */
    public TiTipCont getTipoContribuyente() {
        return tipoContribuyente;
    }

    /**
     * Devuelve el tipo de documento del no contribuyente ({@code iTipIDRec}).
     *
     * @return el tipo, o {@code null} si no se cargó o no es admitido.
     */
    public TiTipDocRec getTipoDocumento() {
        return tipoDocumento;
    }

    /**
     * Devuelve la descripción del tipo de documento ({@code dDTipIDRec}).
     *
     * @return la descripción, o {@code null} si no se cargó.
     */
    public String getDescripcionTipoDocumento() {
        return descripcionTipoDocumento;
    }

    /**
     * Devuelve el número de documento del no contribuyente ({@code dNumIDRec}).
     *
     * @return el número, o {@code null} si no se cargó.
     */
    public String getNumeroDocumento() {
        return numeroDocumento;
    }

    /**
     * Devuelve la razón social o, en el no contribuyente, el nombre ({@code dNomRec}).
     *
     * @return el nombre, o {@code null} si no se cargó.
     */
    public String getRazonSocial() {
        return razonSocial;
    }

    /**
     * Devuelve el nombre de fantasía ({@code dNomFanRec}).
     *
     * @return el nombre, o {@code null} si no se cargó.
     */
    public String getNombreFantasia() {
        return nombreFantasia;
    }

    /**
     * Devuelve el tipo de operación ({@code iTiOpe}).
     *
     * @return el tipo, o {@code null} si no se cargó o no es admitido.
     */
    public TiTiOpe getTipoOperacion() {
        return tipoOperacion;
    }

    /**
     * Devuelve el país ({@code cPaisRec}): el cargado o, en el contribuyente y el innominado, {@code PRY} (D40).
     *
     * @return el país, o {@code null} si no hay o no es admitido.
     */
    public PaisType getPais() {
        return pais;
    }

    /**
     * Devuelve la dirección ({@code dDirRec}).
     *
     * @return la dirección, o {@code null} si no se cargó.
     */
    public String getDireccion() {
        return direccion;
    }

    /**
     * Devuelve el número de casa ({@code dNumCasRec}). Sin número, la librería escribe 0 al convertir (D28).
     *
     * @return el número, o {@code null} si no se cargó.
     */
    public Integer getNumeroCasa() {
        return numeroCasa;
    }

    /**
     * Devuelve la ubicación del domicilio ({@code cDepRec}, {@code cDisRec}, {@code cCiuRec} y sus descripciones).
     *
     * @return la ubicación, o {@code null} si no se cargó.
     */
    public Ubicacion getUbicacion() {
        return ubicacion;
    }

    /**
     * Devuelve el teléfono ({@code dTelRec}).
     *
     * @return el teléfono, o {@code null} si no se cargó.
     */
    public String getTelefono() {
        return telefono;
    }

    /**
     * Devuelve el celular ({@code dCelRec}).
     *
     * @return el celular, o {@code null} si no se cargó.
     */
    public String getCelular() {
        return celular;
    }

    /**
     * Devuelve el correo electrónico ({@code dEmailRec}).
     *
     * @return el correo, o {@code null} si no se cargó.
     */
    public String getEmail() {
        return email;
    }

    /**
     * Devuelve el código del cliente ({@code dCodCliente}).
     *
     * @return el código, o {@code null} si no se cargó.
     */
    public String getCodigoCliente() {
        return codigoCliente;
    }

    /**
     * Devuelve los valores no admitidos (D26) del receptor y de su ubicación ({@code ubicacion.distrito}), con el
     * valor original.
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
        if (!(o instanceof Receptor)) {
            return false;
        }
        Receptor r = (Receptor) o;
        return contribuyente == r.contribuyente && Objects.equals(ruc, r.ruc) && Objects.equals(dv, r.dv)
                && tipoContribuyente == r.tipoContribuyente && tipoDocumento == r.tipoDocumento
                && Objects.equals(descripcionTipoDocumento, r.descripcionTipoDocumento)
                && Objects.equals(numeroDocumento, r.numeroDocumento) && Objects.equals(razonSocial, r.razonSocial)
                && Objects.equals(nombreFantasia, r.nombreFantasia) && tipoOperacion == r.tipoOperacion
                && pais == r.pais && Objects.equals(direccion, r.direccion) && Objects.equals(numeroCasa, r.numeroCasa)
                && Objects.equals(ubicacion, r.ubicacion) && Objects.equals(telefono, r.telefono)
                && Objects.equals(celular, r.celular) && Objects.equals(email, r.email)
                && Objects.equals(codigoCliente, r.codigoCliente) && noAdmitidos.equals(r.noAdmitidos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(contribuyente, ruc, dv, tipoContribuyente, tipoDocumento, descripcionTipoDocumento,
                numeroDocumento, razonSocial, nombreFantasia, tipoOperacion, pais, direccion, numeroCasa, ubicacion,
                telefono, celular, email, codigoCliente, noAdmitidos);
    }

    @Override
    public String toString() {
        return "Receptor[" + (contribuyente ? "contribuyente" : "noContribuyente") + Valores.claves(noAdmitidos) + "]";
    }

    /**
     * <i>Builder</i> de {@link Receptor}. Cada método devuelve el mismo <i>builder</i>; la última llamada gana y
     * {@code null} es «no cargado». Un {@code null} literal en un método con varias firmas no compila: se pasa una
     * variable tipada. No es seguro entre hilos; cada {@link #build()} da un objeto independiente.
     */
    public static final class Builder {
        private final Carga carga = new Carga();
        private final boolean contribuyente;
        private String ruc;
        private Integer dv;
        private TiTipCont tipoContribuyente;
        private TiTipDocRec tipoDocumento;
        private String descripcionTipoDocumento;
        private String numeroDocumento;
        private String razonSocial;
        private String nombreFantasia;
        private TiTiOpe tipoOperacion;
        private PaisType pais;
        private String direccion;
        private Integer numeroCasa;
        private Ubicacion ubicacion;
        private String telefono;
        private String celular;
        private String email;
        private String codigoCliente;

        private Builder(boolean contribuyente) {
            this.contribuyente = contribuyente;
        }

        /** Carga el documento del no contribuyente y, si es innominado, completa lo que venga nulo (D30). */
        private Builder conDocumento(String numero, String nombre) {
            this.numeroDocumento = Valores.texto(numero);
            this.razonSocial = Valores.texto(nombre);
            if (tipoDocumento == TiTipDocRec.INNOMINADO) {
                if (numeroDocumento == null) {
                    numeroDocumento = NUMERO_INNOMINADO;
                }
                if (razonSocial == null) {
                    razonSocial = NOMBRE_INNOMINADO;
                }
                tipoOperacion = TiTiOpe.B2C;
                pais = PaisType.PRY;
            }
            return this;
        }

        /**
         * Carga el DV ({@code dDVRec}), solo en el contribuyente. Sin cargar, lo calcula {@link #build()}; cargado,
         * pasa tal cual y, si está mal, lo informa la validación (D207).
         *
         * @param dv el DV; uno que no cabe en un {@code short} es un valor no admitido.
         * @return este <i>builder</i>.
         */
        public Builder dv(Integer dv) {
            this.dv = carga.corto("dv", dv);
            return this;
        }

        /**
         * Carga el tipo de operación ({@code iTiOpe}; obligatorio, JBS-D-41).
         *
         * @param tipo el tipo.
         * @return este <i>builder</i>.
         */
        public Builder tipoOperacion(TiTiOpe tipo) {
            this.tipoOperacion = carga.enumerado("tipoOperacion", tipo);
            return this;
        }

        /**
         * Carga el tipo de operación con su código del MT (N2). Un código que no existe es un valor no admitido.
         *
         * @param tipo el código.
         * @return este <i>builder</i>.
         */
        public Builder tipoOperacion(Integer tipo) {
            this.tipoOperacion = carga.codigo("tipoOperacion", TiTiOpe.values(), tipo, TiTiOpe::getVal);
            return this;
        }

        /**
         * Carga el país ({@code cPaisRec}; JBS-D-42). Sin cargar, en el contribuyente es {@code PRY} (D40).
         *
         * @param pais el país.
         * @return este <i>builder</i>.
         */
        public Builder pais(PaisType pais) {
            this.pais = carga.enumerado("pais", pais);
            return this;
        }

        /**
         * Carga el país con su código del MT ({@code "PRY"}), con {@code trim()} y sin distinguir mayúsculas (N2). Un
         * código que no existe es un valor no admitido y no recibe {@code PRY}.
         *
         * @param pais el código del país.
         * @return este <i>builder</i>.
         */
        public Builder pais(String pais) {
            this.pais = carga.codigo("pais", PaisType.values(), pais);
            return this;
        }

        /**
         * Carga la descripción del tipo de documento ({@code dDTipIDRec}; con el código 9, D209a).
         *
         * @param texto la descripción.
         * @return este <i>builder</i>.
         */
        public Builder descripcionTipoDocumento(String texto) {
            this.descripcionTipoDocumento = Valores.texto(texto);
            return this;
        }

        /**
         * Carga el nombre de fantasía ({@code dNomFanRec}).
         *
         * @param nombre el nombre.
         * @return este <i>builder</i>.
         */
        public Builder nombreFantasia(String nombre) {
            this.nombreFantasia = Valores.texto(nombre);
            return this;
        }

        /**
         * Carga la dirección ({@code dDirRec}; obligatoria en la remisión o en B2F, D213). El número de casa va aparte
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
         * Carga el número de casa ({@code dNumCasRec}). Sin número, la librería escribe 0 (D28).
         *
         * @param numero el número.
         * @return este <i>builder</i>.
         */
        public Builder numeroCasa(Integer numero) {
            this.numeroCasa = carga.entero("numeroCasa", numero);
            return this;
        }

        /**
         * Carga la ubicación del domicilio (con dirección, aviso JBS-D-49 si falta).
         *
         * @param ubicacion la ubicación.
         * @return este <i>builder</i>.
         */
        public Builder ubicacion(Ubicacion ubicacion) {
            this.ubicacion = ubicacion;
            return this;
        }

        /**
         * Carga el teléfono ({@code dTelRec}).
         *
         * @param telefono el teléfono.
         * @return este <i>builder</i>.
         */
        public Builder telefono(String telefono) {
            this.telefono = Valores.texto(telefono);
            return this;
        }

        /**
         * Carga el celular ({@code dCelRec}).
         *
         * @param celular el celular.
         * @return este <i>builder</i>.
         */
        public Builder celular(String celular) {
            this.celular = Valores.texto(celular);
            return this;
        }

        /**
         * Carga el correo electrónico ({@code dEmailRec}).
         *
         * @param email el correo.
         * @return este <i>builder</i>.
         */
        public Builder email(String email) {
            this.email = Valores.texto(email);
            return this;
        }

        /**
         * Carga el código del cliente ({@code dCodCliente}).
         *
         * @param codigo el código.
         * @return este <i>builder</i>.
         */
        public Builder codigoCliente(String codigo) {
            this.codigoCliente = Valores.texto(codigo);
            return this;
        }

        /**
         * Construye el receptor; en el contribuyente, con el DV calculado y {@code PRY} si no se cargaron. No valida
         * ni lanza por contenido.
         *
         * @return el receptor.
         */
        public Receptor build() {
            return new Receptor(this);
        }
    }
}
