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

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.List;
import org.javabeanstack.datactrl.uicomponents.IDatatable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas unitarias de lo que el plan {@code SIFBAN} (Fase 3, D10, D12, D75) agrega
 * a los contratos de botones propios y tarjetas KPI: grupos de botones,
 * {@code selection}, {@code ajax}, separadores, tarjeta que refina
 * ({@code refine}) y tarjeta opcional ({@code optional}), con sus
 * {@code default} retrocompatibles en las interfaces.
 */
class ToolbarButtonGroupAndKpiRefineModelTest {

    /** Implementación mínima que solo trae los métodos abstractos de siempre. */
    private static IToolbarButtonModel botonSoloContratoViejo(boolean requireRow) {
        InvocationHandler handler = (Object proxy, Method method, Object[] args) -> {
            if ("isRequireRow".equals(method.getName())) {
                return requireRow;
            }
            if (method.isDefault()) {
                return InvocationHandler.invokeDefault(proxy, method, args);
            }
            return null;
        };
        return (IToolbarButtonModel) Proxy.newProxyInstance(IToolbarButtonModel.class.getClassLoader(),
                new Class<?>[]{IToolbarButtonModel.class}, handler);
    }

    @Test
    @DisplayName("Given un modelo de botón nuevo, When no se fija selection, Then se deriva de requireRow")
    void selectionSeDerivaDeRequireRow() {
        ToolbarButtonModel btn = new ToolbarButtonModel();
        assertEquals(IToolbarButtonModel.SELECTION_NONE, btn.getSelection());
        btn.setRequireRow(true);
        assertEquals(IToolbarButtonModel.SELECTION_ONE, btn.getSelection(), "requireRow=true equivale a one");
        assertTrue(btn.isAjax());
        assertNull(btn.getGroup());
        assertFalse(btn.isSeparator());
    }

    @Test
    @DisplayName("Given valores de selection, When se fijan, Then solo la lista cerrada none|one|many se guarda")
    void selectionListaCerrada() {
        ToolbarButtonModel btn = new ToolbarButtonModel();
        btn.setSelection("MANY");
        assertEquals("many", btn.getSelection());
        btn.setSelection(" one ");
        assertEquals("one", btn.getSelection());
        btn.setSelection("none");
        assertEquals("none", btn.getSelection());
        btn.setRequireRow(true);
        btn.setSelection("todas");
        assertEquals("one", btn.getSelection(), "Un valor fuera de la lista vuelve a la regla de requireRow");
        btn.setSelection(null);
        assertEquals("one", btn.getSelection());
    }

    @Test
    @DisplayName("Given ajax, grupo y separador, When se fijan, Then el modelo los devuelve y el grupo vacío es nulo")
    void ajaxGrupoYSeparador() {
        ToolbarButtonModel btn = new ToolbarButtonModel("KUDE", "KuDE", "feKude");
        btn.setAjax(false);
        btn.setGroup("EMISION");
        assertFalse(btn.isAjax());
        assertEquals("EMISION", btn.getGroup());
        btn.setGroup("  ");
        assertNull(btn.getGroup());
        ToolbarButtonModel sep = new ToolbarButtonModel();
        sep.setSeparator(true);
        assertTrue(sep.isSeparator());
    }

    @Test
    @DisplayName("Given una implementación vieja del contrato, When se leen los atributos nuevos, Then valen las defaults y los setters avisan")
    void defaultsRetrocompatiblesDelBoton() {
        IToolbarButtonModel viejo = botonSoloContratoViejo(true);
        assertEquals("one", viejo.getSelection());
        assertTrue(viejo.isAjax());
        assertNull(viejo.getGroup());
        assertFalse(viejo.isSeparator());
        assertThrows(UnsupportedOperationException.class, () -> viejo.setSelection("many"));
        assertThrows(UnsupportedOperationException.class, () -> viejo.setAjax(false));
        assertThrows(UnsupportedOperationException.class, () -> viejo.setGroup("X"));
        assertThrows(UnsupportedOperationException.class, () -> viejo.setSeparator(true));
        assertEquals("none", botonSoloContratoViejo(false).getSelection());
    }

    @Test
    @DisplayName("Given un grupo, When se le agregan ítems, Then conserva el orden y los separadores")
    void grupoConservaOrdenYSeparadores() {
        ToolbarButtonGroupModel grupo = new ToolbarButtonGroupModel("EMISION", "Emisión", "pi pi-send");
        grupo.setTitle("Acciones de emisión");
        ToolbarButtonModel a = new ToolbarButtonModel("TRANSFERIR", "Transferir…", "feTransferir");
        ToolbarButtonModel sep = new ToolbarButtonModel();
        sep.setSeparator(true);
        ToolbarButtonModel b = new ToolbarButtonModel("VALIDAR", "Validar", "feValidar");
        grupo.getItems().add(a);
        grupo.getItems().add(sep);
        grupo.getItems().add(b);
        assertEquals("EMISION", grupo.getId());
        assertEquals("Emisión", grupo.getLabel());
        assertEquals("pi pi-send", grupo.getIcon());
        assertEquals("Acciones de emisión", grupo.getTitle());
        assertEquals(3, grupo.getItems().size());
        assertSame(a, grupo.getItems().get(0));
        assertTrue(grupo.getItems().get(1).isSeparator());
        assertSame(b, grupo.getItems().get(2));
    }

    @Test
    @DisplayName("CA3-05: Given refine declarado (también vacío), Then la tarjeta es clicable; sin refine, como hoy")
    void refineHaceClicableLaTarjeta() {
        KpiCardModel comoHoy = new KpiCardModel("INFO", "Informativa", "3", "info");
        assertNull(comoHoy.getRefine());
        assertFalse(comoHoy.isClickable(), "Sin filter, action ni refine sigue siendo informativa");

        KpiCardModel todos = new KpiCardModel("TODOS", "Todos", "6", "neutral");
        todos.setRefine("");
        assertEquals("", todos.getRefine());
        assertTrue(todos.isClickable(), "refine vacío es la tarjeta que suelta: tiene que ser clicable");

        KpiCardModel pendientes = new KpiCardModel("PENDIENTES", "Pendientes", "3", "info");
        pendientes.setRefine("  grupo = 'P'  ");
        assertEquals("grupo = 'P'", pendientes.getRefine());
        assertTrue(pendientes.isClickable());
        pendientes.setClickable(false);
        assertFalse(pendientes.isClickable(), "El clickable explícito sigue mandando");
        pendientes.setRefine(null);
        assertNull(pendientes.getRefine());
    }

    @Test
    @DisplayName("CA3-09: Given optional, When se fija, Then el modelo lo devuelve; por omisión no es opcional")
    void optionalDelModelo() {
        KpiCardModel card = new KpiCardModel();
        assertFalse(card.isOptional());
        card.setOptional(true);
        assertTrue(card.isOptional());
    }

    @Test
    @DisplayName("Given una tarjeta con solo el contrato viejo, When se leen refine y optional, Then valen las defaults")
    void defaultsRetrocompatiblesDeLaTarjeta() {
        IKpiCardModel vieja = (IKpiCardModel) Proxy.newProxyInstance(IKpiCardModel.class.getClassLoader(),
                new Class<?>[]{IKpiCardModel.class}, (proxy, method, args) ->
                method.isDefault() ? InvocationHandler.invokeDefault(proxy, method, args) : null);
        assertNull(vieja.getRefine());
        assertFalse(vieja.isOptional());
        assertThrows(UnsupportedOperationException.class, () -> vieja.setRefine("x"));
        assertThrows(UnsupportedOperationException.class, () -> vieja.setOptional(true));
    }

    @Test
    @DisplayName("Given un IDatatable sin implementación nueva, When se consultan grupos y refine, Then todo es neutro")
    void defaultsDeIDatatable() {
        IDatatable<?, ?> dt = (IDatatable<?, ?>) Proxy.newProxyInstance(IDatatable.class.getClassLoader(),
                new Class<?>[]{IDatatable.class}, (proxy, method, args) -> {
                    if (method.isDefault()) {
                        return InvocationHandler.invokeDefault(proxy, method, args);
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
        assertTrue(dt.getCustomButtonGroups("DEFAULT").isEmpty());
        assertNull(dt.getCustomButtonGroupSlot("DEFAULT", 0));
        assertFalse(dt.isCustomButtonGroupSlotRendered("DEFAULT", 1));
        assertNull(dt.getCustomButtonGroupModel("DEFAULT", "EMISION"));
        assertEquals("", dt.getCustomButtonDisabledReason("DEFAULT", "VALIDAR"));
        assertEquals("", dt.getCustomButtonGroupDisabledSummary("DEFAULT", "EMISION"));
        assertNull(dt.getActiveKpiRefine("DEFAULT"));
        dt.toggleKpiRefine("DEFAULT", "PENDIENTES");
        dt.clearKpiRefine("DEFAULT");
        assertEquals("", dt.getKpiCardsStyleClass("DEFAULT"));
        assertEquals(2, IDatatable.MAX_CUSTOM_BUTTON_GROUPS);
    }

    @Test
    @DisplayName("Given tres grupos a la vista, When se piden los huecos, Then solo hay dos (0 y 1)")
    void soloDosHuecosDeGrupo() {
        List<IToolbarButtonGroupModel> tres = List.of(
                new ToolbarButtonGroupModel("A", "A", null),
                new ToolbarButtonGroupModel("B", "B", null),
                new ToolbarButtonGroupModel("C", "C", null));
        IDatatable<?, ?> dt = (IDatatable<?, ?>) Proxy.newProxyInstance(IDatatable.class.getClassLoader(),
                new Class<?>[]{IDatatable.class}, (proxy, method, args) -> {
                    if ("getCustomButtonGroups".equals(method.getName())) {
                        return tres;
                    }
                    if (method.isDefault()) {
                        return InvocationHandler.invokeDefault(proxy, method, args);
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
        assertEquals("A", dt.getCustomButtonGroupSlot("DEFAULT", 0).getId());
        assertEquals("B", dt.getCustomButtonGroupSlot("DEFAULT", 1).getId());
        assertNull(dt.getCustomButtonGroupSlot("DEFAULT", 2));
        assertNull(dt.getCustomButtonGroupSlot("DEFAULT", -1));
    }

    @Test
    @DisplayName("Given una fila con una tarjeta opcional, When se pide la clase de la fila, Then es el prefijo y la cantidad")
    void claseDeFilaConOpcional() {
        KpiCardModel a = new KpiCardModel("A", "A", "1", "info");
        KpiCardModel b = new KpiCardModel("B", "B", "2", "info");
        b.setOptional(true);
        assertEquals("fila-n2", KpiCardModel.rowStyleClass(List.of(a, b), "fila-n"));
        assertEquals("fila-n2", KpiCardModel.rowStyleClass(List.of(a, b), " fila-n "), "el prefijo va sin espacios");
    }

    @Test
    @DisplayName("Given una fila sin opcionales, vacía o sin prefijo, When se pide la clase, Then es vacía")
    void claseDeFilaSinOpcional() {
        KpiCardModel a = new KpiCardModel("A", "A", "1", "info");
        KpiCardModel b = new KpiCardModel("B", "B", "2", "info");
        b.setOptional(true);
        assertEquals("", KpiCardModel.rowStyleClass(List.of(a), "fila-n"));
        assertEquals("", KpiCardModel.rowStyleClass(List.of(), "fila-n"));
        assertEquals("", KpiCardModel.rowStyleClass(null, "fila-n"));
        assertEquals("", KpiCardModel.rowStyleClass(List.of(a, b), null));
        assertEquals("", KpiCardModel.rowStyleClass(List.of(a, b), " "));
    }
}
