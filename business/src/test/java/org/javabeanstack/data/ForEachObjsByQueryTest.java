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

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import jakarta.persistence.PersistenceException;

import org.javabeanstack.data.services.AbstractDataService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas sin base ni servidor de la lectura recorrida con cursor
 * ({@code forEachObjsByQuery}, XLSEXP {@code D99}, §8.11.9): el recorrido
 * ({@link AbstractDAO#forEachRow(Stream, int, IRowConsumer)}), el transporte de
 * la excepción del consumidor por {@link RowConsumerException}, su
 * desenvoltura en {@link AbstractDataLink}, la delegación de
 * {@link AbstractDataService} y los métodos {@code default} de las interfaces.
 *
 * <p>Cada {@code Stream} de prueba registra {@code onClose} para comprobar que
 * el recorrido lo cierra en todos los casos.</p>
 */
public class ForEachObjsByQueryTest {

    /** Resultado de prueba que avisa cuando se cierra y cuenta lo leído. */
    private static final class Rows {
        final AtomicBoolean closed = new AtomicBoolean();
        final AtomicInteger read = new AtomicInteger();

        Stream<Object> of(Object... rows) {
            return Arrays.stream(rows).peek(r -> read.incrementAndGet()).onClose(() -> closed.set(true));
        }
    }

    @Test
    public void testEscalarSeEnvuelveEnArreglo() throws Exception {
        Rows rows = new Rows();
        List<Object[]> received = new ArrayList<>();
        long count = AbstractDAO.forEachRow(rows.of("a", 2L, null), 0, row -> received.add(row));
        assertEquals(3, count);
        assertEquals(3, received.size());
        assertArrayEquals(new Object[]{"a"}, received.get(0));
        assertArrayEquals(new Object[]{2L}, received.get(1));
        assertArrayEquals(new Object[]{null}, received.get(2));
        assertTrue(rows.closed.get());
    }

    @Test
    public void testArregloSeEntregaTalCual() throws Exception {
        Rows rows = new Rows();
        Object[] first = {1L, "uno"};
        Object[] second = {2L, "dos"};
        List<Object[]> received = new ArrayList<>();
        long count = AbstractDAO.forEachRow(rows.of(first, second), 0, row -> received.add(row));
        assertEquals(2, count);
        assertSame(first, received.get(0));
        assertSame(second, received.get(1));
        assertTrue(rows.closed.get());
    }

    @Test
    public void testMaxRowsCorta() throws Exception {
        Rows rows = new Rows();
        AtomicInteger calls = new AtomicInteger();
        long count = AbstractDAO.forEachRow(rows.of(1, 2, 3, 4, 5), 2, row -> {
            calls.incrementAndGet();
            return true;
        });
        assertEquals(2, count);
        assertEquals(2, calls.get());
        //No se avanza el cursor más allá del tope.
        assertEquals(2, rows.read.get());
        assertTrue(rows.closed.get());
    }

    @Test
    public void testConsumidorDevuelveFalseCorta() throws Exception {
        Rows rows = new Rows();
        AtomicInteger calls = new AtomicInteger();
        long count = AbstractDAO.forEachRow(rows.of(1, 2, 3, 4), 0, row -> calls.incrementAndGet() < 2);
        //La fila en la que devolvió false cuenta como entregada.
        assertEquals(2, count);
        assertEquals(2, calls.get());
        assertEquals(2, rows.read.get());
        assertTrue(rows.closed.get());
    }

    @Test
    public void testConsumidorLanzaComprobada() {
        Rows rows = new Rows();
        AtomicInteger calls = new AtomicInteger();
        IOException original = new IOException("falla de escritura");
        RowConsumerException ex = assertThrows(RowConsumerException.class,
                () -> AbstractDAO.forEachRow(rows.of(1, 2, 3), 0, row -> {
                    if (calls.incrementAndGet() == 2) {
                        throw original;
                    }
                    return true;
                }));
        assertSame(original, ex.getCause());
        assertEquals(2, calls.get());
        assertEquals(2, rows.read.get());
        assertTrue(rows.closed.get());
    }

    @Test
    public void testConsumidorLanzaNoComprobada() {
        Rows rows = new Rows();
        AtomicInteger calls = new AtomicInteger();
        IllegalStateException original = new IllegalStateException("tope de la hoja hija");
        RowConsumerException ex = assertThrows(RowConsumerException.class,
                () -> AbstractDAO.forEachRow(rows.of(1, 2, 3), 0, row -> {
                    calls.incrementAndGet();
                    throw original;
                }));
        assertSame(original, ex.getCause());
        assertEquals(1, calls.get());
        assertTrue(rows.closed.get());
    }

    @Test
    public void testResultadoVacio() throws Exception {
        Rows rows = new Rows();
        AtomicInteger calls = new AtomicInteger();
        long count = AbstractDAO.forEachRow(rows.of(), 10, row -> calls.incrementAndGet() > 0);
        assertEquals(0, count);
        assertEquals(0, calls.get());
        assertTrue(rows.closed.get());
    }

    /** Un error al avanzar el cursor (base, driver) no se disfraza de error del consumidor. */
    @Test
    public void testErrorDeLecturaNoSeEnvuelve() {
        AtomicBoolean closed = new AtomicBoolean();
        PersistenceException original = new PersistenceException("result set is closed");
        Stream<Object> failing = Stream.<Object>of(1, 2, 3).map(i -> {
            if (((Integer) i) == 2) {
                throw original;
            }
            return i;
        }).onClose(() -> closed.set(true));
        PersistenceException ex = assertThrows(PersistenceException.class,
                () -> AbstractDAO.forEachRow(failing, 0, row -> true));
        assertSame(original, ex);
        assertTrue(closed.get());
    }

    /**
     * DAO de prueba: su {@code forEachObjsByQuery} recorre las filas dadas con
     * el mismo método del DAO real y guarda los argumentos recibidos.
     */
    private static IGenericDAO daoOver(Rows rows, Object[] data, Map<String, Object> captured) {
        InvocationHandler handler = (proxy, method, args) -> {
            if (method.getName().equals("forEachObjsByQuery")
                    || method.getName().equals("forEachObjsByNativeQuery")) {
                captured.put("method", method.getName());
                captured.put("sessionId", args[0]);
                captured.put("query", args[1]);
                captured.put("params", args[2]);
                captured.put("maxRows", args[3]);
                captured.put("fetchSize", args[4]);
                return AbstractDAO.forEachRow(rows.of(data), (Integer) args[3], (IRowConsumer) args[5]);
            }
            if (method.getName().equals("toString")) {
                return "daoDePrueba";
            }
            return null;
        };
        return (IGenericDAO) Proxy.newProxyInstance(ForEachObjsByQueryTest.class.getClassLoader(),
                new Class<?>[]{IGenericDAO.class}, handler);
    }

    @Test
    public void testDataLinkDelegaConSusArgumentos() throws Exception {
        Rows rows = new Rows();
        Map<String, Object> captured = new HashMap<>();
        DataLink link = new DataLink(daoOver(rows, new Object[]{new Object[]{1L, "a"}, new Object[]{2L, "b"}}, captured));
        Map<String, Object> params = new HashMap<>();
        params.put("padre", 7L);
        List<Object[]> received = new ArrayList<>();
        long count = link.forEachObjsByQuery("select o.id, o.nombre from Region o where o.padre = :padre",
                params, 0, 500, row -> received.add(row));
        assertEquals(2, count);
        assertEquals(2, received.size());
        assertNull(captured.get("sessionId"));
        assertEquals("select o.id, o.nombre from Region o where o.padre = :padre", captured.get("query"));
        assertSame(params, captured.get("params"));
        //No pasa por addParams: no agrega valores de la sesión (MJ-FW-037).
        assertEquals(1, params.size());
        assertEquals(0, captured.get("maxRows"));
        assertEquals(500, captured.get("fetchSize"));
        assertTrue(rows.closed.get());
    }

    @Test
    public void testDataLinkDesenvuelveComprobada() {
        Rows rows = new Rows();
        DataLink link = new DataLink(daoOver(rows, new Object[]{1, 2, 3}, new HashMap<>()));
        IOException original = new IOException("no cabe el valor");
        IOException ex = assertThrows(IOException.class,
                () -> link.forEachObjsByQuery("select o.id from Region o", null, 0, 0, row -> {
                    throw original;
                }));
        assertSame(original, ex);
        assertTrue(rows.closed.get());
    }

    @Test
    public void testDataLinkDesenvuelveNoComprobada() {
        Rows rows = new Rows();
        AtomicInteger calls = new AtomicInteger();
        DataLink link = new DataLink(daoOver(rows, new Object[]{1, 2, 3}, new HashMap<>()));
        IllegalArgumentException original = new IllegalArgumentException("tipo incompatible");
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> link.forEachObjsByQuery("select o.id from Region o", null, 0, 0, row -> {
                    if (calls.incrementAndGet() == 3) {
                        throw original;
                    }
                    return true;
                }));
        assertSame(original, ex);
        assertEquals(3, calls.get());
        assertTrue(rows.closed.get());
    }

    @Test
    public void testDesenvolverErrorYSinCausa() {
        AssertionError error = new AssertionError("error");
        assertSame(error, assertThrows(AssertionError.class,
                () -> AbstractDataLink.unwrap(new RowConsumerException(error))));
        RowConsumerException noCause = new RowConsumerException(null);
        assertSame(noCause, AbstractDataLink.unwrap(noCause));
    }

    @Test
    public void testDataServiceDelegaEnSuDao() throws Exception {
        Rows rows = new Rows();
        Map<String, Object> captured = new HashMap<>();
        AbstractDataService service = new AbstractDataService() {
        };
        Field field = AbstractDataService.class.getDeclaredField("dao");
        field.setAccessible(true);
        field.set(service, daoOver(rows, new Object[]{"x", "y", "z"}, captured));
        AtomicReference<Object[]> last = new AtomicReference<>();
        long count = service.forEachObjsByQuery("S1", "select o.nombre from Region o", null, 2, 0,
                row -> {
                    last.set(row);
                    return true;
                });
        assertEquals(2, count);
        assertArrayEquals(new Object[]{"y"}, last.get());
        assertEquals("S1", captured.get("sessionId"));
        assertEquals(2, captured.get("maxRows"));
        assertTrue(rows.closed.get());
    }

    /** El servicio delega la lectura nativa en su DAO, con sus argumentos (CTBDNIT DA28). */
    @Test
    public void testDataServiceDelegaLaNativaEnSuDao() throws Exception {
        Rows rows = new Rows();
        Map<String, Object> captured = new HashMap<>();
        AbstractDataService service = new AbstractDataService() {
        };
        Field field = AbstractDataService.class.getDeclaredField("dao");
        field.setAccessible(true);
        field.set(service, daoOver(rows, new Object[]{new Object[]{1L, "a"}, new Object[]{2L, "b"}}, captured));
        Map<String, Object> params = new HashMap<>();
        params.put("idempresa", 1L);
        List<Object[]> received = new ArrayList<>();
        long count = service.forEachObjsByNativeQuery("S1", "select v.id, v.nombre from {schema}.tabla v"
                + " where v.idempresa = :idempresa", params, 0, 500, row -> received.add(row));
        assertEquals(2, count);
        assertEquals("forEachObjsByNativeQuery", captured.get("method"));
        assertEquals("S1", captured.get("sessionId"));
        assertSame(params, captured.get("params"));
        assertEquals(500, captured.get("fetchSize"));
        assertArrayEquals(new Object[]{2L, "b"}, received.get(1));
        assertTrue(rows.closed.get());
    }

    /** Un doble que no implementa el método nuevo sigue funcionando: rige el default. */
    @Test
    public void testDefaultsDeLasInterfaces() {
        InvocationHandler handler = (proxy, method, args) -> {
            if (method.isDefault()) {
                return InvocationHandler.invokeDefault(proxy, method, args);
            }
            return null;
        };
        IGenericDAO dao = (IGenericDAO) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{IGenericDAO.class}, handler);
        IDataLink link = (IDataLink) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{IDataLink.class}, handler);
        assertThrows(UnsupportedOperationException.class,
                () -> dao.forEachObjsByQuery("S1", "select o from Region o", null, 0, 0, row -> true));
        assertThrows(UnsupportedOperationException.class,
                () -> link.forEachObjsByQuery("select o from Region o", null, 0, 0, row -> true));
        assertThrows(UnsupportedOperationException.class,
                () -> dao.forEachObjsByNativeQuery("S1", "select 1", null, 0, 0, row -> true));
    }
}
