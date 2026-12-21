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

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.javabeanstack.data.DataRow;
import org.javabeanstack.data.IDataLink;
import org.javabeanstack.data.IDataRow;
import org.javabeanstack.data.model.DataSet;
import org.javabeanstack.datactrl.uicomponents.IDatatable;
import org.javabeanstack.events.IAppSystemEvents;
import org.javabeanstack.model.IAppObjectAuth;
import org.javabeanstack.web.util.AppResourceSearcher;
import org.javabeanstack.web.util.FacesContextUtil;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias offline del permiso al grabar en
 * {@link AbstractDataController}: {@code doAction} controla el permiso al
 * empezar la operación, pero una vista abierta con el permiso podía grabar
 * después de que el administrador se lo quitara, porque {@code update()} y
 * {@code update(IDataSet)} no lo volvían a mirar.
 *
 * <p>El controlador de prueba es de solo lectura: si el permiso pasa,
 * {@code update} llega al grabado de {@code AbstractDataObject}, que corta
 * sin ir a la base, y termina en {@code afterAction}; eso es lo que se
 * comprueba como «pasa al grabado».</p>
 *
 * @author Jorge Enciso
 */
public class AbstractDataControllerUpdateAuthTest {

    private static final String NOT_AUTHORIZED = "No esta autorizado para realizar esta operación";

    /**
     * Mensajes y parámetros que el controlador mandó a la vista.
     */
    static class FacesRecorder extends FacesContextUtil {

        final List<String> warnings = new ArrayList<>();
        final List<Object> results = new ArrayList<>();

        @Override
        public void showWarn(String message) {
            warnings.add(message);
        }

        @Override
        public void addCallbackParam(String param, Object value) {
            if ("result".equals(param)) {
                results.add(value);
            }
        }
    }

    /**
     * Controlador mínimo con permisos que se pueden quitar a mitad de camino.
     */
    static class ControladorPrueba extends AbstractDataController<IDataRow> {

        /** Operaciones negadas en este momento. */
        final Set<String> denied = new HashSet<>();
        /** Operaciones consultadas al servicio de permisos. */
        final List<String> checked = new ArrayList<>();
        /** Resultados que llegaron a afterAction (pasó al grabado). */
        final List<Boolean> saved = new ArrayList<>();
        final FacesRecorder faces = new FacesRecorder();
        IDataRow current;

        ControladorPrueba() {
            setReadWrite(false);
        }

        @Override
        public Integer checkAuthorization(String action) {
            checked.add(action);
            return denied.contains(action) ? IAppObjectAuth.DENIED : IAppObjectAuth.ALLOWED;
        }

        @Override
        public IDataRow getRow() {
            return current;
        }

        @Override
        public FacesContextUtil getFacesCtx() {
            return faces;
        }

        @Override
        protected void afterAction(boolean success) {
            saved.add(success);
        }

        /** Lo que deja un doAction que empezó con el permiso. */
        void opened(String operation, int rowAction) {
            current = new DataRow();
            current.setAction(rowAction);
            initAction(operation, true);
        }

        /**
         * Prepara el controlador para pasar por {@code doAction} real: la
         * fila existe y la acción se permite; los avisos de {@code doAction}
         * (que usa el campo privado) van al mismo registro.
         */
        ControladorPrueba withDoAction(int rowAction) throws Exception {
            current = new DataRow();
            current.setAction(rowAction);
            Field field = AbstractDataController.class.getDeclaredField("facesCtx");
            field.setAccessible(true);
            field.set(this, faces);
            return this;
        }

        @Override
        public boolean allowAction(int action) {
            return true;
        }

        @Override
        protected int getCantidadMensajes() {
            return 0;
        }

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

    private static void assertRejected(ControladorPrueba ctrl, boolean result) {
        assertFalse(result, "no debe grabar");
        assertTrue(ctrl.saved.isEmpty(), "no debe llegar al grabado");
        assertEquals(List.of(NOT_AUTHORIZED), ctrl.faces.warnings, "el aviso de doAction, una vez");
        assertEquals(List.of(Boolean.FALSE), ctrl.faces.results, "result falso a la vista");
    }

    @Test
    @DisplayName("Given una modificación abierta con permiso, When se quita update y se graba, Then no graba y avisa")
    public void testUpdateDeniedAfterOpening() {
        ControladorPrueba ctrl = new ControladorPrueba();
        ctrl.opened("update", IDataRow.UPDATE);
        ctrl.denied.add("update");

        assertRejected(ctrl, ctrl.update());
        assertEquals(List.of("update"), ctrl.checked);
    }

    @Test
    @DisplayName("Given un alta (insert o insertcopy) abierta con permiso, When se quita insert y se graba, Then no graba")
    public void testInsertDeniedAfterOpening() {
        for (String operation : new String[]{"insert", "insertcopy", "agregar", "1"}) {
            ControladorPrueba ctrl = new ControladorPrueba();
            ctrl.opened(operation, IDataRow.INSERT);
            ctrl.denied.add("insert");

            assertRejected(ctrl, ctrl.update());
            assertEquals(List.of("insert"), ctrl.checked, operation);
        }
    }

    @Test
    @DisplayName("Given una baja abierta con permiso, When se quita delete y se graba por update(IDataSet), Then no graba")
    public void testDeleteDeniedAfterOpeningWithDataSet() {
        for (String operation : new String[]{"delete", "borrar", "3"}) {
            ControladorPrueba ctrl = new ControladorPrueba();
            ctrl.opened(operation, IDataRow.DELETE);
            ctrl.denied.add("delete");
            DataSet dataSet = new DataSet();
            dataSet.add("DataRow", ctrl.current);

            assertRejected(ctrl, ctrl.update(dataSet));
            assertEquals(List.of("delete"), ctrl.checked, operation);
        }
    }

    @Test
    @DisplayName("Given el permiso vigente, When se graba por update() y por update(IDataSet), Then pasa al grabado sin aviso")
    public void testAllowedReachesSave() {
        ControladorPrueba ctrl = new ControladorPrueba();
        ctrl.opened("update", IDataRow.UPDATE);
        ctrl.update();
        DataSet dataSet = new DataSet();
        dataSet.add("DataRow", ctrl.current);
        ctrl.update(dataSet);

        assertEquals(2, ctrl.saved.size(), "las dos grabaciones llegan al grabado");
        assertTrue(ctrl.faces.warnings.isEmpty());
        assertEquals(List.of("update", "update"), ctrl.checked, "el permiso se pide en cada grabación");
    }

    @Test
    @DisplayName("Given la acción vacía, When se graba, Then la operación sale del estado del registro")
    public void testOperationFromRowState() {
        int[] states = {IDataRow.INSERT, IDataRow.UPDATE, IDataRow.DELETE};
        String[] operations = {"insert", "update", "delete"};
        for (int i = 0; i < states.length; i++) {
            ControladorPrueba ctrl = new ControladorPrueba();
            ctrl.current = new DataRow();
            ctrl.current.setAction(states[i]);
            ctrl.denied.add(operations[i]);

            assertRejected(ctrl, ctrl.update());
            assertEquals(List.of(operations[i]), ctrl.checked);
        }
    }

    @Test
    @DisplayName("Given una vista bajada a VIEW con el registro modificado, When se graba, Then se controla update")
    public void testViewActionDoesNotBypass() {
        ControladorPrueba ctrl = new ControladorPrueba();
        ctrl.opened("VIEW", IDataRow.UPDATE);
        ctrl.denied.add("update");

        assertRejected(ctrl, ctrl.update());
    }

    @Test
    @DisplayName("Given el registro sin cambios y sin acción de escritura, When se graba, Then no se consulta ningún permiso")
    public void testNothingToSave() {
        ControladorPrueba ctrl = new ControladorPrueba();
        ctrl.opened("view", 0);
        ctrl.denied.add("update");
        ctrl.update();

        assertTrue(ctrl.checked.isEmpty());
        assertEquals(1, ctrl.saved.size());
    }

    @Test
    @DisplayName("Given un set con hijas agregadas, When el registro propio es una modificación, Then solo se controla update")
    public void testChildRowsDoNotCount() {
        ControladorPrueba ctrl = new ControladorPrueba();
        ctrl.opened("update", IDataRow.UPDATE);
        ctrl.denied.add("insert");
        ctrl.denied.add("delete");
        DataRow child = new DataRow();
        child.setAction(IDataRow.INSERT);
        DataSet dataSet = new DataSet();
        dataSet.add("DataRow", ctrl.current);
        dataSet.add("Child", child);
        ctrl.update(dataSet);

        assertEquals(List.of("update"), ctrl.checked);
        assertEquals(1, ctrl.saved.size());
        assertTrue(ctrl.faces.warnings.isEmpty());
    }

    /**
     * Controlador que autoriza {@code anular} contra otro objeto (la pantalla
     * principal), como las ventas del inmobiliario de Maker (E1-11).
     */
    static class ControladorPrincipal extends ControladorPrueba {

        @Override
        protected Integer checkOperationAuthorization(String operation) {
            if ("anular".equals(operation)) {
                checked.add("principal:" + operation);
                return denied.contains("principal:" + operation) ? IAppObjectAuth.DENIED : IAppObjectAuth.ALLOWED;
            }
            return super.checkOperationAuthorization(operation);
        }
    }

    @Test
    @DisplayName("Given doAction autorizó una operación con el método de la pantalla, When se graba, Then se vuelve a pedir con el mismo método")
    public void testSaveUsesTheMethodOfDoAction() throws Exception {
        ControladorPrueba ctrl = new ControladorPrincipal().withDoAction(IDataRow.UPDATE);
        assertTrue(ctrl.doAction("anular"));
        ctrl.denied.add("anular");

        ctrl.update();
        assertEquals(List.of("principal:anular", "principal:anular"), ctrl.checked,
                "al empezar y al grabar, contra la principal; nunca contra la pantalla actual");
        assertEquals(1, ctrl.saved.size(), "negado en la pantalla actual no importa");

        ControladorPrueba denied = new ControladorPrincipal().withDoAction(IDataRow.UPDATE);
        assertTrue(denied.doAction("anular"));
        denied.denied.add("principal:anular");
        denied.faces.results.clear();
        assertRejected(denied, denied.update());
    }

    @Test
    @DisplayName("Given doAction autorizó una modificación, When se graba con update(IDataSet), Then pide la operación registrada")
    public void testDoActionRecordsTheOperation() throws Exception {
        ControladorPrueba ctrl = new ControladorPrueba().withDoAction(IDataRow.UPDATE);
        assertTrue(ctrl.doAction("modificar"));
        assertEquals("update", ctrl.getUpdateOperation());
        ctrl.denied.add("update");
        DataSet dataSet = new DataSet();
        dataSet.add("DataRow", ctrl.current);

        ctrl.faces.results.clear();
        assertRejected(ctrl, ctrl.update(dataSet));
    }

    @Test
    @DisplayName("Given una acción propia que solo exige abrir la pantalla, When se graba con update negado, Then pide solo ese permiso y graba")
    public void testCustomActionRecordsItsPermission() {
        ControladorPrueba ctrl = new ControladorPrueba();
        ctrl.opened("recuperar", IDataRow.UPDATE);
        ctrl.setAuthorizedOperation("execute");
        ctrl.denied.add("update");

        ctrl.update();
        assertEquals(List.of("execute"), ctrl.checked, "no cae al update del estado del registro");
        assertEquals(1, ctrl.saved.size());

        ControladorPrueba denied = new ControladorPrueba();
        denied.opened("recuperar", IDataRow.UPDATE);
        denied.setAuthorizedOperation("execute");
        denied.denied.add("execute");
        assertRejected(denied, denied.update());
    }

    @Test
    @DisplayName("Given la operación registrada para otra acción, When la acción en curso cambió, Then no se usa y se controla la del registro")
    public void testRecordOnlyForItsAction() {
        ControladorPrueba ctrl = new ControladorPrueba();
        ctrl.opened("recuperar", IDataRow.UPDATE);
        ctrl.setAuthorizedOperation("execute");
        ctrl.opened("update", IDataRow.UPDATE);
        ctrl.denied.add("update");

        assertRejected(ctrl, ctrl.update());
        assertEquals(List.of("update"), ctrl.checked);
    }

    @Test
    @DisplayName("Given doAction bajó a una acción que no escribe, When se graba con el registro modificado, Then no queda nada registrado y se controla update")
    public void testReadActionDoesNotRecord() throws Exception {
        ControladorPrueba ctrl = new ControladorPrincipal().withDoAction(IDataRow.UPDATE);
        assertTrue(ctrl.doAction("anular"));
        assertTrue(ctrl.doAction("view"));
        ctrl.denied.add("update");
        ctrl.checked.clear();
        ctrl.faces.results.clear();

        assertRejected(ctrl, ctrl.update());
        assertEquals(List.of("update"), ctrl.checked);
    }

    @Test
    @DisplayName("Given doAction negado, When se graba, Then no queda la operación autorizada antes")
    public void testDeniedDoActionClearsRecord() throws Exception {
        ControladorPrueba ctrl = new ControladorPrincipal().withDoAction(IDataRow.UPDATE);
        assertTrue(ctrl.doAction("anular"));
        ctrl.denied.add("delete");
        assertFalse(ctrl.doAction("delete"));
        assertEquals("update", ctrl.getUpdateOperation(),
                "el doAction negado descarta «anular»: la operación sale del estado del registro");
    }

    @Test
    @DisplayName("toWriteOperation traduce las acciones de doAction; las que no escriben dan nulo")
    public void testToWriteOperation() {
        assertEquals("insert", AbstractDataController.toWriteOperation("INSERT"));
        assertEquals("insert", AbstractDataController.toWriteOperation("insertcopy"));
        assertEquals("update", AbstractDataController.toWriteOperation("modificar"));
        assertEquals("update", AbstractDataController.toWriteOperation("2"));
        assertEquals("delete", AbstractDataController.toWriteOperation("borrar"));
        assertEquals("confirm", AbstractDataController.toWriteOperation("confirm"));
        assertEquals("anular", AbstractDataController.toWriteOperation("anular"));
        assertEquals("cerrar", AbstractDataController.toWriteOperation("cerrar"));
        for (String action : new String[]{null, "", "view", "VIEW", "consult", "read", "revert", "print"}) {
            assertNull(AbstractDataController.toWriteOperation(action), String.valueOf(action));
        }
    }
}
