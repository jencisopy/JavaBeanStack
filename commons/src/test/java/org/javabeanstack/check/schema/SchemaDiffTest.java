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
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

/**
 * Comparación de estructuras.
 *
 * @author Jorge Enciso
 */
public class SchemaDiffTest {

    private static SchemaElement e(SchemaKind kind, String table, String name, String definition) {
        return new SchemaElement(kind, table, name, definition);
    }

    private static List<SchemaElement> base() {
        return new ArrayList<>(List.of(e(SchemaKind.TABLE, "item", "", ""),
                e(SchemaKind.COLUMN, "item", "iditem", "int not null"), e(SchemaKind.COLUMN, "item", "nombre", "varchar(50)"),
                e(SchemaKind.PRIMARY_KEY, "item", "iditem", ""), e(SchemaKind.VIEW, "item_view", "", ""),
                e(SchemaKind.COLUMN, "item_view", "iditem", "")));
    }

    private static List<String> labels(List<SchemaElement> elements) {
        return elements.stream().map(SchemaElement::label).toList();
    }

    @Test
    public void igualesSinDistinguirMayusculas() {
        List<SchemaElement> actual = base().stream().map(x -> e(x.kind(), x.table().toUpperCase(), x.name().toUpperCase(),
                x.definition().toUpperCase())).toList();
        assertEquals(new SchemaDiff(List.of(), List.of(), List.of()), SchemaDiff.of(base(), actual));
    }

    @Test
    public void faltaDistintoYSobra() {
        List<SchemaElement> actual = base();
        actual.removeIf(x -> x.kind() == SchemaKind.PRIMARY_KEY || x.name().equals("nombre"));
        actual.add(e(SchemaKind.COLUMN, "item", "nombre", "varchar(20)"));
        actual.add(e(SchemaKind.COLUMN, "item", "propio", "int"));
        SchemaDiff diff = SchemaDiff.of(base(), actual);
        assertEquals(List.of("item (iditem)"), labels(diff.missing()));
        assertEquals(1, diff.different().size());
        assertEquals("varchar(50)", diff.different().get(0).expected().definition());
        assertEquals("varchar(20)", diff.different().get(0).actual().definition());
        assertEquals(List.of("item.propio"), labels(diff.extra()));
    }

    @Test
    public void deUnaTablaQueFaltaNoSeRepitenSusCampos() {
        List<SchemaElement> actual = base();
        actual.removeIf(x -> x.table().equals("item"));
        assertEquals(List.of("item"), labels(SchemaDiff.of(base(), actual).missing()));
        assertEquals(List.of("item"), labels(SchemaDiff.of(actual, base()).extra()));
    }

    @Test
    public void sinDefinicionEsperadaAlcanzaConQueExista() {
        List<SchemaElement> actual = base();
        actual.replaceAll(x -> x.table().equals("item_view") && !x.name().isEmpty() ? e(x.kind(), x.table(), x.name(), "int") : x);
        assertEquals(List.of(), SchemaDiff.of(base(), actual).different());
    }

    @Test
    public void clavesPorSusColumnas() {
        List<SchemaElement> keys = SchemaElement.keys(SchemaKind.FOREIGN_KEY, List.of(
                new SchemaElement.KeyColumn("a", "FK_1", "x", "hacia b"), new SchemaElement.KeyColumn("a", "FK_1", "y", "hacia b"),
                new SchemaElement.KeyColumn("a", "FK_2", "z", null)));
        assertEquals(List.of("a (x, y hacia b)", "a (z)"), labels(keys));
    }

    @Test
    public void incompletos() {
        assertThrows(IllegalArgumentException.class, () -> e(null, "a", "", ""));
        assertThrows(IllegalArgumentException.class, () -> e(SchemaKind.TABLE, " ", "", ""));
        assertThrows(IllegalArgumentException.class, () -> e(SchemaKind.TABLE, "a", "b", ""));
        assertThrows(IllegalArgumentException.class, () -> e(SchemaKind.COLUMN, "a", null, ""));
    }
}
