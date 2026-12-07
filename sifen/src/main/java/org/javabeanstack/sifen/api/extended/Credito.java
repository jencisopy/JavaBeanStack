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
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.javabeanstack.sifen.Provisional;
import org.javabeanstack.sifen.core.types.CMondT;

/**
 * La operación a crédito ({@code gPagCred}) en la entrada neutra: a plazo o en cuotas, con las cuotas
 * cargadas a mano o generadas, la cantidad de cuotas, su moneda y la entrega inicial.
 *
 * <p>Inmutable y apto para compartir entre hilos; se arma con {@code aPlazo(...)} o {@code enCuotas(...)}, que fijan
 * {@code iCondCred} = 1 o 2, y su {@link Builder}. Se carga en el comprobante con
 * {@code Comprobante.Builder.credito(...)}.</p>
 *
 * <p><b>Cuotas generadas</b> (D22, D34): {@code enCuotas(cantidad, total, primerVencimiento, periodicidad)} guarda
 * los cuatro datos; {@code Comprobante.build()}, que conoce la moneda de la operación, deja en el comprobante un
 * {@code Credito} nuevo con las cuotas resueltas. Cada cuota es el total dividido por la cantidad, truncado a los
 * decimales de la moneda de las cuotas (0 en PYG, 2 en las demás o sin moneda); la última absorbe el resto. La cuota
 * {@code i} (desde 0) vence en {@code primerVencimiento.plus(periodicidad.multipliedBy(i))}. Si falta un dato, la
 * cantidad es menor que 1 o una fecha queda fuera de rango (también un vencimiento con el año fuera de 1 a 9999, DA16),
 * no se genera ninguna; una cantidad mayor que 999 tampoco
 * y queda como valor no admitido en {@code cantidadCuotas}. Las cuotas cargadas con {@code cuota(...)} van después
 * de las generadas.</p>
 *
 * <p><b>Cota de los importes</b> (DA3, precisada por DA9): un importe con más de 18 dígitos enteros o más de 18
 * decimales no se carga: queda como valor no admitido. Rige para todo importe de la entrada, no solo para las cuotas;
 * acá, el total de {@code enCuotas(...)} (en la clave {@code cuotas}, y no genera ninguna cuota), la entrega inicial y
 * el monto de cada cuota, cada uno con su clave. El valor original se guarda tal como se cargó; así un exponente
 * enorme ({@code "1E+100000000"}) no deja el hilo calculando. Un cero con más de 18 decimales ({@code "0E-2000000000"})
 * también queda fuera (M2-11). Un total de 16 a 18 dígitos enteros sigue generando cuotas, aunque ninguna quepa en
 * {@code dMonCuota}: lo informa la validación (JBS-E-55).</p>
 *
 * <p>Bordes del reparto, todos sin lanzar: con una sola cuota, su monto es el total con su escala ({@code 100} y no
 * {@code 100.00} en USD); un total con más decimales que la moneda deja esos decimales en la última cuota (100.005 USD
 * en 3: 33.33, 33.33 y 33.345); un total menor que la cantidad deja cuotas en cero (1 PYG en 3: 0, 0 y 1); un total
 * negativo reparte hacia cero (-100 PYG en 3: -33, -33 y -34); y {@code Period.ZERO} repite el primer vencimiento. La
 * validación informa lo que no corresponda.</p>
 *
 * <p>Valores por omisión que pone {@code Comprobante.build()} y devuelve {@code comprobante.getCredito()} (D40): la moneda
 * de las cuotas es la de la operación y {@code dCuotas} es el tamaño de la lista final, si no se cargaron. Este
 * objeto no cambia.</p>
 *
 * <p><b>Reusar un crédito leído de un comprobante</b> (DA5): el {@code Credito} de {@code comprobante.getCredito()}
 * ya está resuelto para ese documento y conserva su moneda de cuotas, sus decimales y su {@code dCuotas}; si se lo carga en
 * otro comprobante no vuelve a generar las cuotas (si no, se duplicarían). Uno resuelto sin moneda (2 decimales) y
 * reusado en una operación en PYG sigue con 2 decimales. Para otro documento se reusa el {@code Credito} que armó el
 * integrador, no el que se lee del comprobante. La marca de
 * resuelto es interna y no entra en {@code equals} ni {@code hashCode} (I2-05).</p>
 */
@Provisional
public final class Credito {
    /** Máximo de cuotas ({@code dCuotas}, JBS-E-48): el tope de las generadas (E1-21). */
    private static final int MAX_CUOTAS = 999;

    private final boolean enCuotas;
    private final String plazo;
    private final Integer cantidadCuotas;
    private final CMondT monedaCuotas;
    private final BigDecimal entregaInicial;
    private final List<Cuota> cuotas;
    private final boolean cuotasGeneradas;
    private final Integer generarCantidad;
    private final BigDecimal generarTotal;
    private final LocalDate generarPrimerVencimiento;
    private final Period generarPeriodicidad;
    private final String generarNoAdmitida;
    private final boolean resuelto;
    private final Map<String, String> propios;
    private final Map<String, String> noAdmitidos;

    private Credito(Builder b, List<Cuota> cuotas, Integer cantidadCuotas, CMondT monedaCuotas, boolean resuelto) {
        this.enCuotas = b.enCuotas;
        this.plazo = b.plazo;
        this.cantidadCuotas = cantidadCuotas;
        this.monedaCuotas = monedaCuotas;
        this.entregaInicial = b.entregaInicial;
        this.cuotas = Valores.lista(cuotas);
        this.cuotasGeneradas = b.cuotasGeneradas;
        this.generarCantidad = b.generarCantidad;
        this.generarTotal = b.generarTotal;
        this.generarPrimerVencimiento = b.generarPrimerVencimiento;
        this.generarPeriodicidad = b.generarPeriodicidad;
        this.generarNoAdmitida = b.generarNoAdmitida;
        this.resuelto = resuelto;
        this.propios = b.carga.mapa();
        Map<String, String> todos = new LinkedHashMap<>();
        if (generarNoAdmitida != null) {
            todos.put("cantidadCuotas", generarNoAdmitida);
        }
        for (Map.Entry<String, String> e : propios.entrySet()) {
            // DA4: el tope de enCuotas y un n no admitido chocan en la misma clave; se conservan los dos
            todos.merge(e.getKey(), e.getValue(), (tope, n) -> tope + "; " + n);
        }
        for (int i = 0; i < this.cuotas.size(); i++) {
            Valores.conPrefijo(todos, "cuotas[" + i + "]", this.cuotas.get(i).noAdmitidos());
        }
        this.noAdmitidos = Valores.mapa(todos);
    }

    /**
     * Empieza un crédito a plazo ({@code iCondCred} = 1).
     *
     * @param plazo el plazo, en texto libre ({@code dPlazoCre}; E643): «30 días».
     * @return el <i>builder</i>.
     */
    public static Builder aPlazo(String plazo) {
        Builder b = new Builder(false);
        b.plazo = Valores.texto(plazo);
        return b;
    }

    /**
     * Empieza un crédito en cuotas ({@code iCondCred} = 2), con las cuotas cargadas con {@code cuota(...)}.
     *
     * @return el <i>builder</i>.
     */
    public static Builder enCuotas() {
        return new Builder(true);
    }

    /**
     * Empieza un crédito en cuotas ({@code iCondCred} = 2) con cuotas generadas (D22, D34): las resuelve
     * {@code Comprobante.build()}.
     *
     * @param cantidad cuántas cuotas se generan; no fija {@code dCuotas}. Mayor que 999: ninguna, y valor no admitido.
     * @param total el total a repartir; {@code null} no genera ninguna. Un importe con más de 18 dígitos enteros o más de
     *        18 decimales no se carga: queda como valor no admitido en {@code cuotas} y no genera ninguna (DA9).
     * @param primerVencimiento el vencimiento de la primera cuota. Una fecha con año fuera de 1 a 9999 no se carga:
     *        queda como valor no admitido en {@code cuotas} y no genera ninguna (DA16).
     * @param periodicidad el período entre vencimientos ({@code Period.ofMonths(1)}).
     * @return el <i>builder</i>.
     */
    public static Builder enCuotas(Integer cantidad, BigDecimal total, LocalDate primerVencimiento, Period periodicidad) {
        Builder b = new Builder(true);
        return b.generar(cantidad, b.carga.importe("total", total), primerVencimiento, periodicidad);
    }

    /**
     * Empieza un crédito en cuotas con cuotas generadas y el total como texto (N5). Un texto que no es un número, o un
     * número con más de 18 dígitos enteros o más de 18 decimales (DA9), es un valor no admitido ({@code cuotas}) y no
     * genera ninguna.
     *
     * @param cantidad cuántas cuotas se generan; no fija {@code dCuotas}. Mayor que 999: ninguna, y valor no admitido.
     * @param total el total a repartir, con punto decimal.
     * @param primerVencimiento el vencimiento de la primera cuota. Una fecha con año fuera de 1 a 9999 no se carga:
     *        queda como valor no admitido en {@code cuotas} y no genera ninguna (DA16).
     * @param periodicidad el período entre vencimientos.
     * @return el <i>builder</i>.
     */
    public static Builder enCuotas(Integer cantidad, String total, LocalDate primerVencimiento, Period periodicidad) {
        Builder b = new Builder(true);
        return b.generar(cantidad, b.carga.importe("total", total), primerVencimiento, periodicidad);
    }

    /**
     * Empieza un crédito en cuotas con cuotas generadas y el total entero (N5).
     *
     * @param cantidad cuántas cuotas se generan; no fija {@code dCuotas}. Mayor que 999: ninguna, y valor no admitido.
     * @param total el total a repartir, sin decimales; uno de 19 dígitos no se carga: queda como valor no
     *        admitido en {@code cuotas} (DA9).
     * @param primerVencimiento el vencimiento de la primera cuota. Una fecha con año fuera de 1 a 9999 no se carga:
     *        queda como valor no admitido en {@code cuotas} y no genera ninguna (DA16).
     * @param periodicidad el período entre vencimientos.
     * @return el <i>builder</i>.
     */
    public static Builder enCuotas(Integer cantidad, long total, LocalDate primerVencimiento, Period periodicidad) {
        Builder b = new Builder(true);
        return b.generar(cantidad, b.carga.importe("total", total), primerVencimiento, periodicidad);
    }

    /**
     * Un crédito con las cuotas generadas y los valores por omisión de D40 resueltos con la moneda de la operación.
     * Lo usa {@code Comprobante.build()}; un crédito ya resuelto no vuelve a generar sus cuotas.
     *
     * @param monedaOperacion la moneda de la operación, o {@code null}.
     * @return un crédito nuevo.
     */
    Credito conCuotasGeneradas(CMondT monedaOperacion) {
        Builder b = new Builder(enCuotas);
        b.carga.copiar(propios);
        b.plazo = plazo;
        b.entregaInicial = entregaInicial;
        b.cuotasGeneradas = cuotasGeneradas;
        b.generarCantidad = generarCantidad;
        b.generarTotal = generarTotal;
        b.generarPrimerVencimiento = generarPrimerVencimiento;
        b.generarPeriodicidad = generarPeriodicidad;
        b.generarNoAdmitida = generarNoAdmitida;
        CMondT moneda = monedaCuotas != null || propios.containsKey("monedaCuotas") ? monedaCuotas : monedaOperacion;
        List<Cuota> lista = new ArrayList<>();
        if (!resuelto) {
            lista.addAll(generadas(moneda));
        }
        lista.addAll(cuotas);
        Integer cantidad = cantidadCuotas;
        if (cantidad == null && !propios.containsKey("cantidadCuotas") && generarNoAdmitida == null && !lista.isEmpty()) {
            cantidad = lista.size();
        }
        return new Credito(b, lista, cantidad, moneda, true);
    }

    /** Reparte el total (D22, D34); si no se puede, ninguna cuota. Nunca lanza (D43). */
    private List<Cuota> generadas(CMondT moneda) {
        List<Cuota> lista = new ArrayList<>();
        if (!cuotasGeneradas || generarCantidad == null || generarCantidad < 1 || generarCantidad > MAX_CUOTAS
                || generarTotal == null || generarPrimerVencimiento == null || generarPeriodicidad == null) {
            return lista;
        }
        try {
            int n = generarCantidad;
            int decimales = moneda == CMondT.PYG ? 0 : 2;
            BigDecimal monto = generarTotal.divide(BigDecimal.valueOf(n), decimales, RoundingMode.DOWN);
            BigDecimal suma = BigDecimal.ZERO;
            for (int i = 0; i < n; i++) {
                LocalDate vence = generarPrimerVencimiento.plus(generarPeriodicidad.multipliedBy(i));
                if (!Carga.anioAdmitido(vence.getYear())) {
                    return new ArrayList<>();   // un vencimiento fuera del formato del MT (DA16): ninguna cuota
                }
                BigDecimal m = i < n - 1 ? monto : generarTotal.subtract(suma);
                suma = suma.add(m);
                lista.add(Cuota.create(m, vence));
            }
            return lista;
        } catch (RuntimeException e) {
            return new ArrayList<>();
        }
    }

    /**
     * Devuelve si el crédito es en cuotas ({@code iCondCred} = 2) o a plazo (1).
     *
     * @return {@code true} si es en cuotas.
     */
    public boolean isEnCuotas() {
        return enCuotas;
    }

    /**
     * Devuelve el plazo ({@code dPlazoCre}).
     *
     * @return el plazo, o {@code null} si no se cargó.
     */
    public String getPlazo() {
        return plazo;
    }

    /**
     * Devuelve la cantidad de cuotas ({@code dCuotas}): la cargada con {@code cantidadCuotas(n)} o, en el crédito
     * leído del comprobante ({@code comprobante.getCredito()}), el tamaño de la lista final (D34, D40). Si la clave
     * {@code cantidadCuotas} está entre los valores no admitidos y no se cargó un {@code n} válido, no hay valor por
     * omisión (DA4, E1-23).
     *
     * @return la cantidad, o {@code null} si no hay o no es admitida.
     */
    public Integer getCantidadCuotas() {
        return cantidadCuotas;
    }

    /**
     * Devuelve la moneda de las cuotas ({@code cMoneCuo}): la cargada o, en el crédito leído del comprobante, la de la
     * operación (D40).
     *
     * @return la moneda, o {@code null} si no hay o no es admitida.
     */
    public CMondT getMonedaCuotas() {
        return monedaCuotas;
    }

    /**
     * Devuelve el monto de la entrega inicial ({@code dMonEnt}).
     *
     * @return el monto, o {@code null} si no se cargó o no es admitido.
     */
    public BigDecimal getEntregaInicial() {
        return entregaInicial;
    }

    /**
     * Devuelve las cuotas ({@code gCuotas}): en un crédito suelto, las cargadas con {@code cuota(...)}; en el leído del
     * comprobante, la lista final, con las generadas primero.
     *
     * @return una lista inmodificable; vacía si no hay ninguna.
     */
    public List<Cuota> getCuotas() {
        return cuotas;
    }

    /**
     * Devuelve si el crédito se creó con cuotas generadas ({@code enCuotas(cantidad, total, ...)}).
     *
     * @return {@code true} si las cuotas se generan.
     */
    public boolean isCuotasGeneradas() {
        return cuotasGeneradas;
    }

    /**
     * Devuelve los valores no admitidos (D26) del crédito y de sus cuotas ({@code cuotas[0].monto}), con el valor
     * original. {@code cuotas} es el total de {@code enCuotas(...)} que no se pudo usar (DA3, DA9). {@code cantidadCuotas}
     * puede traer dos valores separados por {@code "; "}: la cantidad de {@code enCuotas(...)} que pasó el tope de 999
     * y el {@code n} no admitido de {@code cantidadCuotas(n)}; un {@code n} válido no borra la marca del tope (DA4).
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
        if (!(o instanceof Credito)) {
            return false;
        }
        Credito c = (Credito) o;
        return enCuotas == c.enCuotas && Objects.equals(plazo, c.plazo) && Objects.equals(cantidadCuotas, c.cantidadCuotas)
                && monedaCuotas == c.monedaCuotas && Objects.equals(entregaInicial, c.entregaInicial)
                && cuotas.equals(c.cuotas) && cuotasGeneradas == c.cuotasGeneradas
                && Objects.equals(generarCantidad, c.generarCantidad) && Objects.equals(generarTotal, c.generarTotal)
                && Objects.equals(generarPrimerVencimiento, c.generarPrimerVencimiento)
                && Objects.equals(generarPeriodicidad, c.generarPeriodicidad)
                && Objects.equals(generarNoAdmitida, c.generarNoAdmitida)
                && noAdmitidos.equals(c.noAdmitidos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(enCuotas, plazo, cantidadCuotas, monedaCuotas, entregaInicial, cuotas, cuotasGeneradas,
                generarCantidad, generarTotal, generarPrimerVencimiento, generarPeriodicidad, generarNoAdmitida, noAdmitidos);
    }

    @Override
    public String toString() {
        return "Credito[" + (enCuotas ? "enCuotas" : "aPlazo") + ", cantidadCuotas=" + cantidadCuotas + ", cuotas="
                + cuotas + Valores.claves(noAdmitidos) + "]";
    }

    /**
     * <i>Builder</i> de {@link Credito}. Cada método devuelve el mismo <i>builder</i>; la última llamada gana,
     * {@code null} es «no cargado» y {@code cuota(...)} y {@code cuotas(...)} acumulan. Un {@code null} literal en un
     * método con varias firmas no compila: se pasa una variable tipada. No es seguro entre hilos; cada
     * {@link #build()} da un objeto independiente.
     */
    public static final class Builder {
        private final Carga carga = new Carga();
        private final boolean enCuotas;
        private final List<Cuota> cuotas = new ArrayList<>();
        private String plazo;
        private Integer cantidadCuotas;
        private CMondT monedaCuotas;
        private BigDecimal entregaInicial;
        private boolean cuotasGeneradas;
        private Integer generarCantidad;
        private BigDecimal generarTotal;
        private LocalDate generarPrimerVencimiento;
        private Period generarPeriodicidad;
        private String generarNoAdmitida;

        private Builder(boolean enCuotas) {
            this.enCuotas = enCuotas;
        }

        /**
         * Guarda los datos de las cuotas generadas. Una cantidad mayor que 999 (E1-21) y un total que no es un número
         * o está fuera de la cota (DA9) son valores no admitidos; el total, con su valor original en {@code cuotas}.
         */
        private Builder generar(Integer cantidad, BigDecimal total, LocalDate primerVencimiento, Period periodicidad) {
            this.cuotasGeneradas = true;
            // un total fuera de la cota (DA9) ya llega nulo, con su original en la clave «total», que pasa a «cuotas»
            this.generarTotal = total;
            // un primer vencimiento con el año fuera de 1 a 9999 (DA16) no se carga y su original también va a «cuotas»
            this.generarPrimerVencimiento = carga.fecha("primerVencimiento", primerVencimiento);
            this.generarPeriodicidad = periodicidad;
            if (cantidad != null && cantidad > MAX_CUOTAS) {
                this.generarNoAdmitida = String.valueOf(cantidad);
                this.generarCantidad = null;
            } else {
                this.generarCantidad = cantidad;
            }
            // los dos datos que no se pudieron usar van bajo «cuotas», en el orden de los parámetros (DA3, DA4, DA16)
            List<String> originales = new ArrayList<>();
            for (String clave : new String[] {"total", "primerVencimiento"}) {
                String original = carga.mapa().get(clave);
                if (original != null) {
                    carga.admitido(clave);
                    originales.add(original);
                }
            }
            if (!originales.isEmpty()) {
                carga.noAdmitido("cuotas", String.join("; ", originales));
            }
            return this;
        }

        /**
         * Agrega una cuota ({@code gCuotas}; en cuotas, E650). Acumula, después de las generadas; {@code null} se
         * ignora.
         *
         * @param cuota la cuota.
         * @return este <i>builder</i>.
         */
        public Builder cuota(Cuota cuota) {
            if (cuota != null) {
                cuotas.add(cuota);
            }
            return this;
        }

        /**
         * Agrega varias cuotas, en su orden. Acumula; una colección nula no agrega nada y sus elementos nulos se
         * ignoran.
         *
         * @param cuotas las cuotas.
         * @return este <i>builder</i>.
         */
        public Builder cuotas(Collection<Cuota> cuotas) {
            Valores.agregar(this.cuotas, cuotas);
            return this;
        }

        /**
         * Carga la cantidad de cuotas ({@code dCuotas}; E644). Solo declara {@code dCuotas}: no cambia cuántas cuotas
         * se generan. Si no coincide con la lista, lo informa la validación (JBS-E-49). Sin cargar, es el tamaño de la
         * lista final (D34).
         *
         * <p>La clave {@code cantidadCuotas} de los valores no admitidos sirve a dos datos (DA4): la cantidad de
         * {@code enCuotas(cantidad, ...)} que pasó el tope de 999 y un {@code n} de este método que no cabe en el
         * modelo. Si los dos son no admitidos, la clave trae los dos, en orden de carga y separados por {@code "; "}
         * ({@code "1000; 40000"}). Un {@code n} válido no borra la marca del tope (no cambia cuántas se generan) y es lo
         * que devuelve {@link Credito#getCantidadCuotas()}; sin un {@code n} válido y con la clave marcada, el getter
         * devuelve {@code null}, sin valor por omisión (E1-23).</p>
         *
         * @param cantidad la cantidad; una que no cabe en un {@code short} es un valor no admitido.
         * @return este <i>builder</i>.
         */
        public Builder cantidadCuotas(Integer cantidad) {
            this.cantidadCuotas = carga.corto("cantidadCuotas", cantidad);
            return this;
        }

        /**
         * Carga la moneda de las cuotas ({@code cMoneCuo} de todas). Sin cargar, es la de la operación (D40).
         *
         * @param moneda la moneda.
         * @return este <i>builder</i>.
         */
        public Builder monedaCuotas(CMondT moneda) {
            this.monedaCuotas = carga.enumerado("monedaCuotas", moneda);
            return this;
        }

        /**
         * Carga la moneda de las cuotas con su código del MT ({@code "USD"}), con {@code trim()} y sin distinguir
         * mayúsculas (N2). Un código que no existe es un valor no admitido y no recibe la moneda de la operación.
         *
         * @param moneda el código de la moneda.
         * @return este <i>builder</i>.
         */
        public Builder monedaCuotas(String moneda) {
            this.monedaCuotas = carga.codigo("monedaCuotas", CMondT.values(), moneda);
            return this;
        }

        /**
         * Carga el monto de la entrega inicial ({@code dMonEnt}); sus pagos van en {@code Comprobante.Builder.credito(credito, pagos)}.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param entregaInicial el valor, con su escala; {@code null} es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder entregaInicial(BigDecimal entregaInicial) {
            this.entregaInicial = carga.importe("entregaInicial", entregaInicial);
            return this;
        }

        /**
         * Atajo de texto (N5) de {@code entregaInicial(BigDecimal)}, con punto decimal. {@code "100.000"} es cien; un texto
         * con coma, separador de miles o letras no lanza: es un valor no admitido.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param entregaInicial el valor; {@code null} o vacío es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder entregaInicial(String entregaInicial) {
            this.entregaInicial = carga.importe("entregaInicial", entregaInicial);
            return this;
        }

        /**
         * Atajo entero (N5) de {@code entregaInicial(BigDecimal)}, sin decimales. Un {@code Long} nulo lanza
         * {@code NullPointerException} al llamar, por el <i>unboxing</i>: para un valor que puede ser nulo, la firma
         * {@code BigDecimal}.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param entregaInicial el valor.
         * @return este <i>builder</i>.
         */
        public Builder entregaInicial(long entregaInicial) {
            this.entregaInicial = carga.importe("entregaInicial", entregaInicial);
            return this;
        }

        /**
         * Construye el crédito. Las cuotas generadas se resuelven en {@code Comprobante.build()}. No valida ni lanza por
         * contenido.
         *
         * @return el crédito.
         */
        public Credito build() {
            return new Credito(this, cuotas, cantidadCuotas, monedaCuotas, false);
        }
    }
}
