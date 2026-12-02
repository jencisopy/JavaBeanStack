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

import java.util.Map;

import org.javabeanstack.data.IDataLink;
import org.javabeanstack.data.IDataRow;
import org.javabeanstack.datactrl.uicomponents.IDatatable;
import org.javabeanstack.events.IAppSystemEvents;
import org.javabeanstack.web.util.AppResourceSearcher;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias offline del filtro de autocompletado
 * ({@code getCompleteTextFilter} y el {@code onCompleteText} genérico de
 * {@link AbstractDataController}). El texto del usuario no debe entrar en la
 * sentencia JPQL: una comilla la rompía, {@code %} y {@code _} actuaban como
 * comodines, {@code :} se tomaba como parámetro con nombre y
 * {@code ' or '1'='1} agregaba condiciones al filtro. Con el cursor cerrado
 * {@code requery()} devuelve falso sin ir a la base, así que el
 * {@code onCompleteText} real corre sin BD.
 *
 * @author Jorge Enciso
 */
public class AbstractDataControllerCompleteTextTest {

    /**
     * Nombres de los parámetros del autocompletado (los literales, y no las
     * constantes de la clase, para que el test compile contra la versión sin
     * corregir y muestre la falla).
     */
    private static final String PARAM_IGUAL = "jbsCompleteText";
    private static final String PARAM_LIKE = "jbsCompleteTextLike";

    /**
     * Textos hostiles: comilla, comodines de LIKE (incluido el {@code [} de
     * SQL Server), dos puntos, el carácter de escape y un intento de inyección.
     */
    private static final String[] TEXTOS = {
        "O'Higgins", "50%", "a_b", "x:false", "hora:today", "[a-z]", "uno!dos",
        "' or '1'='1", "') or ('1'='1"
    };

    /**
     * Controlador mínimo: solo lo necesario para instanciarlo.
     */
    static class ControladorPrueba extends AbstractDataController<IDataRow> {

        @Override
        public IDataLink getDAO() {
            return null;
        }

        @Override
        public IDataLink getDAOCatalog() {
            return null;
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
    }

    private static ControladorPrueba nuevoControlador() {
        ControladorPrueba ctrl = new ControladorPrueba();
        ctrl.addCompleteFieldSearch("nombre");
        ctrl.addCompleteFieldSearch("codigo", "=");
        return ctrl;
    }

    /**
     * El filtro que deja onCompleteText no contiene el texto del usuario (ni
     * comillas agregadas por él) y va entre paréntesis, para que su "or" no
     * escape del "and" con el filtro de empresa (DBFilter).
     */
    @Test
    public void testFiltroNoContieneElTexto() {
        for (String texto : TEXTOS) {
            ControladorPrueba ctrl = nuevoControlador();
            ctrl.onCompleteText(texto);
            String filtro = ctrl.getFilter();
            assertNotNull(filtro, texto);
            assertFalse(filtro.contains(texto.trim().toLowerCase()),
                    "El texto [" + texto + "] entró en el filtro: " + filtro);
            assertFalse(filtro.contains(texto),
                    "El texto [" + texto + "] entró en el filtro: " + filtro);
            assertFalse(filtro.contains("'1'='1"), filtro);
            assertTrue(filtro.trim().startsWith("(") && filtro.trim().endsWith(")"),
                    "El filtro no va entre paréntesis: " + filtro);
        }
    }

    /**
     * El texto viaja como parámetro: con LIKE en minúsculas, recortado, con los
     * comodines y el carácter de escape escapados y entre %; con "=" tal cual.
     */
    @Test
    public void testTextoViajaComoParametro() {
        ControladorPrueba ctrl = nuevoControlador();
        ctrl.onCompleteText(" 50%_O'H[x]!:false ");
        Map<String, Object> params = ctrl.getFilterParams();
        assertNotNull(params, "onCompleteText no asignó parámetros");
        assertEquals("%50!%!_o'h![x]!!:false%",
                params.get(PARAM_LIKE));
        assertEquals(" 50%_O'H[x]!:false ",
                params.get(PARAM_IGUAL));
        String filtro = ctrl.getFilter();
        assertEquals("(codigo = :" + PARAM_IGUAL
                + " or LOWER(nombre) like :" + PARAM_LIKE + " escape '!')", filtro);
    }

    /**
     * Un texto vacío deja el filtro vacío (sin condición de autocompletado).
     */
    @Test
    public void testTextoVacio() {
        ControladorPrueba ctrl = nuevoControlador();
        ctrl.onCompleteText("");
        assertEquals("", ctrl.getFilter());
    }

    /**
     * Sin campos de búsqueda no hay filtro (ni paréntesis vacíos).
     */
    @Test
    public void testSinCamposDeBusqueda() {
        ControladorPrueba ctrl = new ControladorPrueba();
        assertEquals("", ctrl.getCompleteTextFilter("algo"));
    }

    /**
     * Los parámetros se agregan a un mapa mutable propio: un mapa inmutable
     * asignado antes por la aplicación no se toca ni hace fallar la búsqueda.
     */
    @Test
    public void testParametrosPreviosInmutables() {
        ControladorPrueba ctrl = nuevoControlador();
        ctrl.setFilterParams(Map.of("idempresa", 1L));
        ctrl.onCompleteText("abc");
        Map<String, Object> params = ctrl.getFilterParams();
        assertEquals(1L, params.get("idempresa"));
        assertEquals("%abc%", params.get(PARAM_LIKE));
    }
}
