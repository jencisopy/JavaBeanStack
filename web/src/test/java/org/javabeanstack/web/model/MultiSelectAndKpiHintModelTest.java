/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso
* Email: jorge.enciso.r@gmail.com
*        jenciso@javabeanstack.org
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
package org.javabeanstack.web.model;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas de las piezas genéricas del plan {@code SIFBAN} (Fase 6, D79, D80,
 * D81): la selección múltiple con «todos» ({@link MultiSelectModel}), los
 * separadores de un menú ({@link MenuSeparators}) y la ayuda y el rango de
 * una tarjeta KPI opcional ({@link KpiCardModel}).
 */
class MultiSelectAndKpiHintModelTest {

    private static MultiSelectModel<String> establecimientos() {
        return new MultiSelectModel<>(List.of(new MultiSelectModel.Option<>("001", "001 Casa central"),
                new MultiSelectModel.Option<>("002", "002 Sucursal Este"),
                new MultiSelectModel.Option<>("003", "003 Depósito")));
    }

    @Test
    @DisplayName("Given opciones, When se crea el modelo, Then todas elegidas y la etiqueta «Todos (n)»")
    void todasDeEntrada() {
        MultiSelectModel<String> m = establecimientos();
        assertTrue(m.isAllSelected());
        assertEquals(List.of("001", "002", "003"), m.getSelected());
        assertEquals("Todos (3)", m.getLabel());
        assertNull(m.getSingleSelected());
    }

    @Test
    @DisplayName("Given una, varias o ninguna elegida, When se pide la etiqueta, Then el nombre, «n elegidos» o «Ninguno»")
    void etiquetas() {
        MultiSelectModel<String> m = establecimientos();
        m.setSelected(List.of("002"));
        assertEquals("002 Sucursal Este", m.getLabel());
        assertEquals("002", m.getSingleSelected());
        m.setSelected(List.of("003", "001"));
        assertEquals("2 elegidos", m.getLabel());
        assertEquals(List.of("001", "003"), m.getSelected(), "en el orden de las opciones");
        m.clear();
        assertTrue(m.isNoneSelected());
        assertEquals("Ninguno", m.getLabel());
        m.setLabels("All ({0})", "{0} chosen", "None");
        assertEquals("None", m.getLabel());
        m.selectAll();
        assertEquals("All (3)", m.getLabel());
    }

    @Test
    @DisplayName("Given valores que no son opciones, nulos o repetidos, When se eligen, Then se descartan")
    void valoresAjenosSeDescartan() {
        MultiSelectModel<String> m = establecimientos();
        m.setSelected(Arrays.asList("999", null, "001", "001", "' or 1=1 --"));
        assertEquals(List.of("001"), m.getSelected());
        m.setSelected(null);
        assertTrue(m.isNoneSelected());
        assertFalse(m.isSelected(null));
    }

    @Test
    @DisplayName("Given una sola opción, When está elegida, Then la etiqueta es su nombre; sin opciones no está «todo» elegido")
    void bordes() {
        MultiSelectModel<Integer> uno = new MultiSelectModel<>(List.of(new MultiSelectModel.Option<>(1, "Factura")));
        assertEquals("Factura", uno.getLabel());
        assertTrue(uno.isAllSelected());
        MultiSelectModel<Integer> vacio = new MultiSelectModel<>(null);
        assertFalse(vacio.isAllSelected());
        assertTrue(vacio.isNoneSelected());
        MultiSelectModel<Integer> repetidas = new MultiSelectModel<>(List.of(new MultiSelectModel.Option<>(1, "A"),
                new MultiSelectModel.Option<>(1, "B")));
        assertEquals(1, repetidas.getOptions().size());
    }

    @Test
    @DisplayName("Given el modelo con elegidas, When se serializa (bean de vista), Then vuelve igual")
    void serializable() throws Exception {
        MultiSelectModel<String> m = establecimientos();
        m.setSelected(List.of("002"));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(m);
        }
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            @SuppressWarnings("unchecked")
            MultiSelectModel<String> copia = (MultiSelectModel<String>) in.readObject();
            assertEquals(List.of("002"), copia.getSelected());
            assertEquals(3, copia.getOptions().size());
        }
    }

    @Test
    @DisplayName("M6-07: un separador se conserva solo entre dos elementos; nunca primero, último ni doble")
    void separadores() {
        assertEquals(List.of("a", "|", "b"), MenuSeparators.compact(List.of("|", "a", "|", "|", "b", "|"), "|"::equals));
        assertEquals(List.of("a", "b"), MenuSeparators.compact(List.of("a", "b"), "|"::equals));
        assertEquals(List.of(), MenuSeparators.compact(List.of("|", "|"), "|"::equals));
        assertEquals(List.of(), MenuSeparators.compact(null, "|"::equals));
        assertEquals(List.of("a", "|", "b", "|", "c"),
                MenuSeparators.compact(List.of("a", "|", "b", "|", "c"), "|"::equals), "sin grupos vacíos no cambia");
    }

    private static KpiCardModel tarjeta(String id, int rango) {
        KpiCardModel c = new KpiCardModel(id, id, "1", "neutral");
        c.setOptionalRank(rango);
        return c;
    }

    @Test
    @DisplayName("D81: optional=true es el rango 1; con dos opcionales, la de rango menor se oculta después (desplazamiento 1)")
    void rangoYDesplazamiento() {
        KpiCardModel uno = new KpiCardModel();
        uno.setOptional(true);
        assertEquals(1, uno.getOptionalRank());
        assertTrue(uno.isOptional());
        uno.setOptional(false);
        assertEquals(0, uno.getOptionalRank());
        uno.setOptionalRank(-3);
        assertEquals(0, uno.getOptionalRank());

        List<KpiCardModel> fila = new ArrayList<>(List.of(tarjeta("TODOS", 0), tarjeta("ERRORES", 0),
                tarjeta("RECHAZADOS", 1), tarjeta("APROBADOS", 0), tarjeta("CANCELADOS", 2)));
        KpiCardModel.applyOptionalOffsets(fila);
        assertEquals(1, fila.get(2).getOptionalOffset(), "Rechazados: queda una de rango mayor");
        assertEquals(0, fila.get(4).getOptionalOffset(), "Cancelados: la primera que se oculta");
        assertEquals(0, fila.get(0).getOptionalOffset());
        assertEquals("mk-n5", KpiCardModel.rowStyleClass(fila, "mk-n"));

        List<KpiCardModel> sola = List.of(tarjeta("TODOS", 0), tarjeta("CANCELADOS", 1));
        KpiCardModel.applyOptionalOffsets(sola);
        assertEquals(0, sola.get(1).getOptionalOffset(), "una sola opcional: como antes");
    }

    @Test
    @DisplayName("D81: la ayuda arma el nombre accesible con título, cantidad y ayuda; sin ayuda, ninguno")
    void ayudaYNombreAccesible() {
        KpiCardModel c = new KpiCardModel("RECHAZADOS", "Rechazados", "1", "danger");
        assertNull(c.getHint());
        assertNull(c.getAccessibleLabel(), "sin ayuda, el nombre accesible de siempre");
        c.setHint("   ");
        assertNull(c.getHint());
        c.setHint("Rechazados por SIFEN. Ya están contados en «Con errores»: no se suman");
        assertEquals("Rechazados: 1. Rechazados por SIFEN. Ya están contados en «Con errores»: no se suman",
                c.getAccessibleLabel());
        c.setValue("—");
        assertTrue(c.getAccessibleLabel().startsWith("Rechazados: —. "));
    }
}
