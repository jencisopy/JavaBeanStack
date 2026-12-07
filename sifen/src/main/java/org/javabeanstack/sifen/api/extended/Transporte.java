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

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.javabeanstack.sifen.Provisional;
import org.javabeanstack.sifen.core.types.PaisType;
import org.javabeanstack.sifen.core.types.TcCondNeg;
import org.javabeanstack.sifen.core.types.TiModTrans;
import org.javabeanstack.sifen.core.types.TiRespFlete;
import org.javabeanstack.sifen.core.types.TiTTrans;

/**
 * El transporte de la mercadería ({@code gTransp}) en la entrada neutra: modalidad, responsable
 * del flete, tipo de transporte, fechas del traslado, local de salida, locales de entrega, vehículos y transportista.
 *
 * <p>El mismo tipo sirve a la nota de remisión, donde es obligatorio (E900), y a la factura, donde es opcional (O2,
 * D24): el conversor crea {@code gTransp} con el mismo código en cualquier tipo de documento (S9). Inmutable y apto para
 * compartir entre hilos; se arma con {@code create(...)} y su {@link Builder}. {@code entrega(...)} y
 * {@code vehiculo(...)} acumulan; {@code salida(...)} y {@code transportista(...)}, como los demás, guardan la última
 * llamada.</p>
 *
 * <p>Un código desconocido es un valor no admitido ({@link #getValoresNoAdmitidos()}, D26); el mapa reúne también los
 * de sus objetos, con la ruta ({@code salida.numeroCasa}, {@code entregas[0].ubicacion.distrito},
 * {@code vehiculos[1].tipoIdentificacion}, {@code transportista.dv}). Su {@code toString} muestra la modalidad.</p>
 *
 * <p>Un {@code null} literal en un método con varias firmas no compila: se pasa una variable tipada.</p>
 */
@Provisional
public final class Transporte {
    private final TiModTrans modalidad;
    private final TiRespFlete responsableFlete;
    private final TiTTrans tipo;
    private final TcCondNeg condicionNegociacion;
    private final String numeroManifiesto;
    private final String numeroDespacho;
    private final LocalDate inicioTraslado;
    private final LocalDate finTraslado;
    private final PaisType paisDestino;
    private final Local salida;
    private final List<Local> entregas;
    private final List<Vehiculo> vehiculos;
    private final Transportista transportista;
    private final Map<String, String> noAdmitidos;

    private Transporte(Builder b) {
        this.modalidad = b.modalidad;
        this.responsableFlete = b.responsableFlete;
        this.tipo = b.tipo;
        this.condicionNegociacion = b.condicionNegociacion;
        this.numeroManifiesto = b.numeroManifiesto;
        this.numeroDespacho = b.numeroDespacho;
        this.inicioTraslado = b.inicioTraslado;
        this.finTraslado = b.finTraslado;
        this.paisDestino = b.paisDestino;
        this.salida = b.salida;
        this.entregas = Valores.lista(b.entregas);
        this.vehiculos = Valores.lista(b.vehiculos);
        this.transportista = b.transportista;
        Map<String, String> todos = new LinkedHashMap<>(b.carga.mapa());
        if (salida != null) {
            Valores.conPrefijo(todos, "salida", salida.getValoresNoAdmitidos());
        }
        for (int i = 0; i < entregas.size(); i++) {
            Valores.conPrefijo(todos, "entregas[" + i + "]", entregas.get(i).getValoresNoAdmitidos());
        }
        for (int i = 0; i < vehiculos.size(); i++) {
            Valores.conPrefijo(todos, "vehiculos[" + i + "]", vehiculos.get(i).getValoresNoAdmitidos());
        }
        if (transportista != null) {
            Valores.conPrefijo(todos, "transportista", transportista.getValoresNoAdmitidos());
        }
        this.noAdmitidos = Valores.mapa(todos);
    }

    /**
     * Copia del transporte con otro local de salida y otras entregas, para el gestor de eventos (diseño, «Orden dentro
     * de {@code build()}», paso 4): los locales rearmados solo cambian el teléfono, así que los valores no admitidos
     * pasan tal cual, como todo lo demás.
     */
    private Transporte(Transporte o, Local salida, List<Local> entregas) {
        this.modalidad = o.modalidad;
        this.responsableFlete = o.responsableFlete;
        this.tipo = o.tipo;
        this.condicionNegociacion = o.condicionNegociacion;
        this.numeroManifiesto = o.numeroManifiesto;
        this.numeroDespacho = o.numeroDespacho;
        this.inicioTraslado = o.inicioTraslado;
        this.finTraslado = o.finTraslado;
        this.paisDestino = o.paisDestino;
        this.salida = salida;
        this.entregas = List.copyOf(entregas);
        this.vehiculos = o.vehiculos;
        this.transportista = o.transportista;
        this.noAdmitidos = o.noAdmitidos;
    }

    /** Copia con otro local de salida (gestor de eventos). */
    Transporte conSalida(Local valor) {
        return new Transporte(this, valor, entregas);
    }

    /** Copia con otro local de entrega en la posición {@code indice} (gestor de eventos). */
    Transporte conEntrega(int indice, Local valor) {
        List<Local> l = new ArrayList<>(entregas);
        l.set(indice, valor);
        return new Transporte(this, salida, l);
    }

    /**
     * Empieza un transporte.
     *
     * @param modalidad la modalidad ({@code iModTrans}; obligatoria, JBS-E-147).
     * @param responsableFlete el responsable del flete ({@code iRespFlete}; obligatorio, JBS-E-148).
     * @return el <i>builder</i>.
     */
    public static Builder create(TiModTrans modalidad, TiRespFlete responsableFlete) {
        Builder b = new Builder();
        b.modalidad = b.carga.enumerado("modalidad", modalidad);
        b.responsableFlete = b.carga.enumerado("responsableFlete", responsableFlete);
        return b;
    }

    /**
     * Empieza un transporte con los códigos del MT (N2). Un código que no existe es un valor no admitido.
     *
     * @param modalidad el código de la modalidad ({@code iModTrans}).
     * @param responsableFlete el código del responsable del flete ({@code iRespFlete}).
     * @return el <i>builder</i>.
     */
    public static Builder create(Integer modalidad, Integer responsableFlete) {
        Builder b = new Builder();
        b.modalidad = b.carga.codigo("modalidad", TiModTrans.values(), modalidad, TiModTrans::getVal);
        b.responsableFlete = b.carga.codigo("responsableFlete", TiRespFlete.values(), responsableFlete,
                TiRespFlete::getVal);
        return b;
    }

    /**
     * Devuelve la modalidad ({@code iModTrans}).
     *
     * @return la modalidad, o {@code null} si no se cargó o no es admitida.
     */
    public TiModTrans getModalidad() {
        return modalidad;
    }

    /**
     * Devuelve el responsable del flete ({@code iRespFlete}).
     *
     * @return el responsable, o {@code null} si no se cargó o no es admitido.
     */
    public TiRespFlete getResponsableFlete() {
        return responsableFlete;
    }

    /**
     * Devuelve el tipo de transporte ({@code iTipTrans}).
     *
     * @return el tipo, o {@code null} si no se cargó o no es admitido.
     */
    public TiTTrans getTipo() {
        return tipo;
    }

    /**
     * Devuelve la condición de la negociación ({@code cCondNeg}, Incoterm).
     *
     * @return la condición, o {@code null} si no se cargó o no es admitida.
     */
    public TcCondNeg getCondicionNegociacion() {
        return condicionNegociacion;
    }

    /**
     * Devuelve el número de manifiesto ({@code dNuManif}).
     *
     * @return el número, o {@code null} si no se cargó.
     */
    public String getNumeroManifiesto() {
        return numeroManifiesto;
    }

    /**
     * Devuelve el número de despacho de importación ({@code dNuDespImp}).
     *
     * @return el número, o {@code null} si no se cargó.
     */
    public String getNumeroDespacho() {
        return numeroDespacho;
    }

    /**
     * Devuelve la fecha de inicio del traslado ({@code dIniTras}).
     *
     * @return la fecha, o {@code null} si no se cargó.
     */
    public LocalDate getInicioTraslado() {
        return inicioTraslado;
    }

    /**
     * Devuelve la fecha de fin del traslado ({@code dFinTras}).
     *
     * @return la fecha, o {@code null} si no se cargó.
     */
    public LocalDate getFinTraslado() {
        return finTraslado;
    }

    /**
     * Devuelve el país de destino ({@code cPaisDest}).
     *
     * @return el país, o {@code null} si no se cargó o no es admitido.
     */
    public PaisType getPaisDestino() {
        return paisDestino;
    }

    /**
     * Devuelve el local de salida ({@code gCamSal}).
     *
     * @return el local, o {@code null} si no se cargó.
     */
    public Local getSalida() {
        return salida;
    }

    /**
     * Devuelve los locales de entrega ({@code gCamEnt}), en el orden de carga.
     *
     * @return una lista inmodificable; vacía si no hay ninguno.
     */
    public List<Local> getEntregas() {
        return entregas;
    }

    /**
     * Devuelve los vehículos ({@code gVehTras}), en el orden de carga.
     *
     * @return una lista inmodificable; vacía si no hay ninguno.
     */
    public List<Vehiculo> getVehiculos() {
        return vehiculos;
    }

    /**
     * Devuelve el transportista ({@code gCamTrans}).
     *
     * @return el transportista, o {@code null} si no se cargó.
     */
    public Transportista getTransportista() {
        return transportista;
    }

    /**
     * Devuelve los valores no admitidos (D26) del transporte y de sus objetos, con la ruta ({@code modalidad},
     * {@code salida.numeroCasa}, {@code entregas[0].ubicacion.distrito}, {@code transportista.dv}) y el valor original.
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
        if (!(o instanceof Transporte)) {
            return false;
        }
        Transporte t = (Transporte) o;
        return modalidad == t.modalidad && responsableFlete == t.responsableFlete && tipo == t.tipo
                && condicionNegociacion == t.condicionNegociacion && Objects.equals(numeroManifiesto, t.numeroManifiesto)
                && Objects.equals(numeroDespacho, t.numeroDespacho) && Objects.equals(inicioTraslado, t.inicioTraslado)
                && Objects.equals(finTraslado, t.finTraslado) && paisDestino == t.paisDestino
                && Objects.equals(salida, t.salida) && entregas.equals(t.entregas) && vehiculos.equals(t.vehiculos)
                && Objects.equals(transportista, t.transportista) && noAdmitidos.equals(t.noAdmitidos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(modalidad, responsableFlete, tipo, condicionNegociacion, numeroManifiesto, numeroDespacho,
                inicioTraslado, finTraslado, paisDestino, salida, entregas, vehiculos, transportista, noAdmitidos);
    }

    @Override
    public String toString() {
        return "Transporte[modalidad=" + Valores.nombre(modalidad) + Valores.claves(noAdmitidos) + "]";
    }

    /**
     * <i>Builder</i> de {@link Transporte}. Cada método devuelve el mismo <i>builder</i>; la última llamada gana y
     * {@code null} es «no cargado». {@code entrega(...)} y {@code vehiculo(...)} acumulan y un {@code null} se ignora.
     * Un {@code null} literal en un método con varias firmas no compila: se pasa una variable tipada. No es seguro
     * entre hilos; cada {@link #build()} da un objeto independiente.
     */
    public static final class Builder {
        private final Carga carga = new Carga();
        private final List<Local> entregas = new ArrayList<>();
        private final List<Vehiculo> vehiculos = new ArrayList<>();
        private TiModTrans modalidad;
        private TiRespFlete responsableFlete;
        private TiTTrans tipo;
        private TcCondNeg condicionNegociacion;
        private String numeroManifiesto;
        private String numeroDespacho;
        private LocalDate inicioTraslado;
        private LocalDate finTraslado;
        private PaisType paisDestino;
        private Local salida;
        private Transportista transportista;

        private Builder() {
        }

        /**
         * Carga el tipo de transporte ({@code iTipTrans}; en la remisión, E901).
         *
         * @param tipo el tipo.
         * @return este <i>builder</i>.
         */
        public Builder tipo(TiTTrans tipo) {
            this.tipo = carga.enumerado("tipo", tipo);
            return this;
        }

        /**
         * Carga el tipo de transporte con su código del MT (N2). Un código que no existe es un valor no admitido.
         *
         * @param tipo el código.
         * @return este <i>builder</i>.
         */
        public Builder tipo(Integer tipo) {
            this.tipo = carga.codigo("tipo", TiTTrans.values(), tipo, TiTTrans::getVal);
            return this;
        }

        /**
         * Carga la condición de la negociación ({@code cCondNeg}, Incoterm).
         *
         * @param condicion la condición.
         * @return este <i>builder</i>.
         */
        public Builder condicionNegociacion(TcCondNeg condicion) {
            this.condicionNegociacion = carga.enumerado("condicionNegociacion", condicion);
            return this;
        }

        /**
         * Carga la condición de la negociación con su código del MT ({@code "FOB"}), con {@code trim()} y sin
         * distinguir mayúsculas (N2). Un código que no existe es un valor no admitido.
         *
         * @param condicion el código.
         * @return este <i>builder</i>.
         */
        public Builder condicionNegociacion(String condicion) {
            this.condicionNegociacion = carga.codigo("condicionNegociacion", TcCondNeg.values(), condicion);
            return this;
        }

        /**
         * Carga el número de manifiesto ({@code dNuManif}).
         *
         * @param numero el número.
         * @return este <i>builder</i>.
         */
        public Builder numeroManifiesto(String numero) {
            this.numeroManifiesto = Valores.texto(numero);
            return this;
        }

        /**
         * Carga el número de despacho de importación ({@code dNuDespImp}; con el motivo de traslado 5, JBS-E-150).
         *
         * @param numero el número.
         * @return este <i>builder</i>.
         */
        public Builder numeroDespacho(String numero) {
            this.numeroDespacho = Valores.texto(numero);
            return this;
        }

        /**
         * Carga las fechas del traslado ({@code dIniTras}, {@code dFinTras}; en la remisión, E909 y E910).
         *
         * @param inicio la fecha de inicio ({@code inicioTraslado}). Una fecha con año fuera de 1 a 9999 no se carga:
         *        queda como valor no admitido (DA16).
         * @param fin la fecha de fin ({@code finTraslado}). Una fecha con año fuera de 1 a 9999 no se carga: queda
         *        como valor no admitido (DA16).
         * @return este <i>builder</i>.
         */
        public Builder traslado(LocalDate inicio, LocalDate fin) {
            this.inicioTraslado = carga.fecha("inicioTraslado", inicio);
            this.finTraslado = carga.fecha("finTraslado", fin);
            return this;
        }

        /**
         * Carga el país de destino ({@code cPaisDest}).
         *
         * @param pais el país.
         * @return este <i>builder</i>.
         */
        public Builder paisDestino(PaisType pais) {
            this.paisDestino = carga.enumerado("paisDestino", pais);
            return this;
        }

        /**
         * Carga el país de destino con su código del MT ({@code "BRA"}), con {@code trim()} y sin distinguir mayúsculas
         * (N2). Un código que no existe es un valor no admitido.
         *
         * @param pais el código del país.
         * @return este <i>builder</i>.
         */
        public Builder paisDestino(String pais) {
            this.paisDestino = carga.codigo("paisDestino", PaisType.values(), pais);
            return this;
        }

        /**
         * Carga el local de salida ({@code gCamSal}; en la remisión, E920).
         *
         * @param local el local.
         * @return este <i>builder</i>.
         */
        public Builder salida(Local local) {
            this.salida = local;
            return this;
        }

        /**
         * Agrega un local de entrega ({@code gCamEnt}; en la remisión, de 1 a 99, E940). Acumula; {@code null} se
         * ignora.
         *
         * @param local el local.
         * @return este <i>builder</i>.
         */
        public Builder entrega(Local local) {
            if (local != null) {
                entregas.add(local);
            }
            return this;
        }

        /**
         * Agrega un vehículo ({@code gVehTras}; en la remisión, E960, hasta 4, JBS-E-172). Acumula; {@code null} se
         * ignora.
         *
         * @param vehiculo el vehículo.
         * @return este <i>builder</i>.
         */
        public Builder vehiculo(Vehiculo vehiculo) {
            if (vehiculo != null) {
                vehiculos.add(vehiculo);
            }
            return this;
        }

        /**
         * Carga el transportista ({@code gCamTrans}; en la remisión, E980).
         *
         * @param transportista el transportista.
         * @return este <i>builder</i>.
         */
        public Builder transportista(Transportista transportista) {
            this.transportista = transportista;
            return this;
        }

        /**
         * Construye el transporte. No valida ni lanza por contenido.
         *
         * @return el transporte.
         */
        public Transporte build() {
            return new Transporte(this);
        }
    }
}
