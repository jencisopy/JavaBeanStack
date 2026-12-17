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

import jakarta.persistence.Id;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import org.javabeanstack.data.DataRow;
import org.javabeanstack.data.IDataLink;
import org.javabeanstack.datactrl.uicomponents.IDatatable;
import org.javabeanstack.events.IAppSystemEvents;
import org.javabeanstack.web.util.AppResourceSearcher;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.primefaces.model.FilterMeta;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas unitarias del parseo regional de filtros de fecha en
 * {@link LazyDataRows} mediante
 * {@link AbstractDataController#getDateFilterPattern()} (plan {@code REGFMT},
 * §3.1.2, {@code RF8}, {@code CA3-03}).
 *
 * @author Jorge Enciso
 */
public class LazyDataRowsDateFilterTest {

    public static class MovimientoTest extends DataRow {
        @Id
        private Long idmovimiento;
        private LocalDateTime fechahora;
        private LocalDate fechalocal;
        private Date fechautil;
    }

    static class ControllerConPatron extends AbstractDataController<MovimientoTest> {
        private final String datePattern;
        private final String customFilterString;

        ControllerConPatron(String datePattern) {
            this(datePattern, "");
        }

        ControllerConPatron(String datePattern, String customFilterString) {
            setType(MovimientoTest.class);
            this.datePattern = datePattern;
            this.customFilterString = customFilterString;
        }

        @Override
        public String getDateFilterPattern() {
            return datePattern;
        }

        @Override
        public String onGetFilterString(Map<String, Object> filters) {
            return customFilterString;
        }

        @Override
        protected AppResourceSearcher getAppResource() {
            return null;
        }

        @Override
        public IDatatable getDataTable() {
            return null;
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

    private static Map<String, FilterMeta> filtro(String campo, Object valor) {
        Map<String, FilterMeta> map = new LinkedHashMap<>();
        map.put(campo, FilterMeta.builder().field(campo).filterValue(valor).build());
        return map;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> invokeGetParams(LazyDataRows<MovimientoTest> lazyRows,
            Map<String, FilterMeta> filters) throws Exception {
        Method m = LazyDataRows.class.getDeclaredMethod("getParams", Map.class);
        m.setAccessible(true);
        return (Map<String, Object>) m.invoke(lazyRows, filters);
    }

    private static String invokeGetFilterExpression(LazyDataRows<MovimientoTest> lazyRows,
            Map<String, FilterMeta> filters) throws Exception {
        Method m = LazyDataRows.class.getDeclaredMethod("getFilterExpression", Map.class);
        m.setAccessible(true);
        return (String) m.invoke(lazyRows, filters);
    }

    private static Date fechaUtil(int anio, int mes, int dia) {
        return Date.from(LocalDate.of(anio, mes, dia).atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    @Test
    @DisplayName("CA3-03: parsea MM/dd/yyyy, yyyy-MM-dd, dd.MM.yyyy y dd/MM/yyyy en LocalDateTime, LocalDate y Date")
    void testPatronesRegionalesFechaSola() throws Exception {
        LocalDate esperadoLd = LocalDate.of(2026, 12, 25);
        LocalDateTime esperadoLdt = esperadoLd.atStartOfDay();
        Date esperadoDate = fechaUtil(2026, 12, 25);

        Object[][] casos = {
            {"MM/dd/yyyy", "12/25/2026"},
            {"yyyy-MM-dd", "2026-12-25"},
            {"dd.MM.yyyy", "25.12.2026"},
            {"dd/MM/yyyy", "25/12/2026"}
        };

        for (Object[] caso : casos) {
            String patron = (String) caso[0];
            String texto = (String) caso[1];
            LazyDataRows<MovimientoTest> lazy = new LazyDataRows<>(new ControllerConPatron(patron));

            assertEquals(esperadoLdt, invokeGetParams(lazy, filtro("fechahora", texto)).get("fechahora"),
                    "LocalDateTime con " + patron);
            assertEquals(esperadoLd, invokeGetParams(lazy, filtro("fechalocal", texto)).get("fechalocal"),
                    "LocalDate con " + patron);
            assertEquals(esperadoDate, invokeGetParams(lazy, filtro("fechautil", texto)).get("fechautil"),
                    "Date con " + patron);
        }
    }

    @Test
    @DisplayName("CA3-03: cuando el patrón de filtro incluye hora parsea LocalDateTime completo")
    void testPatronConHora() throws Exception {
        LazyDataRows<MovimientoTest> lazyIso = new LazyDataRows<>(new ControllerConPatron("yyyy-MM-dd HH:mm"));
        assertEquals(LocalDateTime.of(2026, 12, 25, 14, 35, 0),
                invokeGetParams(lazyIso, filtro("fechahora", "2026-12-25 14:35")).get("fechahora"));

        LazyDataRows<MovimientoTest> lazyFull = new LazyDataRows<>(new ControllerConPatron("dd/MM/yyyy HH:mm:ss"));
        assertEquals(LocalDateTime.of(2026, 12, 25, 14, 35, 9),
                invokeGetParams(lazyFull, filtro("fechahora", "25/12/2026 14:35:09")).get("fechahora"));
    }

    @Test
    @DisplayName("CA3-03: fallback a ISO (yyyy-MM-dd / yyyy-MM-dd'T'HH:mm:ss) y a dd/MM/yyyy estándar")
    void testFallbackIsoYEstandar() throws Exception {
        LocalDateTime dia = LocalDateTime.of(2026, 12, 25, 0, 0);
        LocalDateTime diaHora = LocalDateTime.of(2026, 12, 25, 14, 35, 9);
        Date diaUtil = fechaUtil(2026, 12, 25);

        // Con patrón MM/dd/yyyy, acepta ISO fecha e ISO datetime
        LazyDataRows<MovimientoTest> lazyUs = new LazyDataRows<>(new ControllerConPatron("MM/dd/yyyy"));
        assertEquals(dia, invokeGetParams(lazyUs, filtro("fechahora", "2026-12-25")).get("fechahora"));
        assertEquals(diaHora, invokeGetParams(lazyUs, filtro("fechahora", "2026-12-25T14:35:09")).get("fechahora"));
        assertEquals(diaUtil, invokeGetParams(lazyUs, filtro("fechautil", "2026-12-25")).get("fechautil"));

        // Con patrón yyyy-MM-dd, cae al estándar previo dd/MM/yyyy
        LazyDataRows<MovimientoTest> lazyIso = new LazyDataRows<>(new ControllerConPatron("yyyy-MM-dd"));
        assertEquals(dia, invokeGetParams(lazyIso, filtro("fechahora", "25/12/2026")).get("fechahora"));
        assertEquals(diaUtil, invokeGetParams(lazyIso, filtro("fechautil", "25/12/2026")).get("fechautil"));

        // Sin patrón (null, valor por defecto en AbstractDataController) acepta ISO y dd/MM/yyyy
        LazyDataRows<MovimientoTest> lazyNull = new LazyDataRows<>(new ControllerConPatron(null));
        assertNull(new ControllerConPatron(null).getDateFilterPattern());
        assertEquals(dia, invokeGetParams(lazyNull, filtro("fechahora", "25/12/2026")).get("fechahora"));
        assertEquals(dia, invokeGetParams(lazyNull, filtro("fechahora", "2026-12-25")).get("fechahora"));
    }

    @Test
    @DisplayName("CA3-03: respeta onGetFilterString cuando el controller personaliza la expresión WHERE")
    void testRespetaOnGetFilterString() throws Exception {
        LazyDataRows<MovimientoTest> lazy = new LazyDataRows<>(
                new ControllerConPatron("MM/dd/yyyy", "o.fechahora >= :fechahora"));
        Map<String, FilterMeta> f = filtro("fechahora", "12/25/2026");

        assertEquals("o.fechahora >= :fechahora", invokeGetFilterExpression(lazy, f));
        assertEquals(LocalDateTime.of(2026, 12, 25, 0, 0), invokeGetParams(lazy, f).get("fechahora"));
    }

    @Test
    @DisplayName("CA3-03 / CA9-01: maneja nulos, blancos y fechas parciales o inválidas sin lanzar excepción (1 = 0)")
    void testNulosEInvalidos() throws Exception {
        LazyDataRows<MovimientoTest> lazyUs = new LazyDataRows<>(new ControllerConPatron("MM/dd/yyyy"));

        // Nulo y blanco: ignorados
        assertTrue(invokeGetParams(lazyUs, filtro("fechahora", null)).isEmpty());
        assertEquals("", invokeGetFilterExpression(lazyUs, filtro("fechahora", "   ")));

        // Texto parcial o inválido en LocalDateTime, LocalDate y Date: sin excepción, sin parámetro y WHERE 1 = 0
        assertTrue(invokeGetParams(lazyUs, filtro("fechahora", "no-es-fecha")).isEmpty());
        assertEquals(" 1 = 0", invokeGetFilterExpression(lazyUs, filtro("fechahora", "no-es-fecha")));

        assertTrue(invokeGetParams(lazyUs, filtro("fechalocal", "2026")).isEmpty());
        assertEquals(" 1 = 0", invokeGetFilterExpression(lazyUs, filtro("fechalocal", "2026")));

        assertTrue(invokeGetParams(lazyUs, filtro("fechautil", "12/")).isEmpty());
        assertEquals(" 1 = 0", invokeGetFilterExpression(lazyUs, filtro("fechautil", "12/")));
    }
}
