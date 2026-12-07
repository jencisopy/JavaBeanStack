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

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.javabeanstack.sifen.Provisional;
import org.javabeanstack.sifen.core.types.TTipReg;
import org.javabeanstack.sifen.core.types.TiTipCont;

/**
 * El emisor del documento ({@code gEmis}) en la entrada neutra: RUC, DV, tipo de contribuyente,
 * régimen, nombres, dirección, ubicación, contacto, sucursal y actividades económicas.
 *
 * <p>Se arma <b>una vez por empresa</b> con {@link #create()} y su {@link Builder}, y se comparte entre documentos e
 * hilos: es inmutable. El RUC va sin DV ni guion y no se parte; el DV, si no se carga, lo calcula {@code build()} y
 * {@link #getDv()} lo devuelve (D29, D40). Un código desconocido o un número que no cabe en el modelo es un valor no
 * admitido ({@link #getValoresNoAdmitidos()}, D26). Su {@code toString} no muestra datos del emisor.</p>
 */
@Provisional
public final class Emisor {
    private final String ruc;
    private final Integer dv;
    private final TiTipCont tipoContribuyente;
    private final TTipReg tipoRegimen;
    private final String razonSocial;
    private final String nombreFantasia;
    private final String direccion;
    private final Integer numeroCasa;
    private final String complementoDireccion1;
    private final String complementoDireccion2;
    private final Ubicacion ubicacion;
    private final String telefono;
    private final String email;
    private final String sucursal;
    private final List<ActividadEconomica> actividades;
    private final Map<String, String> noAdmitidos;

    private Emisor(Builder b) {
        this.ruc = b.ruc;
        this.dv = b.dv == null && !b.carga.esNoAdmitido("dv") ? Valores.dv(b.ruc) : b.dv;
        this.tipoContribuyente = b.tipoContribuyente;
        this.tipoRegimen = b.tipoRegimen;
        this.razonSocial = b.razonSocial;
        this.nombreFantasia = b.nombreFantasia;
        this.direccion = b.direccion;
        this.numeroCasa = b.numeroCasa;
        this.complementoDireccion1 = b.complementoDireccion1;
        this.complementoDireccion2 = b.complementoDireccion2;
        this.ubicacion = b.ubicacion;
        this.telefono = b.telefono;
        this.email = b.email;
        this.sucursal = b.sucursal;
        this.actividades = Valores.lista(b.actividades);
        Map<String, String> todos = new LinkedHashMap<>(b.carga.mapa());
        if (ubicacion != null) {
            Valores.conPrefijo(todos, "ubicacion", ubicacion.getValoresNoAdmitidos());
        }
        this.noAdmitidos = Valores.mapa(todos);
    }

    /**
     * Copia del emisor con los campos del techo del gestor de eventos cambiados (diseño, «Orden dentro de
     * {@code build()}», paso 4). Lo demás pasa tal cual, sin recalcular: el DV y los valores no admitidos ya resueltos
     * (los cuatro campos son textos, que nunca son valores no admitidos).
     */
    private Emisor(Emisor o, String nombreFantasia, String complementoDireccion1, String complementoDireccion2,
            String sucursal) {
        this.ruc = o.ruc;
        this.dv = o.dv;
        this.tipoContribuyente = o.tipoContribuyente;
        this.tipoRegimen = o.tipoRegimen;
        this.razonSocial = o.razonSocial;
        this.nombreFantasia = nombreFantasia;
        this.direccion = o.direccion;
        this.numeroCasa = o.numeroCasa;
        this.complementoDireccion1 = complementoDireccion1;
        this.complementoDireccion2 = complementoDireccion2;
        this.ubicacion = o.ubicacion;
        this.telefono = o.telefono;
        this.email = o.email;
        this.sucursal = sucursal;
        this.actividades = o.actividades;
        this.noAdmitidos = o.noAdmitidos;
    }

    /** Copia con otro nombre de fantasía (gestor de eventos). */
    Emisor conNombreFantasia(String valor) {
        return new Emisor(this, valor, complementoDireccion1, complementoDireccion2, sucursal);
    }

    /** Copia con otro primer complemento de la dirección (gestor de eventos). */
    Emisor conComplementoDireccion1(String valor) {
        return new Emisor(this, nombreFantasia, valor, complementoDireccion2, sucursal);
    }

    /** Copia con otro segundo complemento de la dirección (gestor de eventos). */
    Emisor conComplementoDireccion2(String valor) {
        return new Emisor(this, nombreFantasia, complementoDireccion1, valor, sucursal);
    }

    /** Copia con otra sucursal (gestor de eventos). */
    Emisor conSucursal(String valor) {
        return new Emisor(this, nombreFantasia, complementoDireccion1, complementoDireccion2, valor);
    }

    /**
     * Empieza un emisor.
     *
     * @return el <i>builder</i>, sin datos.
     */
    public static Builder create() {
        return new Builder();
    }

    /**
     * Devuelve el RUC del emisor ({@code dRucEm}), sin DV.
     *
     * @return el RUC, o {@code null} si no se cargó.
     */
    public String getRuc() {
        return ruc;
    }

    /**
     * Devuelve el DV del emisor ({@code dDVEmi}): el cargado o, si no se cargó, el calculado sobre el RUC (D29, D40).
     *
     * @return el DV, o {@code null} si no se cargó y el RUC falta o no tiene solo dígitos, o si no es admitido.
     */
    public Integer getDv() {
        return dv;
    }

    /**
     * Devuelve el tipo de contribuyente ({@code iTipCont}).
     *
     * @return el tipo, o {@code null} si no se cargó o no es admitido.
     */
    public TiTipCont getTipoContribuyente() {
        return tipoContribuyente;
    }

    /**
     * Devuelve el tipo de régimen ({@code cTipReg}).
     *
     * @return el régimen, o {@code null} si no se cargó o no es admitido.
     */
    public TTipReg getTipoRegimen() {
        return tipoRegimen;
    }

    /**
     * Devuelve la razón social ({@code dNomEmi}).
     *
     * @return la razón social, o {@code null} si no se cargó.
     */
    public String getRazonSocial() {
        return razonSocial;
    }

    /**
     * Devuelve el nombre de fantasía ({@code dNomFanEmi}).
     *
     * @return el nombre, o {@code null} si no se cargó.
     */
    public String getNombreFantasia() {
        return nombreFantasia;
    }

    /**
     * Devuelve la dirección ({@code dDirEmi}).
     *
     * @return la dirección, o {@code null} si no se cargó.
     */
    public String getDireccion() {
        return direccion;
    }

    /**
     * Devuelve el número de casa ({@code dNumCas}). Sin número, la librería escribe 0 al convertir (D28).
     *
     * @return el número, o {@code null} si no se cargó.
     */
    public Integer getNumeroCasa() {
        return numeroCasa;
    }

    /**
     * Devuelve el primer complemento de la dirección ({@code dCompDir1}).
     *
     * @return el complemento, o {@code null} si no se cargó.
     */
    public String getComplementoDireccion1() {
        return complementoDireccion1;
    }

    /**
     * Devuelve el segundo complemento de la dirección ({@code dCompDir2}).
     *
     * @return el complemento, o {@code null} si no se cargó.
     */
    public String getComplementoDireccion2() {
        return complementoDireccion2;
    }

    /**
     * Devuelve la ubicación del domicilio ({@code cDepEmi}, {@code cDisEmi}, {@code cCiuEmi} y sus descripciones).
     *
     * @return la ubicación, o {@code null} si no se cargó.
     */
    public Ubicacion getUbicacion() {
        return ubicacion;
    }

    /**
     * Devuelve el teléfono ({@code dTelEmi}).
     *
     * @return el teléfono, o {@code null} si no se cargó.
     */
    public String getTelefono() {
        return telefono;
    }

    /**
     * Devuelve el correo electrónico ({@code dEmailE}).
     *
     * @return el correo, o {@code null} si no se cargó.
     */
    public String getEmail() {
        return email;
    }

    /**
     * Devuelve la denominación de la sucursal ({@code dDenSuc}).
     *
     * @return la sucursal, o {@code null} si no se cargó.
     */
    public String getSucursal() {
        return sucursal;
    }

    /**
     * Devuelve las actividades económicas ({@code gActEco}), en el orden de carga.
     *
     * @return una lista inmodificable; vacía si no hay ninguna.
     */
    public List<ActividadEconomica> getActividades() {
        return actividades;
    }

    /**
     * Devuelve los valores no admitidos (D26) del emisor y de su ubicación ({@code ubicacion.distrito}), con el valor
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
        if (!(o instanceof Emisor)) {
            return false;
        }
        Emisor e = (Emisor) o;
        return Objects.equals(ruc, e.ruc) && Objects.equals(dv, e.dv) && tipoContribuyente == e.tipoContribuyente
                && tipoRegimen == e.tipoRegimen && Objects.equals(razonSocial, e.razonSocial)
                && Objects.equals(nombreFantasia, e.nombreFantasia) && Objects.equals(direccion, e.direccion)
                && Objects.equals(numeroCasa, e.numeroCasa)
                && Objects.equals(complementoDireccion1, e.complementoDireccion1)
                && Objects.equals(complementoDireccion2, e.complementoDireccion2)
                && Objects.equals(ubicacion, e.ubicacion) && Objects.equals(telefono, e.telefono)
                && Objects.equals(email, e.email) && Objects.equals(sucursal, e.sucursal)
                && actividades.equals(e.actividades) && noAdmitidos.equals(e.noAdmitidos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ruc, dv, tipoContribuyente, tipoRegimen, razonSocial, nombreFantasia, direccion, numeroCasa,
                complementoDireccion1, complementoDireccion2, ubicacion, telefono, email, sucursal, actividades,
                noAdmitidos);
    }

    @Override
    public String toString() {
        return "Emisor[" + (noAdmitidos.isEmpty() ? "" : "noAdmitidos=" + noAdmitidos.keySet()) + "]";
    }

    /**
     * <i>Builder</i> de {@link Emisor}. Cada método devuelve el mismo <i>builder</i>; la última llamada gana,
     * {@code null} es «no cargado» y los métodos {@code actividad(...)} acumulan. Un {@code null} literal en un
     * método con varias firmas no compila: se pasa una variable tipada. No es seguro entre hilos; cada
     * {@link #build()} da un objeto independiente.
     */
    public static final class Builder {
        private final Carga carga = new Carga();
        private final List<ActividadEconomica> actividades = new ArrayList<>();
        private String ruc;
        private Integer dv;
        private TiTipCont tipoContribuyente;
        private TTipReg tipoRegimen;
        private String razonSocial;
        private String nombreFantasia;
        private String direccion;
        private Integer numeroCasa;
        private String complementoDireccion1;
        private String complementoDireccion2;
        private Ubicacion ubicacion;
        private String telefono;
        private String email;
        private String sucursal;

        private Builder() {
        }

        /**
         * Carga el RUC del emisor ({@code dRucEm}; obligatorio, JBS-D-07), sin DV ni guion. No se parte: un RUC con
         * guion pasa tal cual y lo informa la validación.
         *
         * @param ruc el RUC.
         * @return este <i>builder</i>.
         */
        public Builder ruc(String ruc) {
            this.ruc = Valores.texto(ruc);
            return this;
        }

        /**
         * Carga el DV del emisor ({@code dDVEmi}). Sin cargar, lo calcula {@link #build()}; cargado, pasa tal cual y,
         * si está mal, lo informa la validación (D102).
         *
         * @param dv el DV; uno que no cabe en un {@code short} es un valor no admitido.
         * @return este <i>builder</i>.
         */
        public Builder dv(Integer dv) {
            this.dv = carga.corto("dv", dv);
            return this;
        }

        /**
         * Carga el tipo de contribuyente ({@code iTipCont}; obligatorio, JBS-D-10).
         *
         * @param tipo el tipo.
         * @return este <i>builder</i>.
         */
        public Builder tipoContribuyente(TiTipCont tipo) {
            this.tipoContribuyente = carga.enumerado("tipoContribuyente", tipo);
            return this;
        }

        /**
         * Carga el tipo de contribuyente con su código del MT (N2). Un código que no existe es un valor no admitido.
         *
         * @param tipo el código.
         * @return este <i>builder</i>.
         */
        public Builder tipoContribuyente(Integer tipo) {
            this.tipoContribuyente = carga.codigo("tipoContribuyente", TiTipCont.values(), tipo, TiTipCont::getVal);
            return this;
        }

        /**
         * Carga el tipo de régimen ({@code cTipReg}).
         *
         * @param regimen el régimen.
         * @return este <i>builder</i>.
         */
        public Builder tipoRegimen(TTipReg regimen) {
            this.tipoRegimen = carga.enumerado("tipoRegimen", regimen);
            return this;
        }

        /**
         * Carga el tipo de régimen con su código del MT (N2). Un código que no existe es un valor no admitido.
         *
         * @param regimen el código.
         * @return este <i>builder</i>.
         */
        public Builder tipoRegimen(Integer regimen) {
            this.tipoRegimen = carga.codigo("tipoRegimen", TTipReg.values(), regimen, TTipReg::getVal);
            return this;
        }

        /**
         * Carga la razón social ({@code dNomEmi}; obligatoria, JBS-D-11). En pruebas va la leyenda de D105.
         *
         * @param nombre la razón social.
         * @return este <i>builder</i>.
         */
        public Builder razonSocial(String nombre) {
            this.razonSocial = Valores.texto(nombre);
            return this;
        }

        /**
         * Carga el nombre de fantasía ({@code dNomFanEmi}).
         *
         * @param nombre el nombre.
         * @return este <i>builder</i>.
         */
        public Builder nombreFantasia(String nombre) {
            this.nombreFantasia = Valores.texto(nombre);
            return this;
        }

        /**
         * Carga la dirección ({@code dDirEmi}; obligatoria, JBS-D-15). El número de casa va aparte (D28).
         *
         * @param direccion la dirección.
         * @return este <i>builder</i>.
         */
        public Builder direccion(String direccion) {
            this.direccion = Valores.texto(direccion);
            return this;
        }

        /**
         * Carga el número de casa ({@code dNumCas}). Sin número, la librería escribe 0 (D28).
         *
         * @param numero el número.
         * @return este <i>builder</i>.
         */
        public Builder numeroCasa(Integer numero) {
            this.numeroCasa = carga.entero("numeroCasa", numero);
            return this;
        }

        /**
         * Carga los complementos de la dirección ({@code dCompDir1}, {@code dCompDir2}).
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
         * Carga la ubicación del domicilio (obligatoria, JBS-D-20, JBS-D-23, JBS-D-24).
         *
         * @param ubicacion la ubicación.
         * @return este <i>builder</i>.
         */
        public Builder ubicacion(Ubicacion ubicacion) {
            this.ubicacion = ubicacion;
            return this;
        }

        /**
         * Carga el teléfono ({@code dTelEmi}; obligatorio, JBS-D-26).
         *
         * @param telefono el teléfono.
         * @return este <i>builder</i>.
         */
        public Builder telefono(String telefono) {
            this.telefono = Valores.texto(telefono);
            return this;
        }

        /**
         * Carga el correo electrónico ({@code dEmailE}; obligatorio, JBS-D-28).
         *
         * @param email el correo.
         * @return este <i>builder</i>.
         */
        public Builder email(String email) {
            this.email = Valores.texto(email);
            return this;
        }

        /**
         * Carga la denominación de la sucursal ({@code dDenSuc}).
         *
         * @param nombre la sucursal.
         * @return este <i>builder</i>.
         */
        public Builder sucursal(String nombre) {
            this.sucursal = Valores.texto(nombre);
            return this;
        }

        /**
         * Agrega una actividad económica ({@code gActEco}; de 1 a 9, JBS-D-31). Acumula; {@code null} se ignora.
         *
         * @param actividad la actividad.
         * @return este <i>builder</i>.
         */
        public Builder actividad(ActividadEconomica actividad) {
            if (actividad != null) {
                actividades.add(actividad);
            }
            return this;
        }

        /**
         * Agrega una actividad económica por su código y descripción: atajo de
         * {@code actividad(ActividadEconomica.create(codigo, descripcion))}.
         *
         * @param codigo el código ({@code cActEco}).
         * @param descripcion la descripción ({@code dDesActEco}).
         * @return este <i>builder</i>.
         */
        public Builder actividad(String codigo, String descripcion) {
            return actividad(ActividadEconomica.create(codigo, descripcion));
        }

        /**
         * Construye el emisor, con el DV calculado si no se cargó. No valida ni lanza por contenido.
         *
         * @return el emisor.
         */
        public Emisor build() {
            return new Emisor(this);
        }
    }
}
