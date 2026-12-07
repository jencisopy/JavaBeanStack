/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso
* Email: jorge.enciso.r@gmail.com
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
package org.javabeanstack.sifen.test.extended;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.function.Supplier;
import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.extended.ActividadEconomica;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.Credito;
import org.javabeanstack.sifen.api.extended.Cuota;
import org.javabeanstack.sifen.api.extended.DocumentoAsociado;
import org.javabeanstack.sifen.api.extended.Emisor;
import org.javabeanstack.sifen.api.extended.ErrorComprobante;
import org.javabeanstack.sifen.api.extended.Item;
import org.javabeanstack.sifen.api.extended.Local;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.api.extended.PagoCheque;
import org.javabeanstack.sifen.api.extended.PagoTarjeta;
import org.javabeanstack.sifen.api.extended.Receptor;
import org.javabeanstack.sifen.api.extended.Transporte;
import org.javabeanstack.sifen.api.extended.Transportista;
import org.javabeanstack.sifen.api.extended.Ubicacion;
import org.javabeanstack.sifen.api.extended.Vehiculo;
import org.javabeanstack.sifen.api.extended.Vendedor;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.types.TdTipCons;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.CasosEntrada;
import org.javabeanstack.sifen.test.casos.CasosFase12;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Ningún dato del documento lanza (CA5-09, D43, RF7): para cada método público de carga de cada
 * <i>builder</i> y cada fábrica de {@code api.extended}, con valores nulos, vacíos, textos que no son números, códigos
 * inexistentes y números y fechas extremos, ni el método, ni {@code build()}, ni {@code toDocument}, ni {@code validate}
 * lanzan, y nada se cuelga (cada método corre con un tope de tiempo: el modo de falla conocido, DA9, era colgarse).
 *
 * <p>Además, lo cargado mal se informa: un valor <b>malo</b> (un código inexistente, un texto que no es un número en un
 * importe, un importe fuera de la cota, un número {@code MIN}, {@code MAX} o {@code -1}, una fecha extrema) queda en
 * {@code getValoresNoAdmitidos()} y {@code validate} lo informa, o {@code validate} da un error (ruta y código) que no
 * da el mismo comprobante con el valor válido. Y un valor tipado que puede ser válido (una constante de un enum, un
 * 9999 que no es código, un importe negativo) no se pierde: queda como no admitido o llega al documento, en un dato que cambió
 * respecto de la corrida con el valor válido. Las únicas
 * excepciones son las de la tabla de excepciones (diseño, «Excepciones»): los argumentos nulos de
 * {@code notaCredito(factura, …)}, {@code notaDebito(factura, …)} e {@code Item.create(base)}, que prueba
 * {@code ExcepcionesEntradaTest}, y los defectos conocidos de {@link #CONOCIDOS}, cada uno con su hallazgo.</p>
 */
public class BarridoDatosEntradaTest {
    private static final Duration TOPE = Duration.ofSeconds(30);
    private static ISifenClient cliente;

    /** Las clases de {@code api.extended} que se barren: sus fábricas estáticas y los métodos de su {@code Builder}. */
    static final List<Class<?>> TIPOS = List.of(Comprobante.class, Emisor.class, ActividadEconomica.class, Receptor.class,
            Ubicacion.class, Item.class, Pago.class, PagoTarjeta.class, PagoCheque.class, Credito.class, Cuota.class,
            DocumentoAsociado.class, Transporte.class, Local.class, Vehiculo.class, Transportista.class, Vendedor.class);

    /**
     * Defectos conocidos: valores malos que {@code validate} todavía no informa, con el código de su hallazgo. Clave:
     * {@code Clase.metodo#posición=valor}. Mientras el defecto siga, el caso no da rojo; cuando se corrija, el test pide
     * sacarlo de acá.
     */
    static final Map<String, String> CONOCIDOS = new LinkedHashMap<>();
    /** Valores que la regla general da por malos y que son válidos para ese dato, con el motivo. */
    static final Map<String, String> EXTREMOS_VALIDOS = new LinkedHashMap<>();

    @BeforeAll
    public static void configurar() throws Exception {
        cliente = SifenClient.create(FixturesSifen.configuracion());
    }

    @AfterAll
    public static void cerrar() {
        if (cliente != null) {
            cliente.close();
        }
    }

    // ------------------------------------------------------------------ valores por tipo de parámetro

    /**
     * Un valor que se prueba. <b>Tipado</b>: un dato que no puede perderse en silencio (queda como no admitido o llega al
     * documento). <b>Malo</b>: un dato que, además, tiene que <i>informarse</i> (CA5-09): queda como no admitido e
     * informado por {@code validate}, o {@code validate} da un error que no da con el valor válido.
     */
    record Valor(Object valor, boolean tipado, boolean malo) {
        @Override
        public String toString() {
            return valor == null ? "null" : valor instanceof Enum<?> e ? e.name() : valor.getClass().isArray() ? "[" + Arrays.toString((Object[]) valor) + "]"
                    : valor.toString().length() > 40 ? valor.toString().substring(0, 40) + "…" : valor.toString();
        }
    }

    /** Tipado y malo. */
    private static Valor malo(Object v) {
        return new Valor(v, true, true);
    }

    /** Tipado, pero puede ser válido. */
    private static Valor t(Object v) {
        return new Valor(v, true, false);
    }

    /** No tipado: «no cargado» o texto libre. */
    private static Valor nt(Object v) {
        return new Valor(v, false, false);
    }

    /** Los valores que se prueban para un tipo de parámetro. */
    static List<Valor> valores(Class<?> tipo, boolean esImporte, boolean esCodigo) {
        List<Valor> l = new ArrayList<>();
        if (tipo == String.class) {
            l.add(nt(null));
            l.add(nt(""));
            l.add(nt("   "));
            // en un importe o un código, el texto que no es un número o un código es malo; en un texto libre, no
            boolean tipado = esImporte || esCodigo;
            l.add(new Valor("1.000,50", tipado, tipado));
            l.add(new Valor("abc", tipado, tipado));
            l.add(new Valor("1E+100000000", tipado, tipado));
            l.add(new Valor("0E-2000000000", esImporte, esImporte));
            l.add(new Valor("-1", false, esCodigo));
            l.add(new Valor("9".repeat(25), esImporte, esImporte));
        } else if (tipo == Integer.class) {
            l.add(nt(null));
            l.add(malo(Integer.MIN_VALUE));
            l.add(malo(-1));
            l.add(esCodigo ? malo(9999) : t(9999));
            l.add(malo(Integer.MAX_VALUE));
        } else if (tipo == Long.class) {
            l.add(nt(null));
            l.add(malo(Long.MIN_VALUE));
            l.add(malo(-1L));
            l.add(malo(Long.MAX_VALUE));
        } else if (tipo == long.class) {
            l.add(malo(Long.MIN_VALUE));
            l.add(malo(-1L));
            l.add(malo(Long.MAX_VALUE));
        } else if (tipo == boolean.class) {
            l.add(nt(true));
            l.add(nt(false));
        } else if (tipo == BigDecimal.class) {
            l.add(nt(null));
            l.add(malo(new BigDecimal("1E+100000000")));
            l.add(malo(new BigDecimal("1E-100000000")));
            l.add(malo(new BigDecimal("0E-2000000000")));
            l.add(t(new BigDecimal("-1")));
            l.add(malo(new BigDecimal("9".repeat(40))));
        } else if (tipo.isEnum()) {
            l.add(nt(null));
            for (Object c : tipo.getEnumConstants()) {
                l.add(t(c));
            }
        } else if (tipo == LocalDate.class) {
            l.add(nt(null));
            l.add(malo(LocalDate.MIN));
            l.add(malo(LocalDate.MAX));
        } else if (tipo == LocalDateTime.class) {
            l.add(nt(null));
            l.add(malo(LocalDateTime.MIN));
            l.add(malo(LocalDateTime.MAX));
        } else if (tipo == ZonedDateTime.class) {
            l.add(nt(null));
            l.add(malo(ZonedDateTime.of(LocalDateTime.MAX, ZoneOffset.MIN)));
            l.add(malo(ZonedDateTime.of(LocalDateTime.MIN, ZoneOffset.MAX)));
        } else if (tipo == Instant.class) {
            l.add(nt(null));
            l.add(malo(Instant.MAX));
            l.add(malo(Instant.MIN));
        } else if (tipo == Period.class) {
            l.add(nt(null));
            l.add(nt(Period.ZERO));
            l.add(nt(Period.ofDays(-1)));
            l.add(nt(Period.ofYears(Integer.MAX_VALUE)));
        } else if (Collection.class.isAssignableFrom(tipo)) {
            l.add(nt(null));
            l.add(nt(List.of()));
            l.add(nt(Arrays.asList((Object) null)));
        } else if (tipo.isArray()) {
            l.add(nt(null));
            l.add(nt(java.lang.reflect.Array.newInstance(tipo.getComponentType(), 0)));
            l.add(nt(java.lang.reflect.Array.newInstance(tipo.getComponentType(), 1)));
        } else {
            l.add(nt(null));   // un objeto de la entrada: null es «no cargado»
        }
        return l;
    }

    /** Un valor válido para el resto de los parámetros. */
    static Object valido(Class<?> tipo) {
        if (tipo == String.class) {
            return "1";
        } else if (tipo == Integer.class || tipo == int.class) {
            return 1;
        } else if (tipo == Long.class || tipo == long.class) {
            return 1L;
        } else if (tipo == boolean.class) {
            return true;
        } else if (tipo == BigDecimal.class) {
            return BigDecimal.ONE;
        } else if (tipo.isEnum()) {
            return tipo.getEnumConstants()[0];
        } else if (tipo == LocalDate.class) {
            return LocalDate.of(2026, 11, 23);
        } else if (tipo == LocalDateTime.class) {
            return CasosDePrueba.FECHA_EMISION;
        } else if (tipo == ZonedDateTime.class) {
            return ZonedDateTime.of(CasosDePrueba.FECHA_EMISION, ZoneOffset.ofHours(-3));
        } else if (tipo == Instant.class) {
            return CasosDePrueba.FECHA_EMISION.toInstant(ZoneOffset.ofHours(-3));
        } else if (tipo == Period.class) {
            return Period.ofMonths(1);
        } else if (Collection.class.isAssignableFrom(tipo)) {
            return List.of();
        } else if (tipo.isArray()) {
            return java.lang.reflect.Array.newInstance(tipo.getComponentType(), 0);
        } else if (tipo == Ubicacion.class) {
            return Ubicacion.create(1, 1, "ASUNCION (DISTRITO)");
        } else if (tipo == Comprobante.class) {
            return CasosEntrada.de01().build();
        } else if (tipo == Item.class) {
            return CasosEntrada.gravado10("A", "B", 1, 1000);
        } else if (tipo == Emisor.class) {
            return CasosEntrada.emisor();
        } else if (tipo == Receptor.class) {
            return CasosEntrada.receptorContribuyente();
        } else if (tipo == Pago.class) {
            return Pago.create(1).monto(1).build();
        } else if (tipo == Credito.class) {
            return Credito.aPlazo("30 dias").build();
        } else if (tipo == Cuota.class) {
            return Cuota.create(1, LocalDate.of(2026, 12, 1));
        } else if (tipo == DocumentoAsociado.class) {
            return DocumentoAsociado.electronico(CasosDePrueba.CDC_FACTURA_SIMPLE);
        } else if (tipo == Transporte.class) {
            return CasosEntrada.transporteTerrestre("TOYOTA");
        } else if (tipo == Local.class) {
            return Local.create("CALLE", Ubicacion.create(1, 1, "ASUNCION (DISTRITO)")).build();
        } else if (tipo == Vehiculo.class) {
            return Vehiculo.create("CAMION", "MARCA").matricula("AAA000").build();
        } else if (tipo == Transportista.class) {
            return Transportista.contribuyente(CasosDePrueba.RUC_EMISOR, "X").build();
        } else if (tipo == Vendedor.class) {
            return Vendedor.noContribuyente(1, "2345678", "X").build();
        } else if (tipo == PagoTarjeta.class) {
            return PagoTarjeta.create(1, 1).build();
        } else if (tipo == PagoCheque.class) {
            return PagoCheque.create("1", "BANCO");
        } else if (tipo == ActividadEconomica.class) {
            return ActividadEconomica.create("46900", "VENTA");
        } else if (tipo == org.javabeanstack.sifen.api.extended.IGestorComprobante.class) {
            return org.javabeanstack.sifen.api.extended.IGestorComprobante.flexible();  // gestor de eventos
        } else if (tipo == org.javabeanstack.sifen.api.extended.PoliticaComprobante.class) {
            return org.javabeanstack.sifen.api.extended.PoliticaComprobante.todoElTecho();
        }
        throw new IllegalArgumentException("Sin valor válido para " + tipo);
    }

    // ------------------------------------------------------------------ cómo se llega a un comprobante

    /** El comprobante que contiene al objeto construido (para pasarlo por toDocument y validate). */
    static final Map<Class<?>, Function<Object, Comprobante>> ENCHUFE = new LinkedHashMap<>();
    /** El <i>builder</i> base de cada tipo, válido. */
    static final Map<Class<?>, Supplier<Object>> BASE = new LinkedHashMap<>();
    /**
     * Valores válidos para los métodos de varios parámetros cuyo valor por tipo ({@link #valido(Class)}) no lo es: por
     * nombre de método y posición. En los métodos de un parámetro de un <i>builder</i> la base es no llamar al método.
     */
    static final Map<String, Object> VALIDOS = new LinkedHashMap<>();

    /** La factura DE-01 con la leyenda del emisor: valida sin errores (la base de casi todos los enchufes). */
    private static Comprobante.Builder valida() {
        return CasosEntrada.de01().emisor(CasosEntrada.emisorConLeyenda());
    }

    private static Comprobante.Builder validaSinCondicion() {
        return CasosEntrada.de01SinCondicion().emisor(CasosEntrada.emisorConLeyenda());
    }

    private static Ubicacion asuncion() {
        return Ubicacion.create(1, 1, "ASUNCION (DISTRITO)");
    }

    /** El emisor de la leyenda, como <i>builder</i>, con todos los datos que exige la validación. */
    private static Emisor.Builder emisorValido() {
        return Emisor.create().ruc(CasosDePrueba.RUC_EMISOR).tipoContribuyente(2).razonSocial(CasosFase12.LEYENDA_EMISOR)
                .direccion("CALLE FICTICIA").numeroCasa(123).ubicacion(asuncion()).telefono("0210000000")
                .email("facturacion@example.com").actividad("46900", "VENTA AL POR MAYOR NO ESPECIALIZADA");
    }

    /** El receptor contribuyente de los casos, como <i>builder</i>. */
    private static Receptor.Builder receptorValido() {
        return Receptor.contribuyente("80654321", 2, "CLIENTE FICTICIO S.A.").tipoOperacion(1).direccion("RUTA FICTICIA KM 1")
                .numeroCasa(0).ubicacion(asuncion()).email("recepcion@example.com");
    }

    private static Pago.Builder pagoTarjeta(PagoTarjeta t) {
        return Pago.create(TiTiPago.TARJETA_DE_CREDITO).monto(143000).tarjeta(t);
    }

    static {
        // Cada objeto se enchufa en un documento que, con los valores válidos, valida sin errores (o casi: los errores de
        // la base se restan), para que un error nuevo se deba al valor probado.
        ENCHUFE.put(Comprobante.class, o -> (Comprobante) o);
        ENCHUFE.put(Emisor.class, o -> valida().emisor((Emisor) o).build());
        ENCHUFE.put(ActividadEconomica.class, o -> valida().emisor(emisorValido().actividad((ActividadEconomica) o).build()).build());
        ENCHUFE.put(Receptor.class, o -> valida().receptor((Receptor) o).build());
        ENCHUFE.put(Ubicacion.class, o -> valida().emisor(emisorValido().ubicacion((Ubicacion) o).build()).build());
        // el ítem va en una factura USD con cambio por ítem (DE-08): así se evalúan también las reglas de su tipo de cambio
        ENCHUFE.put(Item.class, o -> CasosEntrada.de08().emisor(CasosEntrada.emisorConLeyenda()).item((Item) o).build());
        ENCHUFE.put(Pago.class, o -> validaSinCondicion().contado((Pago) o).build());
        ENCHUFE.put(PagoTarjeta.class, o -> validaSinCondicion().contado(pagoTarjeta((PagoTarjeta) o).build()).build());
        ENCHUFE.put(PagoCheque.class, o -> validaSinCondicion().contado(Pago.create(TiTiPago.CHEQUE).monto(143000)
                .cheque((PagoCheque) o).build()).build());
        ENCHUFE.put(Credito.class, o -> validaSinCondicion().credito((Credito) o).build());
        ENCHUFE.put(Cuota.class, o -> validaSinCondicion().credito(Credito.enCuotas().cuota((Cuota) o).build()).build());
        ENCHUFE.put(DocumentoAsociado.class, o -> ((DocumentoAsociado) o).isConstancia()
                ? CasosEntrada.de42().documentoAsociado((DocumentoAsociado) o).build()
                : CasosEntrada.de22().emisor(CasosEntrada.emisorConLeyenda()).documentoAsociado((DocumentoAsociado) o).build());
        ENCHUFE.put(Transporte.class, o -> valida().transporte((Transporte) o).build());
        ENCHUFE.put(Local.class, o -> valida().transporte(CasosEntrada.transporteTerrestreBuilder("TOYOTA").salida((Local) o).build()).build());
        ENCHUFE.put(Vehiculo.class, o -> valida().transporte(CasosEntrada.transporteTerrestreBuilder("TOYOTA").vehiculo((Vehiculo) o).build()).build());
        ENCHUFE.put(Transportista.class, o -> valida().transporte(CasosEntrada.transporteTerrestreBuilder("TOYOTA")
                .transportista((Transportista) o).build()).build());
        ENCHUFE.put(Vendedor.class, o -> CasosEntrada.de42().vendedor((Vendedor) o).build());

        VALIDOS.put("Comprobante.timbrado#0", CasosDePrueba.TIMBRADO);
        VALIDOS.put("Comprobante.timbrado#1", CasosDePrueba.INICIO_TIMBRADO);
        VALIDOS.put("Transporte.traslado#0", LocalDate.of(2026, 11, 24));
        VALIDOS.put("Transporte.traslado#1", LocalDate.of(2026, 11, 25));
        VALIDOS.put("Cuota.create#1", LocalDate.of(2026, 12, 23));
        VALIDOS.put("Credito.enCuotas#0", 2);
        VALIDOS.put("Credito.enCuotas#2", LocalDate.of(2026, 12, 23));
        VALIDOS.put("DocumentoAsociado.impreso#0", "12345678");
        // el número y el control de la constancia se evalúan con la de microproductores (con la de no contribuyente no aplican)
        VALIDOS.put("DocumentoAsociado.constancia#0", TdTipCons.CONSTANCIA_MICROPRODUCTORES);
        VALIDOS.put("DocumentoAsociado.constancia#0i", 2);
        VALIDOS.put("DocumentoAsociado.constancia#1", 12345678901L);
        VALIDOS.put("DocumentoAsociado.constancia#2", "12345678");
        VALIDOS.put("DocumentoAsociado.impreso#5", LocalDate.of(2026, 10, 1));

        EXTREMOS_VALIDOS.put("PagoTarjeta.codigoAutorizacion#0=2147483647",
                "Integer.MAX_VALUE tiene 10 dígitos: es un código de autorización válido (dCodAuOpe N 6-10, D27)");
        // Las fechas con el año fuera de 1 a 9999 no son defecto conocido: el comprobante no las carga (DA16; M5-03), y
        // esos valores quedan como no admitidos e informados. CONOCIDOS queda vacío; el mecanismo sigue para el próximo.

        BASE.put(Comprobante.Builder.class, BarridoDatosEntradaTest::valida);
        BASE.put(Emisor.Builder.class, BarridoDatosEntradaTest::emisorValido);
        BASE.put(Receptor.Builder.class, BarridoDatosEntradaTest::receptorValido);
        BASE.put(Item.Builder.class, () -> Item.create("A", "B").cantidad(1).precioUnitario("1.00").tipoCambio("7300.25").iva10());
        BASE.put(Pago.Builder.class, () -> Pago.create(1).monto(143000));
        BASE.put(PagoTarjeta.Builder.class, () -> PagoTarjeta.create(1, 1).procesadora("PROCESADORA FICTICIA S.A.", "80654321")
                .ultimosDigitos(1234));
        BASE.put(Credito.Builder.class, () -> Credito.enCuotas().cuota(Cuota.create(143000, LocalDate.of(2026, 12, 23))));
        BASE.put(Transporte.Builder.class, () -> CasosEntrada.transporteTerrestreBuilder("TOYOTA"));
        BASE.put(Local.Builder.class, () -> Local.create("CALLE FICTICIA", asuncion()).numeroCasa(123));
        BASE.put(Vehiculo.Builder.class, () -> Vehiculo.create("CAMION", "TOYOTA").matricula("AAA000"));
        BASE.put(Transportista.Builder.class, () -> Transportista.contribuyente(CasosDePrueba.RUC_EMISOR, "EMPRESA FICTICIA DE PRUEBA S.A.")
                .chofer("3456789", "CHOFER FICTICIO", "CALLE FICTICIA").domicilioFiscal("CALLE FICTICIA")
                .agente("AGENTE FICTICIO S.A.", "80654321", "CALLE AGENTE"));
        BASE.put(Vendedor.Builder.class, () -> Vendedor.extranjero(2, "XK998877", "VENDEDOR EXTRANJERO FICTICIO")
                .direccion("MERCADO FICTICIO DE ABASTO").numeroCasa(0).ubicacion(asuncion()).lugarTransaccion("CAMINO FICTICIO", asuncion()));
    }

    /** El tipo dueño de un <i>builder</i> ({@code Item.Builder} → {@code Item}). */
    private static Class<?> duenio(Class<?> c) {
        return c.getEnclosingClass() != null ? c.getEnclosingClass() : c;
    }

    /** Lleva un objeto construido a su comprobante; un {@code Builder} se construye antes. */
    private static Comprobante aComprobante(Object o) throws Exception {
        if (o == null) {
            return null;
        }
        Object construido = o;
        if (o.getClass().getSimpleName().equals("Builder")) {
            construido = o.getClass().getMethod("build").invoke(o);
        }
        return ENCHUFE.get(construido.getClass()).apply(construido);
    }

    /** Si el método tiene una sobrecarga con un {@code BigDecimal} en la misma posición: el parámetro es un importe. */
    private static boolean esImporte(Method m, int i) {
        return hermanaCon(m, i, BigDecimal.class);
    }

    /** Si el método tiene una sobrecarga con un enum en la misma posición: el parámetro es un código del MT. */
    private static boolean esCodigo(Method m, int i) {
        for (Method h : m.getDeclaringClass().getMethods()) {
            if (h.getName().equals(m.getName()) && h.getParameterCount() == m.getParameterCount() && h.getParameterTypes()[i].isEnum()) {
                return true;
            }
        }
        return false;
    }

    private static boolean hermanaCon(Method m, int i, Class<?> tipo) {
        for (Method h : m.getDeclaringClass().getMethods()) {
            if (h.getName().equals(m.getName()) && h.getParameterCount() == m.getParameterCount() && h.getParameterTypes()[i] == tipo) {
                return true;
            }
        }
        return false;
    }

    /** Los métodos que se barren: las fábricas estáticas públicas de cada tipo y los métodos de carga de su {@code Builder}. */
    static List<Method> metodos() {
        List<Method> l = new ArrayList<>();
        for (Class<?> t : TIPOS) {
            for (Method m : t.getDeclaredMethods()) {
                if (Modifier.isPublic(m.getModifiers()) && Modifier.isStatic(m.getModifiers()) && !m.isSynthetic()
                        && ENCHUFE.containsKey(m.getReturnType()) || (Modifier.isPublic(m.getModifiers())
                        && Modifier.isStatic(m.getModifiers()) && m.getReturnType().getSimpleName().equals("Builder")
                        && m.getReturnType().getEnclosingClass() == t)) {
                    if (!m.getName().equals("pathOf")) {
                        l.add(m);
                    }
                }
            }
            for (Class<?> b : t.getDeclaredClasses()) {
                if (b.getSimpleName().equals("Builder")) {
                    for (Method m : b.getDeclaredMethods()) {
                        if (Modifier.isPublic(m.getModifiers()) && !m.isSynthetic() && m.getReturnType() == b) {
                            l.add(m);
                        }
                    }
                }
            }
        }
        l.sort((a, b) -> (a.getDeclaringClass().getName() + a).compareTo(b.getDeclaringClass().getName() + b));
        return l;
    }

    /** Las combinaciones de la tabla «Excepciones»: lanzan a propósito (las prueba {@code ExcepcionesEntradaTest}). */
    private static boolean esDeLaTablaDeExcepciones(Method m, int i, Object valor) {
        if (valor != null) {
            return false;
        }
        String n = m.getDeclaringClass().getSimpleName() + "." + m.getName();
        return (n.equals("Comprobante.notaCredito") || n.equals("Comprobante.notaDebito")) && m.getParameterCount() == 2 && i == 0
                || n.equals("Item.create") && m.getParameterCount() == 1 && m.getParameterTypes()[0] == Item.class;
    }

    private static Object invocar(Method m, Object destino, Object[] args) throws Throwable {
        try {
            return m.invoke(destino, args);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }

    /** Si el valor coincide con un dato del documento: igual, mismo texto o mismo número (N1, D27). */
    private static boolean coincide(Object v, Object valor) {
        if (v == null) {
            return false;
        }
        if (valor instanceof LocalDateTime f && !f.equals(f.truncatedTo(ChronoUnit.SECONDS))) {
            return coincide(v, f.truncatedTo(ChronoUnit.SECONDS));   // N3: sin fracciones de segundo (D37)
        }
        if (v.equals(valor) || v.toString().equals(valor.toString())) {
            return true;
        }
        if (valor instanceof Number || valor instanceof String) {
            try {
                return new BigDecimal(v.toString()).compareTo(new BigDecimal(valor.toString())) == 0;
            } catch (NumberFormatException e) {
                return false;
            }
        }
        return false;
    }

    /**
     * Si el valor llegó al documento: en algún dato que cambió respecto de la corrida con el valor válido (así un valor que
     * ya estaba en la base no enmascara uno que se perdió).
     */
    static boolean llegoAlDocumento(Resultado base, Resultado r, Object valor) {
        for (Map.Entry<String, Object> e : r.grafo().entrySet()) {
            if (!java.util.Objects.equals(base.grafo().get(e.getKey()), e.getValue()) && coincide(e.getValue(), valor)) {
                return true;
            }
        }
        // la carga repite el valor que la base ya tenía (un valor por omisión, D40): el documento es el mismo y lo lleva
        return r.grafo().equals(base.grafo()) && r.grafo().values().stream().anyMatch(v -> coincide(v, valor));
    }

    /** Si el valor quedó como no admitido en el comprobante (también junto a otro en la misma clave, DA4). */
    private static boolean quedoComoNoAdmitido(Comprobante e, Object valor) {
        String texto = valor instanceof BigDecimal b ? b.toString() : String.valueOf(valor);
        // una clave puede traer dos valores separados por "; " (DA4): se compara contra cada uno, nunca por contenido
        return e.getValoresNoAdmitidos().values().stream()
                .anyMatch(v -> Arrays.asList(v.split("; ", -1)).contains(texto));
    }

    /** Lo que se mira de cada corrida: el comprobante, el documento aplanado y los errores de {@code validate} (ruta y código). */
    record Resultado(Comprobante comprobante, Map<String, Object> grafo, Set<String> errores, boolean noAdmitidoInformado) {
    }

    private static Resultado correr(Method m, Object[] args) throws Throwable {
        Object destino = Modifier.isStatic(m.getModifiers()) ? null : BASE.get(m.getDeclaringClass()).get();
        return resultado(aComprobante(invocar(m, destino, args)));
    }

    /** La corrida del <i>builder</i> base sin llamar al método (el dato sin cargar). */
    private static Resultado correrSinLlamar(Method m) throws Throwable {
        return resultado(aComprobante(BASE.get(m.getDeclaringClass()).get()));
    }

    private static Resultado resultado(Comprobante comprobante) throws Throwable {
        DocumentoElectronico de = cliente.toDocument(comprobante);
        ComprobanteValidado validado = cliente.validate(comprobante);
        Set<String> errores = new TreeSet<>();
        boolean noAdmitido = false;
        for (ErrorComprobante e : validado.getErrores()) {
            errores.add(e.getRuta() + " " + (e.getError() == null ? "NO_ADMITIDO" : e.getError().getCode()));
            noAdmitido |= e.isValorNoAdmitido();
        }
        return new Resultado(comprobante, TablaCampoPorCampo.aplanar(de, TablaCampoPorCampo.setters(TablaCampoPorCampo.CLASES).keySet()),
                errores, noAdmitido);
    }

    /** CA5-09 (datos): ningún método de carga, ni build, ni toDocument, ni validate lanzan; lo malo se informa. */
    @Test
    public void ningunDatoDelDocumentoLanzaYLoMaloSeInforma() {
        List<String> lanzan = new ArrayList<>();
        List<String> perdidos = new ArrayList<>();
        List<String> sinInformar = new ArrayList<>();
        Map<String, String> conocidosVistos = new LinkedHashMap<>();
        int[] casos = {0, 0};
        List<Method> metodos = metodos();
        Assertions.assertTrue(metodos.size() > 150, "se barren " + metodos.size() + " métodos");
        for (Method m : metodos) {
            String nombre = duenio(m.getDeclaringClass()).getSimpleName() + "." + m.getName();
            String firma = nombre + Arrays.toString(m.getParameterTypes()).replace("class ", "").replaceAll("[a-z]+\\.", "");
            Assertions.assertTimeoutPreemptively(TOPE, () -> {
                Class<?>[] tipos = m.getParameterTypes();
                if (tipos.length == 0) {
                    casos[0]++;
                    try {
                        correr(m, new Object[0]);
                    } catch (Throwable x) {
                        lanzan.add(firma + " -> " + x);
                    }
                    return;
                }
                for (int i = 0; i < tipos.length; i++) {
                    Object[] validos = new Object[tipos.length];
                    for (int k = 0; k < tipos.length; k++) {
                        Object declarado = VALIDOS.get(nombre + "#" + k);
                        if (declarado == null || !tipos[k].isInstance(declarado)) {
                            declarado = VALIDOS.get(nombre + "#" + k + "i");   // la variante con el código Integer
                        }
                        validos[k] = declarado != null && tipos[k].isInstance(declarado) ? declarado : valido(tipos[k]);
                    }
                    Resultado base;
                    try {
                        // en un builder con un solo parámetro, la base es no llamar al método: el dato sin cargar
                        base = !Modifier.isStatic(m.getModifiers()) && tipos.length == 1 ? correrSinLlamar(m) : correr(m, validos);
                    } catch (Throwable x) {
                        lanzan.add(firma + " (con valores válidos) -> " + x);
                        continue;
                    }
                    for (Valor v : valores(tipos[i], esImporte(m, i), esCodigo(m, i))) {
                        if (esDeLaTablaDeExcepciones(m, i, v.valor())) {
                            continue;
                        }
                        Object[] args = validos.clone();
                        args[i] = v.valor();
                        String caso = firma + " #" + i + "=" + v;
                        casos[0]++;
                        Resultado r;
                        try {
                            r = correr(m, args);
                        } catch (Throwable x) {
                            lanzan.add(caso + " -> " + x);
                            continue;
                        }
                        if (!v.tipado() || v.valor() == null || v.valor().equals(validos[i])) {
                            continue;   // no cargado, texto libre, o el mismo valor de la base (nada que comparar)
                        }
                        boolean noAdmitido = quedoComoNoAdmitido(r.comprobante(), v.valor());
                        if (!v.malo() && !noAdmitido && !llegoAlDocumento(base, r, v.valor())) {
                            perdidos.add(caso);
                        }
                        if (noAdmitido && !r.noAdmitidoInformado()) {
                            perdidos.add(caso + " (no admitido que validate no informa)");
                        }
                        if (v.malo()) {
                            casos[1]++;
                            Set<String> nuevos = new TreeSet<>(r.errores());
                            nuevos.removeAll(base.errores());
                            if (!(noAdmitido && r.noAdmitidoInformado()) && nuevos.isEmpty()) {
                                String clave = nombre + "#" + i + "=" + v;
                                if (EXTREMOS_VALIDOS.containsKey(clave)) {
                                    continue;
                                } else if (CONOCIDOS.containsKey(clave)) {
                                    conocidosVistos.put(clave, CONOCIDOS.get(clave));
                                } else {
                                    sinInformar.add(caso);
                                }
                            }
                        }
                    }
                }
            }, () -> nombre + ": no terminó en " + TOPE.toSeconds() + " s");
        }
        System.out.println("Barrido D43: " + metodos.size() + " métodos, " + casos[0] + " casos, " + casos[1] + " valores malos");
        Assertions.assertEquals(List.of(), lanzan, "lanzaron (de " + casos[0] + " casos)");
        Assertions.assertEquals(List.of(), perdidos, "se perdieron sin quedar como no admitidos ni llegar al documento");
        Assertions.assertEquals(List.of(), sinInformar, "valores malos que validate no informa");
        Assertions.assertEquals(CONOCIDOS.keySet(), conocidosVistos.keySet(),
                "defectos conocidos que ya no se reproducen: sacarlos de CONOCIDOS y cerrar su hallazgo");
    }

    /** Negativo del detector: un valor que no llegó no se ve, aunque esté en otro dato de la base. */
    @Test
    public void elDetectorVeUnValorQueNoLlego() throws Throwable {
        Method km = Comprobante.Builder.class.getMethod("kilometros", Integer.class);
        Resultado base = correr(km, new Object[] {1});
        Resultado conKm = correr(km, new Object[] {4321});
        Assertions.assertTrue(llegoAlDocumento(base, conKm, 4321));
        Assertions.assertFalse(llegoAlDocumento(base, conKm, 987654321));
        // el 1 está en muchos datos de la base (cantidad, sistema de facturación…): no enmascara un valor que no llegó
        Assertions.assertTrue(base.grafo().values().stream().anyMatch(x -> coincide(x, 1)));
        Assertions.assertFalse(llegoAlDocumento(base, conKm, 1));
        Resultado moneda = correr(Comprobante.Builder.class.getMethod("moneda", String.class), new Object[] {"XYZ"});
        Assertions.assertTrue(quedoComoNoAdmitido(moneda.comprobante(), "XYZ"));
        Assertions.assertTrue(moneda.noAdmitidoInformado());
        // una clave con dos valores (DA4) se compara valor por valor, no por contenido (M5-08)
        Comprobante dos = valida().credito(Credito.enCuotas(1000, 143000, LocalDate.of(2026, 12, 23), Period.ofMonths(1))
                .cantidadCuotas(40000).build()).build();
        Assertions.assertEquals("1000; 40000", dos.getValoresNoAdmitidos().get("credito.cantidadCuotas"));
        Assertions.assertTrue(quedoComoNoAdmitido(dos, 1000));
        Assertions.assertTrue(quedoComoNoAdmitido(dos, 40000));
        Assertions.assertFalse(quedoComoNoAdmitido(dos, 100), "100 está dentro de «1000» pero no es ese valor");
        Assertions.assertFalse(quedoComoNoAdmitido(dos, 4), "ni dentro de «40000»");
    }

    /**
     * Un número negativo (I5-01): N1 pasa un {@code Integer} negativo como texto con su signo y el getter devuelve
     * {@code "-1"}; el setter de {@code Tg*} ya no completa con ceros un valor que no son todos dígitos, así que llega
     * tal cual, {@code "-1"} (jbs-sifen, JBSSIF·I7-280; antes {@code "0-1"}). La validación lo informa.
     */
    @Test
    public void unNegativoLlegaTalCualYLoInformaLaValidacion() throws Exception {
        Comprobante comprobante = valida().numero(-1, 1, 1).build();
        Assertions.assertEquals("-1", comprobante.getEstablecimiento());
        Assertions.assertEquals("-1", cliente.toDocument(comprobante).getgTimb().getdEst());
        Assertions.assertTrue(cliente.validate(comprobante).getErrores().stream().anyMatch(e -> e.getRuta().equals("establecimiento")));
        DocumentoAsociado d = DocumentoAsociado.impreso("12345678", -1, 1, 1, 1, LocalDate.of(2026, 10, 1));
        Assertions.assertEquals("-1", d.getEstablecimiento());
        Assertions.assertEquals("-1", cliente.toDocument(CasosEntrada.de22().documentoAsociado(d).build()).getgCamDEAsocList().get(1)
                .getdEstDocAso());
    }
}
