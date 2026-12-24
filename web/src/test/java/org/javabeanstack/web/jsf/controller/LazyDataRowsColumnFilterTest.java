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
package org.javabeanstack.web.jsf.controller;

import jakarta.faces.context.FacesContext;
import jakarta.faces.context.FacesContextWrapper;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Transient;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.javabeanstack.data.DataRow;
import org.javabeanstack.data.IDataLink;
import org.javabeanstack.datactrl.uicomponents.IDatatable;
import org.javabeanstack.events.IAppSystemEvents;
import org.javabeanstack.util.IRegionalFormat;
import org.javabeanstack.web.model.ColumnModel;
import org.javabeanstack.web.model.IColumnModel;
import org.javabeanstack.web.util.AppResourceSearcher;
import org.javabeanstack.web.util.FacesContextUtil;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.primefaces.model.FilterMeta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas unitarias de las mejoras transversales de filtrado por columna en
 * {@link LazyDataRows}: soporte {@code @Lob} ({@code cast(... as String)}),
 * omisión de campos {@code @Transient} sin hook, hook componible
 * {@link AbstractDataController#onGetColumnFilter} y tolerancia a entradas
 * parciales o inválidas en números y fechas (plan {@code ACTFIJ}, §9.1.2,
 * {@code CA9-01}).
 */
class LazyDataRowsColumnFilterTest {

    public static class BienRelacionadoTest extends DataRow {
        @Id
        private Long idbien;
        private String codigo;
        @Lob
        private String nombredetallado;
    }

    public static class ActivoLazyTest extends DataRow {
        @Id
        private Long idactivo;
        private String codigo;
        @Lob
        private String nombredetallado;
        private Long correlativo;
        private Integer vidautil;
        private Short modo;
        private BigDecimal valororigen;
        private Double tasaDouble;
        private Float factorFloat;
        private BigInteger serieGrande;
        private LocalDateTime fechaentrada;
        private LocalDate fechalocal;
        private Date fechautil;
        private BienRelacionadoTest bien;
        @Transient
        private String depositoNombre;
        @Transient
        private BigDecimal existenciaActual;
        private transient String temporalMemoria;

        @Transient
        public String getEstadoResumen() {
            return "Activo";
        }
    }

    static class ControllerActivoStub extends AbstractDataController<ActivoLazyTest> {
        private List<IColumnModel> columns;
        private IRegionalFormat regionalFormat;

        ControllerActivoStub() {
            setType(ActivoLazyTest.class);
        }

        void setColumns(List<IColumnModel> columns) {
            this.columns = columns;
        }

        void setRegionalFormat(IRegionalFormat regionalFormat) {
            this.regionalFormat = regionalFormat;
        }

        @Override
        public IRegionalFormat getRegionalFormat() {
            return regionalFormat;
        }

        @Override
        protected AppResourceSearcher getAppResource() {
            return null;
        }

        @Override
        public IDatatable getDataTable() {
            if (columns == null) {
                return null;
            }
            InvocationHandler handler = (Object proxy, Method method, Object[] args) -> {
                if ("getColumns".equals(method.getName())) {
                    return columns;
                }
                return null;
            };
            return (IDatatable) Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class[]{IDatatable.class}, handler);
        }

        @Override
        public void configDataTables() {
        }

        @Override
        public void configDataTables(IDatatable dataTable, String nodeName) {
        }

        @Override
        protected IAppSystemEvents getAppSysEvents() {
            return null;
        }

        @Override
        public IDataLink getDAO() {
            return null;
        }

        @Override
        public IDataLink getDAOCatalog() {
            return null;
        }
    }

    private static Map<String, FilterMeta> filters(Object... pairs) {
        Map<String, FilterMeta> map = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            String field = (String) pairs[i];
            map.put(field, FilterMeta.builder().field(field).filterValue(pairs[i + 1]).build());
        }
        return map;
    }

    private static IColumnModel column(String name, String filterMode) {
        ColumnModel col = new ColumnModel();
        col.setName(name);
        col.setFilterMode(filterMode);
        return col;
    }

    private static IRegionalFormat regionalFormat(Locale locale, String datePattern, char dec, char grp) {
        DecimalFormatSymbols sym = DecimalFormatSymbols.getInstance(locale);
        sym.setDecimalSeparator(dec);
        sym.setGroupingSeparator(grp);
        return new IRegionalFormat() {
            @Override
            public Locale getLocale() {
                return locale;
            }

            @Override
            public String getDatePattern() {
                return datePattern;
            }

            @Override
            public String getTimePattern() {
                return "HH:mm:ss";
            }

            @Override
            public String getDateTimePattern() {
                return datePattern + " HH:mm:ss";
            }

            @Override
            public DecimalFormatSymbols getDecimalFormatSymbols() {
                return (DecimalFormatSymbols) sym.clone();
            }

            @Override
            public boolean isGroupingUsed() {
                return true;
            }
        };
    }

    @Test
    @DisplayName("CA9-01: columnas @Lob simples y anidadas usan cast(... as String) en todos los filterMode")
    void testLobFieldsCastAsString() {
        ControllerActivoStub ctrl = new ControllerActivoStub();
        LazyDataRows<ActivoLazyTest> lazy = new LazyDataRows<>(ctrl);

        LazyDataRows.FilterBuildResult res = lazy.buildFilter(filters(
                "codigo", "AF01",
                "nombredetallado", "notebook",
                "bien.nombredetallado", "dell"));

        assertEquals(" upper(o.codigo) like upper(:codigo)"
                + " and  upper(cast(o.nombredetallado as String)) like upper(:nombredetallado)"
                + " and  upper(cast(o.bien.nombredetallado as String)) like upper(:biennombredetallado)",
                res.expression());
        assertEquals("%AF01%", res.params().get("codigo"));
        assertEquals("%notebook%", res.params().get("nombredetallado"));
        assertEquals("%dell%", res.params().get("biennombredetallado"));

        String[][] modos = {
            {"exact", " cast(o.nombredetallado as String) = :nombredetallado"},
            {"exact_trim", " trim(cast(o.nombredetallado as String)) = :nombredetallado"},
            {"exact_ltrim", " ltrim(cast(o.nombredetallado as String)) = :nombredetallado"},
            {"contain_ltrim", " ltrim(upper(cast(o.nombredetallado as String))) like upper(:nombredetallado)"},
            {"contain_rtrim", " rtrim(upper(cast(o.nombredetallado as String))) like upper(:nombredetallado)"}
        };
        for (String[] modo : modos) {
            ctrl.setColumns(Arrays.asList(column("nombredetallado", modo[0])));
            assertEquals(modo[1], lazy.buildFilter(filters("nombredetallado", "dell")).expression(),
                    "Modo " + modo[0]);
        }
    }

    @Test
    @DisplayName("CA9-01: columnas @Transient, transient Java o inexistentes sin hook se omiten silenciosamente")
    void testTransientColumnsOmittedWithoutHook() {
        ControllerActivoStub ctrl = new ControllerActivoStub();
        LazyDataRows<ActivoLazyTest> lazy = new LazyDataRows<>(ctrl);

        LazyDataRows.FilterBuildResult res = lazy.buildFilter(filters(
                "depositoNombre", "CENTRAL",
                "existenciaActual", "1",
                "temporalMemoria", "tmp",
                "estadoResumen", "Activo",
                "columnaOlvidadaEnXml", "x",
                "codigo", "000170"));

        assertEquals(" upper(o.codigo) like upper(:codigo)", res.expression());
        assertEquals(1, res.params().size());
        assertEquals("%000170%", res.params().get("codigo"));
    }

    @Test
    @DisplayName("CA9-01: hook onGetColumnFilter compone columnas @Transient con filtros estándar en una sola pasada")
    void testOnGetColumnFilterComposable() {
        ControllerActivoStub ctrl = new ControllerActivoStub() {
            @Override
            public String onGetColumnFilter(String fieldName, Object filterValue, Map<String, Object> params) {
                if ("depositoNombre".equalsIgnoreCase(fieldName)) {
                    params.put("colDep", "%" + filterValue.toString().trim().toLowerCase() + "%");
                    return "exists (select 1 from Hist h where lower(h.deposito.nombre) like :colDep)";
                }
                if ("temporalMemoria".equalsIgnoreCase(fieldName)) {
                    return "   "; // omitir explícitamente
                }
                return null;
            }
        };
        LazyDataRows<ActivoLazyTest> lazy = new LazyDataRows<>(ctrl);

        LazyDataRows.FilterBuildResult res = lazy.buildFilter(filters(
                "codigo", "0001",
                "depositoNombre", "Central",
                "temporalMemoria", "ignorar",
                "nombredetallado", "Monitor"));

        assertEquals(" upper(o.codigo) like upper(:codigo)"
                + " and  (exists (select 1 from Hist h where lower(h.deposito.nombre) like :colDep))"
                + " and  upper(cast(o.nombredetallado as String)) like upper(:nombredetallado)",
                res.expression());
        assertEquals("%0001%", res.params().get("codigo"));
        assertEquals("%central%", res.params().get("colDep"));
        assertEquals("%Monitor%", res.params().get("nombredetallado"));
        assertFalse(res.params().containsKey("depositoNombre"));
        assertFalse(res.params().containsKey("temporalMemoria"));
    }

    @Test
    @DisplayName("CA9-01: números y fechas parciales o inválidos generan 1 = 0 sin excepción ni parámetro inválido")
    void testInvalidNumbersAndDatesProduceFalsePredicate() {
        ControllerActivoStub ctrl = new ControllerActivoStub();
        ctrl.setRegionalFormat(regionalFormat(Locale.forLanguageTag("es-PY"), "dd/MM/yyyy", ',', '.'));
        LazyDataRows<ActivoLazyTest> lazy = new LazyDataRows<>(ctrl);

        // Entradas parciales o inválidas en cada tipo numérico y de fecha
        Object[][] invalidos = {
            {"correlativo", "abc"},
            {"vidautil", "12,5"},
            {"modo", "999999"},
            {"valororigen", "12..34"},
            {"fechaentrada", "2026"},
            {"fechalocal", "12/"},
            {"fechautil", "25/12/20"}
        };
        for (Object[] caso : invalidos) {
            LazyDataRows.FilterBuildResult res = lazy.buildFilter(filters(caso[0], caso[1]));
            assertEquals(" 1 = 0", res.expression(), "Columna " + caso[0]);
            assertTrue(res.params().isEmpty(), "Sin parámetro inválido para " + caso[0]);
        }

        // Combinado con una columna válida: mantiene la columna válida y 1 = 0
        LazyDataRows.FilterBuildResult mix = lazy.buildFilter(filters("codigo", "AF", "fechaentrada", "12/"));
        assertEquals(" upper(o.codigo) like upper(:codigo) and  1 = 0", mix.expression());
        assertEquals(1, mix.params().size());
    }

    @Test
    @DisplayName("CA9-01: números con separadores regionales (es-PY y en-US) y valores en blanco se procesan limpiamente")
    void testRegionalNumericSeparatorsAndBlankFilters() {
        ControllerActivoStub ctrl = new ControllerActivoStub();
        ctrl.setRegionalFormat(regionalFormat(Locale.forLanguageTag("es-PY"), "dd/MM/yyyy", ',', '.'));
        LazyDataRows<ActivoLazyTest> lazy = new LazyDataRows<>(ctrl);

        LazyDataRows.FilterBuildResult resPy = lazy.buildFilter(filters(
                "correlativo", "1.500",
                "vidautil", "1.200",
                "valororigen", "2.500.000,75",
                "fechaentrada", "   "));
        assertEquals(" o.correlativo = :correlativo and  o.vidautil = :vidautil and  o.valororigen = :valororigen",
                resPy.expression());
        assertEquals(1500L, resPy.params().get("correlativo"));
        assertEquals(1200, resPy.params().get("vidautil"));
        assertEquals(new BigDecimal("2500000.75"), resPy.params().get("valororigen"));

        ctrl.setRegionalFormat(regionalFormat(Locale.US, "MM/dd/yyyy", '.', ','));
        LazyDataRows.FilterBuildResult resUs = lazy.buildFilter(filters(
                "correlativo", "1,500",
                "valororigen", "1,500.50"));
        assertEquals(1500L, resUs.params().get("correlativo"));
        assertEquals(new BigDecimal("1500.50"), resUs.params().get("valororigen"));
    }

    @Test
    @DisplayName("CA9-01: combinación simultánea de @Lob + onGetColumnFilter + fecha parcial '2026' + @Transient sin hook + globalFilter")
    void testCombinedLobHookPartialDateAndTransientWithoutHook() {
        ControllerActivoStub ctrl = new ControllerActivoStub() {
            @Override
            public String onGetColumnFilter(String fieldName, Object filterValue, Map<String, Object> params) {
                if ("depositoNombre".equalsIgnoreCase(fieldName)) {
                    params.put("colDepNombre", "%" + filterValue.toString().trim().toLowerCase(Locale.ROOT) + "%");
                    return "exists (select 1 from Hist h where lower(h.deposito.nombre) like :colDepNombre)";
                }
                return null;
            }
        };
        ctrl.setRegionalFormat(regionalFormat(Locale.forLanguageTag("es-PY"), "dd/MM/yyyy", ',', '.'));
        LazyDataRows<ActivoLazyTest> lazy = new LazyDataRows<>(ctrl);

        LazyDataRows.FilterBuildResult res = lazy.buildFilter(filters(
                FilterMeta.GLOBAL_FILTER_KEY, "global-ignorado",
                "coleccionVacia", List.of(),
                "nombredetallado", "Servidor Rack",
                "depositoNombre", "Central",
                "estadoResumen", "Activo", // @Transient sin hook -> omitido
                "existenciaActual", "1",   // @Transient sin hook -> omitido
                "valororigen", "5.000.000",
                "fechaentrada", "2026"));  // fecha parcial -> 1 = 0 sin excepción

        assertEquals(" upper(cast(o.nombredetallado as String)) like upper(:nombredetallado)"
                + " and  (exists (select 1 from Hist h where lower(h.deposito.nombre) like :colDepNombre))"
                + " and  o.valororigen = :valororigen"
                + " and  1 = 0",
                res.expression());
        assertEquals(3, res.params().size());
        assertEquals("%Servidor Rack%", res.params().get("nombredetallado"));
        assertEquals("%central%", res.params().get("colDepNombre"));
        assertEquals(new BigDecimal("5000000"), res.params().get("valororigen"));
        assertFalse(res.params().containsKey("estadoResumen"));
        assertFalse(res.params().containsKey("existenciaActual"));
        assertFalse(res.params().containsKey("fechaentrada"));
    }

    @Test
    @DisplayName("M9-01: columnas Double, Float y BigInteger normalizan números regionales y emiten 1 = 0 ante textos inválidos o NaN/Infinity")
    void testDoubleFloatAndBigIntegerConversionAndInvalidHandling() {
        ControllerActivoStub ctrl = new ControllerActivoStub();
        ctrl.setRegionalFormat(regionalFormat(Locale.forLanguageTag("es-PY"), "dd/MM/yyyy", ',', '.'));
        LazyDataRows<ActivoLazyTest> lazy = new LazyDataRows<>(ctrl);

        LazyDataRows.FilterBuildResult validos = lazy.buildFilter(filters(
                "tasaDouble", "1.250,75",
                "factorFloat", "12,5",
                "serieGrande", "9.000.000.000.000.000.000.000"));
        assertEquals(" o.tasaDouble = :tasaDouble and  o.factorFloat = :factorFloat and  o.serieGrande = :serieGrande",
                validos.expression());
        assertEquals(Double.valueOf(1250.75d), validos.params().get("tasaDouble"));
        assertEquals(Float.valueOf(12.5f), validos.params().get("factorFloat"));
        assertEquals(new BigInteger("9000000000000000000000"), validos.params().get("serieGrande"));

        Object[][] invalidos = {
            {"tasaDouble", "abc"},
            {"tasaDouble", "NaN"},
            {"tasaDouble", "Infinity"},
            {"tasaDouble", Double.NaN},
            {"factorFloat", "no-num"},
            {"factorFloat", "-Infinity"},
            {"factorFloat", Float.POSITIVE_INFINITY},
            {"serieGrande", "12,5"},
            {"serieGrande", "xyz"}
        };
        for (Object[] caso : invalidos) {
            LazyDataRows.FilterBuildResult inv = lazy.buildFilter(filters(caso[0], caso[1]));
            assertEquals(" 1 = 0", inv.expression(), "Columna " + caso[0] + " con " + caso[1]);
            assertTrue(inv.params().isEmpty(), "Sin parámetro inválido para " + caso[0]);
        }
    }

    /** Controller con una condición propia, una propia vacía y el resto estándar. */
    private static ControllerActivoStub controllerConFiltroPropio() {
        return new ControllerActivoStub() {
            @Override
            public String onGetColumnFilter(String fieldName, Object filterValue, Map<String, Object> params) {
                if ("depositoNombre".equals(fieldName)) {
                    params.put("dep", "%" + filterValue + "%");
                    return " upper(o.a) like upper(:dep) or upper(o.b) like upper(:dep) ";
                }
                return "existenciaActual".equals(fieldName) ? "" : null;
            }
        };
    }

    @Test
    @DisplayName("Términos: uno por filtro que llega al WHERE, con el valor crudo, el fragmento y si es propio")
    void testColumnFilterTerms() {
        LazyDataRows<ActivoLazyTest> lazy = new LazyDataRows<>(controllerConFiltroPropio());

        LazyDataRows.FilterBuildResult res = lazy.buildFilter(filters(
                FilterMeta.GLOBAL_FILTER_KEY, "ignorado",
                "codigo", " AF ",
                "depositoNombre", "Central",
                "existenciaActual", "1", // condición propia vacía -> se omite
                "estadoResumen", "Activo", // @Transient sin hook -> se omite
                "correlativo", "12",
                "fechaentrada", "2026")); // no convertible -> 1 = 0

        assertEquals(List.of(
                new ColumnFilterTerm("codigo", " AF ", "upper(o.codigo) like upper(:codigo)", false),
                new ColumnFilterTerm("depositoNombre", "Central",
                        "(upper(o.a) like upper(:dep) or upper(o.b) like upper(:dep))", true),
                new ColumnFilterTerm("correlativo", "12", "o.correlativo = :correlativo", false),
                new ColumnFilterTerm("fechaentrada", "2026", "1 = 0", false)),
                res.terms());
        assertEquals(" " + res.terms().stream().map(ColumnFilterTerm::expression).collect(Collectors.joining(" and  ")),
                res.expression(), "los términos son exactamente lo que se agregó al WHERE");
        assertThrows(UnsupportedOperationException.class, () -> res.terms().clear());
    }

    @Test
    @DisplayName("Términos: vacíos sin filtros y cuando el controller arma el filtro completo (onGetFilterString)")
    void testColumnFilterTermsVacios() {
        LazyDataRows<ActivoLazyTest> lazy = new LazyDataRows<>(new ControllerActivoStub());
        assertEquals(List.of(), lazy.buildFilter(null).terms());
        assertEquals(List.of(), lazy.buildFilter(filters()).terms());

        LazyDataRows<ActivoLazyTest> heredado = new LazyDataRows<>(new ControllerActivoStub() {
            @Override
            public String onGetFilterString(Map<String, Object> filters) {
                return "o.codigo = :codigo";
            }
        });
        LazyDataRows.FilterBuildResult res = heredado.buildFilter(filters("codigo", "AF"));
        assertEquals("o.codigo = :codigo", res.expression());
        assertEquals(List.of(), res.terms());
    }

    @Test
    @DisplayName("Términos: una colección o un arreglo se copian en una lista no modificable")
    void testColumnFilterTermsValorMultiple() {
        LazyDataRows<ActivoLazyTest> lazy = new LazyDataRows<>(controllerConFiltroPropio());
        List<Object> coleccion = new ArrayList<>(Arrays.asList("a", null));
        String[] arreglo = {"a", "b"};

        Object deColeccion = lazy.buildFilter(filters("depositoNombre", coleccion)).terms().get(0).value();
        Object deArreglo = lazy.buildFilter(filters("depositoNombre", arreglo)).terms().get(0).value();
        coleccion.clear();
        arreglo[0] = "z";

        assertEquals(Arrays.asList("a", null), deColeccion);
        assertEquals(List.of("a", "b"), deArreglo);
        assertEquals(List.of(1, 2), new ColumnFilterTerm("nro", new int[]{1, 2}, "(1 = 1)", true).value());
        assertThrows(UnsupportedOperationException.class, () -> ((List<?>) deColeccion).clear());
        assertThrows(UnsupportedOperationException.class, () -> ((List<?>) deArreglo).clear());
    }

    /** Controller que carga sin base de datos; {@code enMemoria} evita la consulta. */
    static class ControllerQueCarga extends ControllerActivoStub {
        private final Map<Object, Object> attributes = new HashMap<>();
        private boolean enMemoria;

        @Override
        protected boolean beforeLazyRowsLoad() {
            return true;
        }

        @Override
        public boolean isOpen() {
            return true;
        }

        @Override
        public Boolean getNoLazyRowsLoad() {
            return enMemoria;
        }

        @Override
        public boolean requery() {
            return true;
        }

        @Override
        public List<ActivoLazyTest> getDataRows() {
            return List.of();
        }

        @Override
        public FacesContextUtil getFacesCtx() {
            return new FacesContextUtil() {
                @Override
                public FacesContext getFacesContext() {
                    return new FacesContextWrapper(null) {
                        @Override
                        public Map<Object, Object> getAttributes() {
                            return attributes;
                        }
                    };
                }
            };
        }
    }

    @Test
    @DisplayName("Términos: getColumnFilterTerms es de la última consulta; ni la página en memoria ni buildFilter lo cambian")
    void testGetColumnFilterTermsDeLaUltimaConsulta() {
        ControllerQueCarga ctrl = new ControllerQueCarga();
        LazyDataRows<ActivoLazyTest> lazy = new LazyDataRows<>(ctrl);
        lazy.setNoCount(true);
        assertEquals(List.of(), lazy.getColumnFilterTerms());

        lazy.load(0, 10, null, filters("codigo", "AF"));
        List<ColumnFilterTerm> esperados = List.of(
                new ColumnFilterTerm("codigo", "AF", "upper(o.codigo) like upper(:codigo)", false));
        assertEquals(esperados, lazy.getColumnFilterTerms());
        assertEquals(" upper(o.codigo) like upper(:codigo)", ctrl.getFilters().get("borrar"));

        lazy.buildFilter(filters("correlativo", "1"));
        assertEquals(esperados, lazy.getColumnFilterTerms(), "armar un filtro aparte no los pisa");

        ctrl.enMemoria = true;
        lazy.load(0, 10, null, filters("correlativo", "1"));
        assertEquals(esperados, lazy.getColumnFilterTerms(), "sin consultar sigue rigiendo el filtro anterior");

        ctrl.enMemoria = false;
        lazy.load(0, 10, null, filters());
        assertEquals(List.of(), lazy.getColumnFilterTerms(), "al quitar los filtros quedan vacíos");
    }
}
