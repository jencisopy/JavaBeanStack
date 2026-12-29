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

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Diferencias entre la estructura esperada y la de una base. Si falta o sobra una
 * tabla o una vista, no se repite por sus campos ni por sus claves.
 *
 * @param missing lo esperado que la base no tiene.
 * @param different lo que está con otra definición.
 * @param extra lo que la base tiene de más.
 *
 * @author Jorge Enciso
 */
public record SchemaDiff(List<SchemaElement> missing, List<Change> different, List<SchemaElement> extra) {

    /**
     * Elemento con otra definición.
     *
     * @param expected el esperado.
     * @param actual el de la base.
     */
    public record Change(SchemaElement expected, SchemaElement actual) {
    }

    /**
     * Compara dos estructuras.
     *
     * @param expected la esperada.
     * @param actual la de la base.
     * @return las diferencias, en el orden en que vienen los elementos.
     */
    public static SchemaDiff of(Collection<SchemaElement> expected, Collection<SchemaElement> actual) {
        Map<String, SchemaElement> wanted = byId(expected);
        Map<String, SchemaElement> found = byId(actual);
        return new SchemaDiff(notIn(found, wanted),
                wanted.entrySet().stream().filter(e -> found.containsKey(e.getKey()) && !e.getValue().definition().isEmpty()
                        && !e.getValue().definition().equalsIgnoreCase(found.get(e.getKey()).definition()))
                        .map(e -> new Change(e.getValue(), found.get(e.getKey()))).toList(),
                notIn(wanted, found));
    }

    private static Map<String, SchemaElement> byId(Collection<SchemaElement> elements) {
        Map<String, SchemaElement> map = new LinkedHashMap<>();
        elements.forEach(e -> map.put(e.id(), e));
        return map;
    }

    private static List<SchemaElement> notIn(Map<String, SchemaElement> other, Map<String, SchemaElement> elements) {
        Set<String> containers = other.values().stream().filter(e -> e.kind().isContainer()).map(SchemaDiff::table)
                .collect(Collectors.toSet());
        return elements.entrySet().stream().filter(e -> !other.containsKey(e.getKey()))
                .map(Map.Entry::getValue)
                .filter(e -> e.kind().isContainer() || containers.contains(table(e))).toList();
    }

    private static String table(SchemaElement element) {
        return element.table().toLowerCase(Locale.ROOT);
    }
}
