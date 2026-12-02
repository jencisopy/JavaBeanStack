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

import org.javabeanstack.data.DataRow;
import org.javabeanstack.data.IDBFilter;
import org.javabeanstack.data.IDataLink;
import org.javabeanstack.security.model.IUserSession;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias offline de {@code AbstractDataObject.setSelectcmd()}, la
 * sentencia de la rama sin dataService: el filtro del cursor tiene que ir
 * entre paréntesis al unirse con el filtro de la empresa (DBFilter), para que
 * un "or" del filtro no lo saltee. El DAO, la sesión y el DBFilter son proxies
 * mínimos; no hace falta servidor ni base.
 *
 * @author Jorge Enciso
 */
public class AbstractDataObjectSelectCmdTest {

    /**
     * Entidad de prueba (solo se usa su nombre simple).
     */
    public static class Articulo extends DataRow {
    }

    /**
     * Cursor de prueba con un DAO que devuelve la unidad de persistencia y la
     * sesión indicadas.
     */
    static class CursorPrueba extends AbstractDataObject<Articulo> {

        private final IDataLink dao;

        CursorPrueba(String dbFilterExpr) {
            setType(Articulo.class);
            IDBFilter dbFilter = dbFilterExpr == null ? null : (IDBFilter) Proxy.newProxyInstance(
                    getClass().getClassLoader(), new Class<?>[]{IDBFilter.class},
                    (proxy, method, args) -> "getFilterExpr".equals(method.getName()) ? dbFilterExpr : null);
            IUserSession session = (IUserSession) Proxy.newProxyInstance(
                    getClass().getClassLoader(), new Class<?>[]{IUserSession.class},
                    (proxy, method, args) -> "getDBFilter".equals(method.getName()) ? dbFilter : null);
            dao = (IDataLink) Proxy.newProxyInstance(
                    getClass().getClassLoader(), new Class<?>[]{IDataLink.class},
                    (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "getPersistUnit":
                                return "PU2";
                            case "getUserSession":
                                return session;
                            default:
                                return null;
                        }
                    });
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
    public void testFiltroConOrQuedaAgrupado() {
        CursorPrueba cursor = new CursorPrueba("(idempresa=1)");
        cursor.setFilter("a = 1 or b = 2");
        cursor.setSelectcmd();
        assertEquals("select o from Articulo o  where (idempresa=1) and (a = 1 or b = 2)",
                cursor.getSelectCmd());
    }

    @Test
    public void testSinFiltroDelCursor() {
        CursorPrueba cursor = new CursorPrueba("(idempresa=1)");
        cursor.setFilter("");
        cursor.setSelectcmd();
        assertEquals("select o from Articulo o  where (idempresa=1)", cursor.getSelectCmd());
    }

    @Test
    public void testSinFiltroDeEmpresa() {
        CursorPrueba cursor = new CursorPrueba("");
        cursor.setFilter("a = 1 or b = 2");
        cursor.setSelectcmd();
        assertEquals("select o from Articulo o  where a = 1 or b = 2", cursor.getSelectCmd());
    }

    /**
     * Documenta el comportamiento ACTUAL (hallazgo I1-05, preexistente y sin
     * corregir): si la sesión no tiene DBFilter, setSelectcmd descarta el
     * filtro del cursor. Al corregir I1-05 este test se invierte y debe
     * esperar "where a = 1".
     */
    @Test
    public void testSinDBFilterSePierdeElFiltro() {
        CursorPrueba cursor = new CursorPrueba(null);
        cursor.setFilter("a = 1");
        cursor.setSelectcmd();
        assertEquals("select o from Articulo o ", cursor.getSelectCmd());
    }
}
