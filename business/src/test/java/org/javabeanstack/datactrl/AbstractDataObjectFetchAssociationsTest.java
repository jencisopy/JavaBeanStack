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
package org.javabeanstack.datactrl;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import org.javabeanstack.data.DataRow;
import org.javabeanstack.data.IDataLink;
import org.javabeanstack.data.services.IDataService;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas puras de {@link AbstractDataObject#getFetchAssociations()} en
 * {@code dataFill} (SIFBAN I4-05, DA20): sin asociaciones, la llamada de
 * siempre; con asociaciones, la sobrecarga; y la sentencia de la cuenta
 * ({@code lastQuery}) igual en los dos casos.
 */
public class AbstractDataObjectFetchAssociationsTest {

    /** Entidad de prueba. */
    public static class Articulo extends DataRow {
    }

    /** Objeto de datos con un servicio que registra qué sobrecarga se llamó. */
    static class CursorPrueba extends AbstractDataObject<Articulo> {
        final List<String> llamadas = new ArrayList<>();
        List<String> fetch = List.of();
        private final IDataLink dao;

        CursorPrueba() {
            setType(Articulo.class);
            IDataService servicio = (IDataService) Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[]{IDataService.class}, (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "getDataRows":
                                llamadas.add("getDataRows/" + args.length
                                        + (args.length == 8 ? args[7] : ""));
                                return new ArrayList<>();
                            case "getSelectCmd":
                                return "select o from Articulo o  where " + args[3];
                            default:
                                return null;
                        }
                    });
            dao = (IDataLink) Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[]{IDataLink.class}, (proxy, method, args) -> {
                        if ("getDataService".equals(method.getName())) {
                            return servicio;
                        }
                        return null;
                    });
        }

        @Override
        protected List<String> getFetchAssociations() {
            return fetch;
        }

        @Override
        public IDataLink getDAO() {
            return dao;
        }

        @Override
        public IDataLink getDAOCatalog() {
            return null;
        }
    }

    @Test
    @DisplayName("Given sin asociaciones, When dataFill, Then la llamada de siete parámetros")
    void sinAsociaciones() throws Exception {
        CursorPrueba c = new CursorPrueba();
        c.setFilter("a = 1");
        c.dataFill();
        c.fetch = null;
        c.dataFill();
        assertEquals(List.of("getDataRows/7", "getDataRows/7"), c.llamadas);
        assertEquals("select o from Articulo o  where (a = 1)", c.getLastQuery());
    }

    @Test
    @DisplayName("Given asociaciones, When dataFill, Then la sobrecarga, con la misma sentencia de la cuenta")
    void conAsociaciones() throws Exception {
        CursorPrueba c = new CursorPrueba();
        c.setFilter("a = 1");
        c.fetch = List.of("x", "y");
        c.dataFill();
        assertEquals(List.of("getDataRows/8[x, y]"), c.llamadas);
        assertEquals("select o from Articulo o  where (a = 1)", c.getLastQuery());
        assertEquals("select o from Articulo o  where a = 1", c.getSelectCmd());
    }
}
