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
package org.javabeanstack.data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import org.javabeanstack.annotation.ColumnFunction;
import org.javabeanstack.annotation.ColumnSource;
import org.javabeanstack.data.ViewModelMapper.MappingException;
import org.javabeanstack.data.ViewModelMapper.Origin;
import org.javabeanstack.data.ViewModelMapper.Selection;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas unitarias de {@link ViewModelMapper}, sin base ni servidor: cada
 * regla de origen, caminos de uno y de varios saltos, tramo nulo, tipos,
 * expresiones, columnas sin origen, modelo de vista <b>sin {@code @Entity} ni
 * {@code DataRow}</b> y lectura del id de una asociación sin inicializar el
 * proxy (con un proxy de prueba: el de Hibernate se verifica en runtime,
 * {@code A20}).
 *
 * @author Jorge Enciso
 */
public class ViewModelMapperTest {

    // ------------------------------------------------------------------
    // Modelo de prueba: tablas (entidades)
    // ------------------------------------------------------------------

    @Entity
    @Table(name = "empresa")
    public static class Empresa {
        @Id
        @Column(name = "idempresa")
        private Long idempresa;
        @Column(name = "nombre")
        private String nombre;

        public Empresa() {
        }

        public Empresa(Long idempresa, String nombre) {
            this.idempresa = idempresa;
            this.nombre = nombre;
        }

        public Long getIdempresa() {
            return idempresa;
        }

        public String getNombre() {
            return nombre;
        }
    }

    @Entity
    @Table(name = "moneda")
    public static class Moneda {
        @Id
        @Column(name = "idmoneda")
        private Long idmoneda;
        @Column(name = "codigo")
        private String codigo;
        @JoinColumn(name = "idempresa", referencedColumnName = "idempresa")
        @ManyToOne
        private Empresa empresa;

        public Moneda() {
        }

        public Moneda(Long idmoneda, String codigo, Empresa empresa) {
            this.idmoneda = idmoneda;
            this.codigo = codigo;
            this.empresa = empresa;
        }

        public Long getIdmoneda() {
            return idmoneda;
        }

        public String getCodigo() {
            return codigo;
        }

        public Empresa getEmpresa() {
            return empresa;
        }
    }

    /**
     * Proxy de prueba, como el de Hibernate: sus campos quedan nulos, el
     * getter del id contesta sin «inicializar» y cualquier otro getter cuenta
     * una inicialización.
     */
    public static class MonedaProxy extends Moneda {
        private final Long id;
        private final Moneda real;
        private int initializations;

        public MonedaProxy(Long id, Moneda real) {
            this.id = id;
            this.real = real;
        }

        @Override
        public Long getIdmoneda() {
            return id;
        }

        @Override
        public String getCodigo() {
            initializations++;
            return real.getCodigo();
        }

        @Override
        public Empresa getEmpresa() {
            initializations++;
            return real.getEmpresa();
        }
    }

    @Entity
    @Table(name = "cotizacion")
    public static class Cotizacion {
        @Id
        @Column(name = "idcotizacion")
        private Long idcotizacion;
        @JoinColumn(name = "idmoneda", referencedColumnName = "idmoneda", nullable = false)
        @ManyToOne
        private Moneda moneda;
        @Column(name = "fecha")
        private LocalDateTime fecha;
        @Column(name = "tcompra")
        private BigDecimal tcompra;
        @Column(name = "promedio")
        private Boolean promedio;
        @Column(name = "firma")
        private String firma;
        @Column(name = "cuotas")
        private Integer cuotas;
        @Column(name = "letra")
        private Character letra;
        @Column(name = "clase")
        private String clase;

        public Cotizacion() {
        }

        public Long getIdcotizacion() {
            return idcotizacion;
        }

        public Moneda getMoneda() {
            return moneda;
        }

        public LocalDateTime getFecha() {
            return fecha;
        }

        public BigDecimal getTcompra() {
            return tcompra;
        }

        public Boolean getPromedio() {
            return promedio;
        }

        public String getFirma() {
            return firma;
        }

        public Integer getCuotas() {
            return cuotas;
        }

        public Character getLetra() {
            return letra;
        }

        public String getClase() {
            return clase;
        }
    }

    // ------------------------------------------------------------------
    // Modelos de vista: sin @Entity, sin @Table, sin @Id y sin DataRow
    // ------------------------------------------------------------------

    public static class CotizacionView {
        @ColumnFunction(formula = "fn_idcotizacion(:idcotizacion,:fecha,:moneda,:idempresa)")
        @Column(name = "idcotizacion")
        private Long idcotizacion;
        @ColumnFunction(formula = "fn_idmoneda(:idmoneda,:moneda,:idempresa)", classMapped = "x.y.Moneda")
        @Column(name = "idmoneda")
        private Long idmoneda;
        @ColumnFunction(formula = ":fecha")
        @Column(name = "fecha")
        private LocalDateTime fecha;
        @ColumnFunction(formula = "")
        @Column(name = "tcompra")
        private BigDecimal tcompra;
        @Column(name = "promedio")
        private Boolean promedio;
        @Transient
        @Column(name = "fechacreacion")
        private LocalDateTime fechacreacion;
        @Column(name = "firma")
        private String firma;
        @ColumnSource(path = "moneda.codigo")
        @Column(name = "moneda")
        private String moneda;
        @ColumnSource(path = "moneda.empresa.nombre")
        @Column(name = "empresanombre")
        private String empresanombre;
        @ColumnSource(path = "moneda.empresa.idempresa")
        @Column(name = "idempresa")
        private Long idempresa;
        @ColumnSource(expression = "case when o.promedio = true then 'S' else 'N' end")
        @Column(name = "espromedio")
        private String espromedio;
        @Column(name = "cuotas")
        private Long cuotas;
        @Column(name = "letra")
        private String letra;
        @Column(name = "clase")
        private Character clase;
        @Column(name = "foto")
        private byte[] foto;
        private String sinColumna;
    }

    /** Convención por la columna de unión: {@code idmoneda} sin anotar. */
    public static class CotizacionConventionView {
        @Column(name = "idmoneda")
        private Long idmoneda;
        @Column(name = "fecha")
        private LocalDateTime fecha;
    }

    /** Errores de configuración, uno por columna. */
    public static class CotizacionBadView {
        @Column(name = "idcotizacion")
        private Long idcotizacion;
        @Column(name = "moneda")
        private String moneda;
        @Column(name = "inexistente")
        private String inexistente;
        @ColumnSource(path = "moneda.nada")
        @Column(name = "tramomalo")
        private String tramomalo;
        @ColumnSource(path = "moneda.codigo", expression = "o.firma")
        @Column(name = "ambos")
        private String ambos;
        @ColumnSource
        @Column(name = "ninguno")
        private String ninguno;
        @ColumnSource(path = "fecha.year")
        @Column(name = "escalar")
        private Integer escalar;
        @Column(name = "tcompra")
        private Integer tcompra;
        @ColumnFunction(formula = "fn_idnada(:idnada)", classMapped = "x.y.Nada")
        @Column(name = "idnada")
        private Long idnada;
    }

    /** Vista leída como entidad: origen y destino son la misma clase. */
    public static class MonedaView {
        @Column(name = "idmoneda")
        private Long idmoneda;
        @Column(name = "codigo")
        private String codigo;

        public MonedaView(Long idmoneda, String codigo) {
            this.idmoneda = idmoneda;
            this.codigo = codigo;
        }
    }

    // ------------------------------------------------------------------
    // Datos
    // ------------------------------------------------------------------

    private static Cotizacion cotizacion(Moneda moneda) {
        Cotizacion row = new Cotizacion();
        row.idcotizacion = 10L;
        row.moneda = moneda;
        row.fecha = LocalDateTime.of(2026, 11, 29, 0, 0);
        row.tcompra = new BigDecimal("7350.50");
        row.promedio = Boolean.TRUE;
        row.firma = "abc";
        row.cuotas = 12;
        row.letra = 'Z';
        row.clase = "K";
        return row;
    }

    private static Moneda dolar() {
        return new Moneda(2L, "USD", new Empresa(6L, "TEST MAKER 8"));
    }

    // ------------------------------------------------------------------
    // Pruebas
    // ------------------------------------------------------------------

    @Test
    public void elModeloDeVistaNoEsEntidadNiDataRow() {
        assertFalse(CotizacionView.class.isAnnotationPresent(Entity.class));
        assertFalse(CotizacionView.class.isAnnotationPresent(Table.class));
        assertFalse(IDataRow.class.isAssignableFrom(CotizacionView.class));
        ViewModelMapper mapper = ViewModelMapper.of(Cotizacion.class, CotizacionView.class);
        assertEquals(Arrays.asList("idcotizacion", "idmoneda", "fecha", "tcompra", "promedio", "firma",
                "moneda", "empresanombre", "idempresa", "espromedio", "cuotas", "letra", "clase"),
                mapper.getColumnNames(), "con @Column, sin @Transient y sin byte[], en orden de declaración");
        assertEquals(Collections.singletonList("foto"), mapper.getBinaryColumns());
    }

    @Test
    public void cadaReglaDeOrigen() {
        ViewModelMapper mapper = ViewModelMapper.of(Cotizacion.class, CotizacionView.class);
        assertEquals(Origin.ROW_ID, mapper.getOrigin("idcotizacion"));
        assertEquals(Origin.ASSOCIATION_ID, mapper.getOrigin("idmoneda"));
        assertEquals(Origin.SAME_NAME, mapper.getOrigin("fecha"));
        assertEquals(Origin.SAME_NAME, mapper.getOrigin("tcompra"));
        assertEquals(Origin.CONVENTION, mapper.getOrigin("promedio"));
        assertEquals(Origin.CONVENTION, mapper.getOrigin("firma"));
        assertEquals(Origin.PATH, mapper.getOrigin("moneda"));
        assertEquals(Origin.PATH, mapper.getOrigin("empresanombre"));
        assertEquals(Origin.EXPRESSION, mapper.getOrigin("espromedio"));
        assertEquals("moneda.idmoneda", mapper.describeOrigin("idmoneda"));
        assertEquals("moneda.empresa.nombre", mapper.describeOrigin("EMPRESANOMBRE"));
    }

    @Test
    public void convierteUnaFilaEnElOrdenDeLasColumnas() {
        Selection selection = ViewModelMapper.of(Cotizacion.class, CotizacionView.class)
                .selectExcluding(Collections.singleton("espromedio")).check();
        assertFalse(selection.hasExpressions());
        Object[] values = selection.values(cotizacion(dolar()));
        assertArrayEquals(new Object[]{10L, 2L, LocalDateTime.of(2026, 11, 29, 0, 0), new BigDecimal("7350.50"),
            Boolean.TRUE, "abc", "USD", "TEST MAKER 8", 6L, 12L, "Z", 'K'}, values);
        assertEquals(Long.class, values[9].getClass(), "Integer → Long, conversión exacta");
        assertEquals(Arrays.asList(Long.class, Long.class, LocalDateTime.class, BigDecimal.class, Boolean.class,
                String.class, String.class, String.class, Long.class, Long.class, String.class, Character.class),
                selection.getColumnTypes());
    }

    @Test
    public void tramoNuloDaNulo() {
        Selection selection = ViewModelMapper.of(Cotizacion.class, CotizacionView.class)
                .select(Arrays.asList("idmoneda", "moneda", "empresanombre", "fecha"));
        Object[] sinMoneda = selection.values(cotizacion(null));
        assertArrayEquals(new Object[]{null, null, null, LocalDateTime.of(2026, 11, 29, 0, 0)}, sinMoneda);
        Object[] sinEmpresa = selection.values(cotizacion(new Moneda(3L, "EUR", null)));
        assertArrayEquals(new Object[]{3L, "EUR", null, LocalDateTime.of(2026, 11, 29, 0, 0)}, sinEmpresa);
    }

    @Test
    public void elIdDeLaAsociacionNoInicializaElProxy() {
        MonedaProxy proxy = new MonedaProxy(2L, dolar());
        assertNull(((Moneda) proxy).codigo, "en el proxy los campos valen nulo");
        Selection ids = ViewModelMapper.of(Cotizacion.class, CotizacionView.class)
                .select(Arrays.asList("idcotizacion", "idmoneda"));
        assertArrayEquals(new Object[]{10L, 2L}, ids.values(cotizacion(proxy)));
        assertEquals(0, proxy.initializations, "el id se pide por su getter, sin inicializar");
        Selection camino = ViewModelMapper.of(Cotizacion.class, CotizacionView.class)
                .select(Collections.singletonList("moneda"));
        assertArrayEquals(new Object[]{"USD"}, camino.values(cotizacion(proxy)),
                "los caminos se leen por getter: el campo del proxy es nulo");
        assertEquals(1, proxy.initializations);
    }

    @Test
    public void convencionPorLaColumnaDeUnion() {
        ViewModelMapper mapper = ViewModelMapper.of(Cotizacion.class, CotizacionConventionView.class);
        assertEquals(Origin.CONVENTION, mapper.getOrigin("idmoneda"));
        assertEquals("moneda.idmoneda", mapper.describeOrigin("idmoneda"));
        Object[] values = mapper.selectExcluding(null).check().values(cotizacion(dolar()));
        assertArrayEquals(new Object[]{2L, LocalDateTime.of(2026, 11, 29, 0, 0)}, values);
    }

    @Test
    public void columnasSinOrigenSeInformanJuntas() {
        ViewModelMapper mapper = ViewModelMapper.of(Cotizacion.class, CotizacionBadView.class);
        Selection selection = mapper.selectExcluding(null);
        assertFalse(selection.isValid());
        assertEquals(Arrays.asList("moneda", "inexistente", "tramomalo", "ambos", "ninguno", "escalar",
                "tcompra", "idnada"), selection.getMissingColumns());
        Map<String, String> problems = selection.getProblems();
        assertTrue(problems.get("moneda").contains("asociación"), problems.get("moneda"));
        assertTrue(problems.get("inexistente").contains("sin origen"), problems.get("inexistente"));
        assertTrue(problems.get("tramomalo").contains("«nada»"), problems.get("tramomalo"));
        assertTrue(problems.get("ambos").contains("uno solo"), problems.get("ambos"));
        assertTrue(problems.get("ninguno").contains("uno solo"), problems.get("ninguno"));
        assertTrue(problems.get("escalar").contains("no es una asociación"), problems.get("escalar"));
        assertTrue(problems.get("tcompra").contains("tipo incompatible"), problems.get("tcompra"));
        assertTrue(problems.get("idnada").contains("no existe la asociación"), problems.get("idnada"));
        MappingException error = assertThrows(MappingException.class, selection::check);
        assertEquals(selection.getMissingColumns(), error.getColumns());
        assertTrue(error.getMessage().startsWith("Columnas de CotizacionBadView sin origen en Cotizacion: moneda ("),
                error.getMessage());
        assertThrows(MappingException.class, () -> selection.values(cotizacion(dolar())));
        // Excluidas, ya no cuentan: el plan cacheado no depende de EXCLUDE.
        Selection ok = mapper.selectExcluding(Arrays.asList("MONEDA", "inexistente", "tramomalo", "ambos",
                "ninguno", "escalar", "tcompra", "idnada"));
        assertTrue(ok.isValid());
        assertArrayEquals(new Object[]{10L}, ok.check().values(cotizacion(dolar())));
    }

    /**
     * La copia no toca las fechas ni los lógicos: la medianoche del cambio de
     * hora (2014-10-05 00:00 en America/Asuncion) y un {@code Boolean} salen
     * tal como los trae la entidad. Si la hora llega corrida, se corrió al
     * leerla (JDBC/Hibernate), antes de la copia.
     */
    @Test
    public void fechasYLogicosPasanSinCambios() {
        Cotizacion row = cotizacion(dolar());
        row.fecha = LocalDateTime.of(2014, 10, 5, 0, 0);
        row.promedio = Boolean.FALSE;
        Selection selection = ViewModelMapper.of(Cotizacion.class, CotizacionView.class)
                .select(Arrays.asList("fecha", "promedio"));
        Object[] values = selection.values(row);
        assertSame(row.fecha, values[0]);
        assertSame(Boolean.FALSE, values[1]);
        assertEquals(Arrays.asList(LocalDateTime.class, Boolean.class), selection.getColumnTypes());
    }

    @Test
    public void conversionesDeCaracter() {
        Selection selection = ViewModelMapper.of(Cotizacion.class, CotizacionView.class)
                .select(Arrays.asList("letra", "clase"));
        Cotizacion row = cotizacion(dolar());
        assertArrayEquals(new Object[]{"Z", 'K'}, selection.values(row));
        row.clase = "";
        assertArrayEquals(new Object[]{"Z", null}, selection.values(row));
        row.clase = "KL";
        IllegalStateException error = assertThrows(IllegalStateException.class, () -> selection.values(row));
        assertTrue(error.getMessage().contains("«clase»"), error.getMessage());
    }

    @Test
    public void proyeccionPorRegla() {
        Selection selection = ViewModelMapper.of(Cotizacion.class, CotizacionView.class).selectExcluding(null).check();
        String order = AssociationOrderBy.rewrite(Cotizacion.class, "o", "moneda.codigo");
        String tail = " from Cotizacion o  where idcotizacion > 0 order by " + order;
        String projected = selection.projectSelect("select o" + tail, null);
        assertEquals("select o.idcotizacion, o.moneda.idmoneda, o.fecha, o.tcompra, o.promedio, o.firma, "
                + "(select jbs_vm7.codigo from Moneda jbs_vm7 where jbs_vm7 = o.moneda), "
                + "(select jbs_vm8.empresa.nombre from Moneda jbs_vm8 where jbs_vm8 = o.moneda), "
                + "(select jbs_vm9.empresa.idempresa from Moneda jbs_vm9 where jbs_vm9 = o.moneda), "
                + "(case when o.promedio = true then 'S' else 'N' end), o.cuotas, o.letra, o.clase" + tail, projected,
                "cada regla con su término; el from, el filtro y el orden reescrito quedan iguales");
        assertTrue(order.contains("jbs_ob1"), order);
        assertEquals("o.moneda.idmoneda", ViewModelMapper.of(Cotizacion.class, CotizacionView.class)
                .getSelectTerm("idmoneda"), "el id de la asociación se lee de la clave foránea, sin join");
        // Una fila proyectada: un valor por columna, llevado al tipo del modelo de vista.
        Object[] values = selection.values(new Object[]{10L, 2L, LocalDateTime.of(2026, 11, 29, 0, 0),
            new BigDecimal("7350.50"), Boolean.TRUE, "abc", "USD", null, null, "S", 12, 'Z', "K"});
        assertArrayEquals(new Object[]{10L, 2L, LocalDateTime.of(2026, 11, 29, 0, 0), new BigDecimal("7350.50"),
            Boolean.TRUE, "abc", "USD", null, null, "S", 12L, "Z", 'K'}, values);
        assertEquals(Long.class, values[10].getClass(), "Integer → Long");
        assertThrows(IllegalArgumentException.class, () -> selection.values(new Object[]{10L}),
                "un valor por columna");
        assertThrows(IllegalArgumentException.class, () -> selection.projectSelect("select c from Cotizacion c", null));
        assertThrows(IllegalArgumentException.class, () -> selection.projectSelect("select distinct o from Cotizacion o", null));
    }

    /** Las columnas excluidas no entran en la lista de la selección. */
    @Test
    public void lasExcluidasNoEntranEnLaProyeccion() {
        Selection selection = ViewModelMapper.of(Cotizacion.class, CotizacionView.class)
                .selectExcluding(Arrays.asList("empresanombre", "IDEMPRESA", "espromedio", "cuotas", "letra", "clase"));
        assertFalse(selection.hasExpressions());
        assertEquals("select o.idcotizacion, o.moneda.idmoneda, o.fecha, o.tcompra, o.promedio, o.firma, "
                + "(select jbs_vm7.codigo from Moneda jbs_vm7 where jbs_vm7 = o.moneda) from Cotizacion o",
                selection.projectSelect("select o from Cotizacion o", null));
    }

    /** Con columnas sin origen no se arma la sentencia: sale el error con la lista (D89). */
    @Test
    public void sinOrigenNoSeProyecta() {
        Selection selection = ViewModelMapper.of(Cotizacion.class, CotizacionBadView.class).selectExcluding(null);
        MappingException error = assertThrows(MappingException.class,
                () -> selection.projectSelect("select o from Cotizacion o", null));
        assertEquals(selection.getMissingColumns(), error.getColumns());
        assertThrows(MappingException.class, () -> selection.values(new Object[selection.getColumnNames().size()]));
    }

    /**
     * Un servicio que ya proyecta ({@code ItemmovimientoSrv} agrega
     * {@code status}): su columna se reemplaza por las del plan, que no
     * cargan la entidad; el resto de la sentencia queda igual.
     */
    @Test
    public void servicioQueProyectaSeReemplaza() {
        Selection selection = ViewModelMapper.of(Cotizacion.class, CotizacionView.class)
                .select(Arrays.asList("idcotizacion", "moneda"));
        String service = "select o, function('fn_getitemmovstatus',o.iditemmovimiento,o.idnro,:today) as status"
                + "  from Cotizacion o where (iddocumento='VR' or firma = 'x from y') order by o.fecha";
        String projected = selection.projectSelect(service, null);
        assertEquals("select o.idcotizacion, (select jbs_vm7.codigo from Moneda jbs_vm7 where jbs_vm7 = o.moneda)"
                + " from Cotizacion o where (iddocumento='VR' or firma = 'x from y') order by o.fecha", projected,
                "el from de la sentencia principal es el primero fuera de paréntesis y de literales");
        assertFalse(projected.contains("status"));
    }

    /** Tabla con una asociación unida por otra columna y una inversa: subconsulta por la raíz. */
    public static class Cuenta {
        @Id
        @Column(name = "idcuenta")
        private Long idcuenta;
        @JoinColumn(name = "codmoneda", referencedColumnName = "codigo")
        @ManyToOne
        private Moneda moneda;
        @jakarta.persistence.OneToOne(mappedBy = "cuenta")
        private Empresa titular;

        public Moneda getMoneda() {
            return moneda;
        }

        public Empresa getTitular() {
            return titular;
        }
    }

    public static class CuentaView {
        @ColumnFunction(formula = "fn_idmoneda(:idmoneda)", classMapped = "x.y.Moneda")
        @Column(name = "codmoneda")
        private String codmoneda;
        @ColumnSource(path = "moneda.empresa.nombre")
        @Column(name = "empresa")
        private String empresa;
        @ColumnSource(path = "titular.nombre")
        @Column(name = "titular")
        private String titular;
    }

    @Test
    public void subconsultaPorLaRaizSinClaveForaneaSimple() {
        ViewModelMapper mapper = ViewModelMapper.of(Cuenta.class, CuentaView.class);
        assertEquals("(select jbs_vm1.moneda.codigo from Cuenta jbs_vm1 where jbs_vm1 = o)",
                mapper.getSelectTerm("codmoneda"), "une por otra columna que la clave del destino");
        assertEquals("(select jbs_vm2.moneda.empresa.nombre from Cuenta jbs_vm2 where jbs_vm2 = o)",
                mapper.getSelectTerm("empresa"), "todo camino que pasa por esa asociación");
        assertEquals("(select jbs_vm3.titular.nombre from Cuenta jbs_vm3 where jbs_vm3 = o)",
                mapper.getSelectTerm("titular"), "lado inverso de un @OneToOne");
    }

    /** Modelo con expresiones de tipos distintos, para la conversión en la primera fila. */
    public static class CotizacionCalcView {
        @ColumnSource(expression = "function('{schema}.fn_getctbnro', o.idcotizacion)")
        @Column(name = "ctbnro")
        private Long ctbnro;
        @ColumnSource(expression = "o.tcompra * 2")
        @Column(name = "doble")
        private BigDecimal doble;
        @ColumnSource(expression = "o.cuotas")
        @Column(name = "cuotas")
        private Short cuotas;
    }

    @Test
    public void expresionesConConstantesYConversionExacta() {
        Selection selection = ViewModelMapper.of(Cotizacion.class, CotizacionCalcView.class)
                .selectExcluding(null).check();
        Map<String, String> constants = new HashMap<>();
        constants.put("schema", "datos");
        assertTrue(selection.hasExpressions());
        assertEquals("select (function('datos.fn_getctbnro', o.idcotizacion)), (o.tcompra * 2), (o.cuotas) FROM Cotizacion o",
                selection.projectSelect("SELECT o FROM Cotizacion o", constants));
        Object[] values = selection.values(new Object[]{15, 3, 4});
        assertArrayEquals(new Object[]{15L, new BigDecimal("3"), (short) 4}, values,
                "Integer → Long, → BigDecimal y → Short si el valor cabe");
        IllegalStateException conPerdida = assertThrows(IllegalStateException.class,
                () -> selection.values(new Object[]{new BigDecimal("2.5"), 1, 1}));
        assertTrue(conPerdida.getMessage().contains("«ctbnro»"), conPerdida.getMessage());
        assertThrows(IllegalStateException.class, () -> selection.values(new Object[]{1, 1, 70000}),
                "no cabe en Short");
        IllegalStateException otroTipo = assertThrows(IllegalStateException.class,
                () -> selection.values(new Object[]{"abc", 1, 1}));
        assertTrue(otroTipo.getMessage().contains("recibió String"), otroTipo.getMessage());
        IllegalStateException sinBase = assertThrows(IllegalStateException.class,
                () -> selection.values(cotizacion(dolar())));
        assertTrue(sinBase.getMessage().contains("expresiones"), sinBase.getMessage());
    }

    /** Tabla que guarda la clave foránea como escalar, con la asociación transitoria. */
    public static class Movimiento {
        @Id
        @Column(name = "idmovimiento")
        private Long idmovimiento;
        @Column(name = "idcajalog")
        private Long idcajalog;
        @Transient
        private Moneda cajalog;
        @Transient
        private String nota;

        public Long getIdmovimiento() {
            return idmovimiento;
        }

        public Long getIdcajalog() {
            return idcajalog;
        }

        public Moneda getCajalog() {
            return cajalog;
        }

        public String getNota() {
            return nota;
        }

        /** Calculado en Java, sin campo: no es origen implícito. */
        public Long getTotal() {
            return 99L;
        }
    }

    public static class MovimientoView {
        @ColumnFunction(formula = "fn_idcajalog(:idcajalog,:caja,:idempresa,:cajalog)", classMapped = "x.y.Cajalog")
        @Column(name = "idcajalog")
        private Long idcajalog;
        @Column(name = "nota")
        private String nota;
        @ColumnSource(path = "nota")
        @Column(name = "notaexplicita")
        private String notaexplicita;
        @ColumnFunction(formula = ":total")
        @Column(name = "total")
        private Long total;
        @ColumnSource(path = "total")
        @Column(name = "totalexplicito")
        private Long totalexplicito;
    }

    @Test
    public void claveForaneaEscalarYAtributosTransitorios() {
        ViewModelMapper mapper = ViewModelMapper.of(Movimiento.class, MovimientoView.class);
        assertEquals(Origin.ASSOCIATION_ID, mapper.getOrigin("idcajalog"));
        assertEquals("o.idcajalog", mapper.getSelectTerm("idcajalog"), "el escalar de la clave foránea");
        assertEquals(Origin.NONE, mapper.getOrigin("nota"), "un @Transient de la tabla no es origen implícito");
        assertEquals(Origin.NONE, mapper.getOrigin("total"), "un getter sin campo no es origen implícito");
        // Un camino explícito tampoco puede apuntarles (§8.11.7): JPQL no navega lo que no se persiste.
        assertEquals(Origin.NONE, mapper.getOrigin("notaexplicita"));
        assertTrue(mapper.describeOrigin("notaexplicita").contains("no se persiste"), mapper.describeOrigin("notaexplicita"));
        assertEquals(Origin.NONE, mapper.getOrigin("totalexplicito"));
        assertTrue(mapper.describeOrigin("totalexplicito").contains("usar expression"), mapper.describeOrigin("totalexplicito"));
        MappingException error = assertThrows(MappingException.class, () -> mapper.selectExcluding(null).check());
        assertEquals(Arrays.asList("nota", "notaexplicita", "total", "totalexplicito"), error.getColumns());
        Movimiento row = new Movimiento();
        row.idcajalog = 77L;
        assertArrayEquals(new Object[]{77L}, mapper.select(Collections.singletonList("idcajalog")).check().values(row));
        assertEquals("select o.idcajalog from Movimiento o",
                mapper.select(Collections.singletonList("idcajalog")).projectSelect("select o from Movimiento o", null));
    }

    @Test
    public void mismaClaseNoConvierte() {
        ViewModelMapper mapper = ViewModelMapper.of(MonedaView.class, MonedaView.class);
        assertEquals(Origin.IDENTITY, mapper.getOrigin("idmoneda"));
        assertArrayEquals(new Object[]{"PYG", 1L}, mapper.select(Arrays.asList("codigo", "idmoneda"))
                .check().values(new MonedaView(1L, "PYG")));
    }

    @Test
    public void columnaInexistenteEnLaSeleccion() {
        ViewModelMapper mapper = ViewModelMapper.of(Cotizacion.class, CotizacionView.class);
        assertThrows(IllegalArgumentException.class, () -> mapper.select(Collections.singletonList("foto")));
        assertThrows(IllegalArgumentException.class, () -> mapper.select(Collections.singletonList("sinColumna")));
        assertThrows(IllegalArgumentException.class, () -> ViewModelMapper.of(null, CotizacionView.class));
        // Sin distinguir mayúsculas.
        assertEquals(Collections.singletonList("empresanombre"),
                mapper.select(Collections.singletonList("EmpresaNombre")).getColumnNames());
    }

    @Test
    public void elPlanSeArmaUnaVezYEsSeguroEntreHilos() throws Exception {
        assertSame(ViewModelMapper.of(Cotizacion.class, CotizacionView.class),
                ViewModelMapper.of(Cotizacion.class, CotizacionView.class));
        int threads = 16;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        Set<ViewModelMapper> seen = ConcurrentHashMap.newKeySet();
        Set<List<Object>> results = ConcurrentHashMap.newKeySet();
        try {
            for (int i = 0; i < threads; i++) {
                pool.submit(() -> {
                    start.await();
                    ViewModelMapper mapper = ViewModelMapper.of(Cotizacion.class, CotizacionConventionView.class);
                    seen.add(mapper);
                    for (int j = 0; j < 200; j++) {
                        results.add(Arrays.asList(mapper.selectExcluding(null).values(cotizacion(dolar()))));
                    }
                    return null;
                });
            }
            start.countDown();
        } finally {
            pool.shutdown();
            assertTrue(pool.awaitTermination(30, TimeUnit.SECONDS));
        }
        assertEquals(1, seen.size(), "un solo plan por par de clases");
        assertEquals(1, results.size(), "todas las conversiones dan lo mismo");
    }

    // ------------------------------------------------------------------
    // Columnas de un carácter (XLSEXP I8-22, §8.11.10)
    // ------------------------------------------------------------------

    /**
     * Tabla con columnas de un carácter en las dos formas de Java: como
     * {@code Character} / {@code char} (lo que genera el modelo para un
     * {@code char(1)}) y como {@code String}.
     */
    @Entity
    @Table(name = "persona")
    public static class Persona {
        @Id
        @Column(name = "idpersona")
        private Long idpersona;
        @Column(name = "sexo")
        private Character sexo;
        @Column(name = "estado")
        private char estado;
        @Column(name = "estadocivil")
        private String estadocivil;
        @Column(name = "tipo")
        private String tipo;

        public Long getIdpersona() {
            return idpersona;
        }

        public Character getSexo() {
            return sexo;
        }

        public char getEstado() {
            return estado;
        }

        public String getEstadocivil() {
            return estadocivil;
        }

        public String getTipo() {
            return tipo;
        }
    }

    /** Modelo de vista con los tipos al revés que la tabla. */
    public static class PersonaView {
        @Column(name = "sexo")
        private String sexo;
        @Column(name = "estado")
        private String estado;
        @Column(name = "estadocivil")
        private Character estadocivil;
        @Column(name = "tipo")
        private char tipo;
    }

    private static Persona persona(Character sexo, char estado, String estadocivil, String tipo) {
        Persona row = new Persona();
        row.idpersona = 1L;
        row.sexo = sexo;
        row.estado = estado;
        row.estadocivil = estadocivil;
        row.tipo = tipo;
        return row;
    }

    /**
     * {@code Character} y {@code char} a {@code String} y {@code String} a
     * {@code Character} y {@code char}, por las dos entradas: la fila
     * proyectada ({@code values(Object[])}, lo que entrega la lectura con
     * cursor) y la entidad ({@code values(entidad)}, la grilla no lazy). El
     * valor sale igual al de la columna, sin relleno agregado ni quitado (el
     * blanco de un {@code char(1)} sale como blanco) y el nulo como nulo.
     */
    @Test
    public void columnasDeUnCaracterEnLasDosEntradas() {
        Selection selection = ViewModelMapper.of(Persona.class, PersonaView.class)
                .select(Arrays.asList("sexo", "estado", "estadocivil", "tipo")).check();
        assertEquals(Arrays.asList(String.class, String.class, Character.class, Character.class),
                selection.getColumnTypes(), "char se trata como Character");

        // Valores de una letra.
        Object[] esperado = {"M", "A", 'C', 'F'};
        assertArrayEquals(esperado, selection.values(new Object[]{'M', 'A', "C", "F"}));
        assertArrayEquals(esperado, selection.values(persona('M', 'A', "C", "F")));

        // El blanco de un char(1) no se recorta ni se vuelve nulo.
        Object[] blancos = {" ", " ", ' ', ' '};
        assertArrayEquals(blancos, selection.values(new Object[]{' ', ' ', " ", " "}));
        assertArrayEquals(blancos, selection.values(persona(' ', ' ', " ", " ")));

        // El nulo sale nulo (char primitivo no tiene nulo: solo por la proyección).
        assertArrayEquals(new Object[]{null, null, null, null},
                selection.values(new Object[]{null, null, null, null}));
        assertArrayEquals(new Object[]{null, "A", null, null},
                selection.values(persona(null, 'A', null, null)));

        // Si la proyección ya trae el tipo del destino, pasa sin tocar.
        assertArrayEquals(new Object[]{"M", "A", 'C', 'F'},
                selection.values(new Object[]{"M", "A", 'C', 'F'}));
    }

    /**
     * Bordes de {@code String} a {@code Character}: el texto vacío no tiene
     * carácter y sale nulo; más de un carácter es un error con el nombre de la
     * columna, nunca un recorte (tampoco de un relleno a la derecha).
     */
    @Test
    public void columnasDeUnCaracterBordes() {
        Selection selection = ViewModelMapper.of(Persona.class, PersonaView.class)
                .select(Arrays.asList("estadocivil", "tipo")).check();
        assertArrayEquals(new Object[]{null, null}, selection.values(new Object[]{"", ""}));
        assertArrayEquals(new Object[]{null, null}, selection.values(persona(null, 'A', "", "")));
        IllegalStateException largo = assertThrows(IllegalStateException.class,
                () -> selection.values(new Object[]{"CS", "F"}));
        assertTrue(largo.getMessage().contains("«estadocivil»"), largo.getMessage());
        IllegalStateException relleno = assertThrows(IllegalStateException.class,
                () -> selection.values(persona(null, 'A', "C", "F ")));
        assertTrue(relleno.getMessage().contains("«tipo»"), relleno.getMessage());
    }
}
