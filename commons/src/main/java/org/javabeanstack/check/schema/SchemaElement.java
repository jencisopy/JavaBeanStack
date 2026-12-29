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
package org.javabeanstack.check.schema;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Elemento de la estructura de una base. Lo identifican el tipo, la tabla y el
 * nombre, sin distinguir mayúsculas.
 *
 * @param kind tipo.
 * @param table tabla o vista a la que pertenece, o ella misma.
 * @param name nombre del campo; en una clave, sus columnas ({@link #keys}); vacío en
 * una tabla o vista.
 * @param definition lo que tiene que coincidir, por ejemplo el tipo de dato; vacío si
 * alcanza con que exista.
 *
 * @author Jorge Enciso
 */
public record SchemaElement(SchemaKind kind, String table, String name, String definition) {

    /**
     * Exige el tipo y la tabla; quita los blancos y pasa los nulos a vacío.
     */
    public SchemaElement {
        table = clean(table);
        name = clean(name);
        definition = clean(definition);
        if (kind == null || table.isEmpty() || (name.isEmpty() != kind.isContainer())) {
            throw new IllegalArgumentException("Elemento de estructura incompleto: " + kind + " " + table + " " + name);
        }
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    /**
     * Columna de una clave, como la devuelve el diccionario de la base.
     *
     * @param table tabla.
     * @param key nombre de la clave.
     * @param column columna.
     * @param suffix lo que completa a la clave, por ejemplo la tabla a la que apunta;
     * igual en todas sus columnas.
     */
    public record KeyColumn(String table, String key, String column, String suffix) {

        public KeyColumn {
            table = clean(table);
            key = clean(key);
            column = clean(column);
            suffix = clean(suffix);
        }
    }

    /**
     * Junta las columnas de cada clave. El elemento lleva las columnas y no el nombre
     * de la clave, que cambia entre instalaciones.
     *
     * @param kind tipo de clave.
     * @param columns columnas, en el orden de cada clave.
     * @return un elemento por clave.
     */
    public static List<SchemaElement> keys(SchemaKind kind, List<KeyColumn> columns) {
        Map<List<String>, List<KeyColumn>> byKey = new LinkedHashMap<>();
        columns.forEach(c -> byKey.computeIfAbsent(List.of(c.table(), c.key()), k -> new ArrayList<>()).add(c));
        return byKey.values().stream().map(key -> new SchemaElement(kind, key.get(0).table(),
                String.join(", ", key.stream().map(KeyColumn::column).toList()) + " " + key.get(0).suffix(),
                "")).toList();
    }

    /**
     * Clave que lo identifica.
     *
     * @return el tipo, la tabla y el nombre, en minúsculas.
     */
    public String id() {
        return (kind + "|" + table + "|" + name).toLowerCase(Locale.ROOT);
    }

    /**
     * Nombre para mostrar.
     *
     * @return la tabla; en un campo, {@code tabla.campo}; en una clave,
     * {@code tabla (columnas)}.
     */
    public String label() {
        return kind.isContainer() ? table : kind == SchemaKind.COLUMN ? table + "." + name : table + " (" + name + ")";
    }
}
