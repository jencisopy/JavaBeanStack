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

import org.javabeanstack.model.appcatalog.AppResource;
import org.javabeanstack.model.appcatalog.AppTablesRelation;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Atributos de la clave primaria, simple y compuesta. Es un test PURO: no
 * necesita servidor de aplicaciones ni base de datos.
 *
 * @author Jorge Enciso
 */
@DisplayName("DataInfo: atributos de la clave primaria")
public class DataInfoIdFieldNamesTest {

    /** Entidad sin ningún {@code @Id} propio. */
    private static class SinClave extends DataRow {
    }

    @Test
    @DisplayName("Clave simple: un solo atributo")
    public void testClaveSimple() {
        assertArrayEquals(new String[]{"idappresource"}, DataInfo.getIdFieldNames(AppResource.class));
    }

    @Test
    @DisplayName("Clave compuesta: todos los atributos, en el orden de declaración")
    public void testClaveCompuesta() {
        assertArrayEquals(new String[]{"entityFK", "entityPK", "fieldsFK", "fieldsPK"},
                DataInfo.getIdFieldNames(AppTablesRelation.class));
    }

    @Test
    @DisplayName("Sin @Id: arreglo vacío, no nulo")
    public void testSinClave() {
        assertArrayEquals(new String[0], DataInfo.getIdFieldNames(SinClave.class));
    }

    @Test
    @DisplayName("getIdFieldName sigue devolviendo el primero")
    public void testGetIdFieldNameNoCambia() {
        assertEquals("idappresource", DataInfo.getIdFieldName(AppResource.class));
        assertEquals("entityFK", DataInfo.getIdFieldName(AppTablesRelation.class));
    }
}
