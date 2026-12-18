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

import java.lang.reflect.Proxy;
import java.lang.reflect.Method;
import java.lang.reflect.InvocationHandler;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.javabeanstack.datactrl.uicomponents.IDatatable;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas unitarias de los contratos y modelos reutilizables de botones propios
 * ({@link IToolbarButtonModel}, {@link ToolbarButtonModel}), tarjetas KPI
 * ({@link IKpiCardModel}, {@link KpiCardModel}, {@link IKpiCardHandler}) y
 * métodos {@code default} retrocompatibles en {@link IDatatable}.
 */
class ToolbarButtonAndKpiCardModelTest {

    @Test
    void toolbarButtonModelValoresPorOmisionSegurosYMutadores() {
        ToolbarButtonModel btn = new ToolbarButtonModel();
        assertTrue(btn.isVisible());
        assertFalse(btn.isRequireRow());
        assertEquals(ToolbarButtonModel.DEFAULT_STYLE_CLASS, btn.getStyleClass());
        assertEquals(ToolbarButtonModel.DEFAULT_PROCESS, btn.getProcess());
        assertEquals(ToolbarButtonModel.DEFAULT_UPDATE, btn.getUpdate());

        btn.setId("COMPLETAR_SEMILLA");
        btn.setLabel("Completar semilla");
        btn.setTitle("Agregar cuentas oficiales faltantes");
        btn.setIcon("pi pi-sync");
        btn.setAction("completarSemillaOficial");
        btn.setPermission("insert");
        btn.setRequireRow(true);
        btn.setVisible(false);
        btn.setStyleClass("ui-button-info");
        btn.setProcess("@form");
        btn.setUpdate("@form :f_message:g_message");

        assertEquals("COMPLETAR_SEMILLA", btn.getId());
        assertEquals("Completar semilla", btn.getLabel());
        assertEquals("Agregar cuentas oficiales faltantes", btn.getTitle());
        assertEquals("pi pi-sync", btn.getIcon());
        assertEquals("completarSemillaOficial", btn.getAction());
        assertEquals("insert", btn.getPermission());
        assertTrue(btn.isRequireRow());
        assertFalse(btn.isVisible());
        assertEquals("ui-button-info", btn.getStyleClass());
        assertEquals("@form", btn.getProcess());
        assertEquals("@form :f_message:g_message", btn.getUpdate());

        // Nulos o blancos restauran defaults seguros
        btn.setStyleClass(null);
        btn.setProcess("   ");
        btn.setUpdate(null);
        assertEquals(ToolbarButtonModel.DEFAULT_STYLE_CLASS, btn.getStyleClass());
        assertEquals(ToolbarButtonModel.DEFAULT_PROCESS, btn.getProcess());
        assertEquals(ToolbarButtonModel.DEFAULT_UPDATE, btn.getUpdate());
    }

    @Test
    void kpiCardModelValoresPorOmisionYDerivacionDeClickable() {
        KpiCardModel card = new KpiCardModel();
        assertEquals(KpiCardModel.DEFAULT_SEVERITY, card.getSeverity());
        assertFalse(card.isActive());
        assertFalse(card.isClickable());

        card.setFilter("SIN_ENLAZAR");
        assertTrue(card.isClickable(), "Con filter no vacío debe ser clicable por omisión");

        card.setClickable(false);
        assertFalse(card.isClickable(), "setClickable(false) explícito debe prevalecer");

        KpiCardModel cardAccion = new KpiCardModel("MODO", "Modo activo", "Enlace RG 49/14", "");
        assertEquals("MODO", cardAccion.getId());
        assertEquals("Modo activo", cardAccion.getTitle());
        assertEquals("Enlace RG 49/14", cardAccion.getValue());
        assertEquals(KpiCardModel.DEFAULT_SEVERITY, cardAccion.getSeverity());
        assertFalse(cardAccion.isClickable());

        cardAccion.setAction("irAEnlaces");
        cardAccion.setSubtitle("18 cuentas en grupo 03");
        cardAccion.setIcon("pi pi-sitemap");
        cardAccion.setBadgeText("OK");
        cardAccion.setSeverity("success");
        cardAccion.setActive(true);

        assertTrue(cardAccion.isClickable());
        assertTrue(cardAccion.isActive());
        assertEquals("success", cardAccion.getSeverity());
        assertEquals("18 cuentas en grupo 03", cardAccion.getSubtitle());
        assertEquals("pi pi-sitemap", cardAccion.getIcon());
        assertEquals("OK", cardAccion.getBadgeText());
    }

    @Test
    void kpiCardHandlerInterfazFuncionalRecibeCardId() {
        AtomicReference<String> capturado = new AtomicReference<>();
        IKpiCardHandler handler = capturado::set;
        handler.onKpiCardClick("PENDIENTES");
        assertEquals("PENDIENTES", capturado.get());
    }

    @Test
    void datatableMetodosDefaultSinBotonesNiKpiCards() {
        IDatatable<?, ?> dt = crearDatatableDefault(Collections.emptyList(), Collections.emptyList());

        assertTrue(dt.getCustomButtons("DEFAULT").isEmpty());
        for (int i = -1; i <= 4; i++) {
            assertNull(dt.getCustomButtonSlot("DEFAULT", i));
            assertFalse(dt.isCustomButtonSlotRendered("DEFAULT", i));
            assertFalse(dt.isCustomButtonSlotDisabled("DEFAULT", i));
            assertEquals("", dt.getCustomButtonLabel("DEFAULT", i));
            assertEquals("", dt.getCustomButtonTitle("DEFAULT", i));
            assertEquals("", dt.getCustomButtonIcon("DEFAULT", i));
            assertEquals("", dt.getCustomButtonStyleClass("DEFAULT", i));
            assertEquals("@this", dt.getCustomButtonProcess("DEFAULT", i));
            assertEquals(":f_message:g_message", dt.getCustomButtonUpdate("DEFAULT", i));
        }
        assertFalse(dt.isCustomButtonsOverflowRendered("DEFAULT"));
        assertNull(dt.getCustomButtonsOverflowModel("DEFAULT"));
        dt.executeCustomButtonSlot("DEFAULT", 0);

        assertTrue(dt.getKpiCards("DEFAULT").isEmpty());
        assertFalse(dt.isKpiCardsVisible("DEFAULT"));
        dt.onKpiCardClick("DEFAULT", "TOTAL");
    }

    @Test
    void datatableMetodosDefaultConTresYCuatroBotonesYKpiCards() {
        ToolbarButtonModel b0 = new ToolbarButtonModel("B0", "Semilla", "act0");
        b0.setTitle("Completar semilla");
        b0.setIcon("pi pi-sync");
        b0.setStyleClass("ui-button-info");
        b0.setProcess("@form");
        b0.setUpdate(":f_list");

        ToolbarButtonModel b1 = new ToolbarButtonModel("B1", "Validar", "act1");
        ToolbarButtonModel b2 = new ToolbarButtonModel("B2", "Auditar", "act2");
        ToolbarButtonModel b3 = new ToolbarButtonModel("B3", "Extra", "act3");

        KpiCardModel kpi = new KpiCardModel("TOTAL", "Total", "306", "info");

        IDatatable<?, ?> dtTres = crearDatatableDefault(Arrays.asList(b0, b1, b2), Collections.singletonList(kpi));
        assertTrue(dtTres.isCustomButtonSlotRendered("DEFAULT", 0));
        assertTrue(dtTres.isCustomButtonSlotRendered("DEFAULT", 1));
        assertTrue(dtTres.isCustomButtonSlotRendered("DEFAULT", 2));
        assertFalse(dtTres.isCustomButtonSlotRendered("DEFAULT", 3));
        assertFalse(dtTres.isCustomButtonSlotRendered("DEFAULT", -1));
        assertFalse(dtTres.isCustomButtonsOverflowRendered("DEFAULT"));

        assertEquals("Semilla", dtTres.getCustomButtonLabel("DEFAULT", 0));
        assertEquals("Completar semilla", dtTres.getCustomButtonTitle("DEFAULT", 0));
        assertEquals("pi pi-sync", dtTres.getCustomButtonIcon("DEFAULT", 0));
        assertEquals("ui-button-info", dtTres.getCustomButtonStyleClass("DEFAULT", 0));
        assertEquals("@form", dtTres.getCustomButtonProcess("DEFAULT", 0));
        assertEquals(":f_list", dtTres.getCustomButtonUpdate("DEFAULT", 0));
        assertTrue(dtTres.isKpiCardsVisible("DEFAULT"));
        assertEquals(1, dtTres.getKpiCards("DEFAULT").size());

        IDatatable<?, ?> dtCuatro = crearDatatableDefault(Arrays.asList(b0, b1, b2, b3), null);
        assertTrue(dtCuatro.isCustomButtonSlotRendered("DEFAULT", 0));
        assertTrue(dtCuatro.isCustomButtonSlotRendered("DEFAULT", 2));
        assertNull(dtCuatro.getCustomButtonSlot("DEFAULT", 3), "El slot directo solo admite índices 0..2");
        assertTrue(dtCuatro.isCustomButtonsOverflowRendered("DEFAULT"), "Con 4 botones debe activarse el desborde");
        assertFalse(dtCuatro.isKpiCardsVisible("DEFAULT"), "Lista nula de KPI cards debe ser segura");
    }

    @SuppressWarnings("unchecked")
    private static IDatatable<?, ?> crearDatatableDefault(
            List<IToolbarButtonModel> buttons,
            List<IKpiCardModel> cards) {
        InvocationHandler handler = (Object proxy, Method method, Object[] args) -> {
            if ("getCustomButtons".equals(method.getName()) && buttons != null) {
                return buttons;
            }
            if ("getKpiCards".equals(method.getName())) {
                return cards;
            }
            if (method.isDefault()) {
                return InvocationHandler.invokeDefault(proxy, method, args);
            }
            throw new UnsupportedOperationException("Método no esperado en prueba default: " + method.getName());
        };
        IDatatable<?, ?> proxy = (IDatatable<?, ?>) Proxy.newProxyInstance(
                IDatatable.class.getClassLoader(),
                new Class<?>[]{IDatatable.class},
                handler);
        assertNotNull(proxy);
        return proxy;
    }
}
