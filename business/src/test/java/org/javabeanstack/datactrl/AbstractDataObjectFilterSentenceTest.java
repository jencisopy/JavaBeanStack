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

import java.util.List;
import java.util.Set;
import org.javabeanstack.data.DataRow;
import org.javabeanstack.data.IDataLink;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas puras de {@link AbstractDataObject#getFilterSentence(boolean, java.util.Collection)}:
 * la sentencia sin las claves excluidas, sin modificar los filtros del objeto.
 */
public class AbstractDataObjectFilterSentenceTest {

    /** Entidad de prueba. */
    public static class Articulo extends DataRow {
    }

    /** Objeto de datos sin acceso a la base. */
    static class CursorPrueba extends AbstractDataObject<Articulo> {

        CursorPrueba() {
            setType(Articulo.class);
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

    private static CursorPrueba conFiltros() {
        CursorPrueba c = new CursorPrueba();
        c.setFilter("a = 1");
        c.addFilter("base", "b = 2");
        c.addFilter("tarjeta", "grupo = 'P'");
        return c;
    }

    @Test
    @DisplayName("Given filtros con clave, When se excluye una, Then la sentencia no la trae y los filtros quedan iguales")
    void excluyeSinModificar() {
        CursorPrueba c = conFiltros();
        String sin = c.getFilterSentence(false, Set.of("tarjeta"));
        assertEquals("(a = 1) and (b = 2)", sin);
        assertEquals(2, c.getFilters().size(), "el filtro excluido sigue registrado");
        assertEquals("grupo = 'P'", c.getFilters().get("tarjeta"));
        String todo = c.getFilterSentence(false);
        assertEquals(3, todo.split(" and ").length, todo);
    }

    @Test
    @DisplayName("Given claves nulas, vacías o que no existen, When se arma la sentencia, Then es la de siempre")
    void sinExclusiones() {
        CursorPrueba c = conFiltros();
        String siempre = c.getFilterSentence(false);
        assertEquals(siempre, c.getFilterSentence(false, null));
        assertEquals(siempre, c.getFilterSentence(false, List.of()));
        assertEquals(siempre, c.getFilterSentence(false, Set.of("no-existe")));
    }

    @Test
    @DisplayName("Given noMain, When se excluye una clave, Then quedan solo los adicionales restantes")
    void sinPrincipal() {
        CursorPrueba c = conFiltros();
        assertEquals("(b = 2)", c.getFilterSentence(true, Set.of("tarjeta")));
        assertEquals("", c.getFilterSentence(true, Set.of("tarjeta", "base")));
        assertEquals("(a = 1)", c.getFilterSentence(false, Set.of("tarjeta", "base")));
    }

    @Test
    @DisplayName("Given un IDataObject que no es AbstractDataObject, When pide excluir claves, Then el default lo rechaza")
    void defaultDelContrato() {
        IDataObject soloContrato = (IDataObject) java.lang.reflect.Proxy.newProxyInstance(
                getClass().getClassLoader(), new Class<?>[]{IDataObject.class}, (proxy, method, args) -> {
                    if (method.isDefault()) {
                        return java.lang.reflect.InvocationHandler.invokeDefault(proxy, method, args);
                    }
                    return "getFilterSentence".equals(method.getName()) ? "(x = 1)" : null;
                });
        assertEquals("(x = 1)", soloContrato.getFilterSentence(false, null));
        assertThrows(UnsupportedOperationException.class, () -> soloContrato.getFilterSentence(false, Set.of("k")));
    }
}
