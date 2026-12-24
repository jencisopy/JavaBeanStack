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
package org.javabeanstack.data.services;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Id;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.javabeanstack.annotation.CheckMethod;
import org.javabeanstack.data.AbstractDAO;
import org.javabeanstack.data.DataRow;
import org.javabeanstack.data.IAuditManager;
import org.javabeanstack.data.IDBLinkInfo;
import org.javabeanstack.data.IDBManager;
import org.javabeanstack.data.IDataResult;
import org.javabeanstack.data.IDataRow;
import org.javabeanstack.data.IDataSet;
import org.javabeanstack.data.model.DataResult;
import org.javabeanstack.error.ErrorInfo;
import org.javabeanstack.error.IErrorInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Canal de advertencias de los {@code @CheckMethod}, sin servidor: de la
 * validación a la fila y al resultado de grabar. El DAO es el real, con un
 * {@code EntityManager} cuyo {@code merge} devuelve otra instancia, como el de
 * JPA.
 */
public class CheckMethodWarningsTest {

    /** Fila de prueba; los atributos dicen qué responde cada validación. */
    public static class Row extends DataRow {
        @Id
        private Long idrow = 1L;
        private String first = "";
        private String second = "";
        private String other = "";
    }

    /** Dos validaciones sobre el mismo campo y una sobre otro. */
    public static class Service extends AbstractDataService {

        private final boolean warningsEnabled;

        Service(AbstractDAO realDao, boolean warningsEnabled) {
            dao = realDao;
            this.warningsEnabled = warningsEnabled;
        }

        @Override
        protected boolean isCheckWarningsEnabled() {
            return warningsEnabled ? true : super.isCheckWarningsEnabled();
        }

        @CheckMethod(fieldName = "TaxId", action = {IDataRow.INSERT, IDataRow.UPDATE})
        public IErrorInfo checkFirst(String sessionId, Row row) {
            return respond(row.first);
        }

        @CheckMethod(fieldName = "TaxId", action = {IDataRow.INSERT, IDataRow.UPDATE})
        public IErrorInfo checkSecond(String sessionId, Row row) {
            return respond(row.second);
        }

        @CheckMethod(fieldName = "other", action = {IDataRow.INSERT, IDataRow.UPDATE})
        public IErrorInfo checkOther(String sessionId, Row row) {
            return respond(row.other);
        }

        private static IErrorInfo respond(String answer) {
            IErrorInfo info = new ErrorInfo();
            if ("null".equals(answer)) {
                return null;
            }
            if (!answer.isEmpty()) {
                info.setWarning(answer.startsWith("warn"));
                //"warn" a secas: marcado como advertencia pero sin nada que decir
                if (!"warn".equals(answer)) {
                    info.setErrorNumber(59999);
                    info.setMessage(answer);
                }
            }
            return info;
        }
    }

    /** DAO real, sin contenedor. */
    static class Dao extends AbstractDAO {
        Row merged;
        final IDBLinkInfo link = proxy(IDBLinkInfo.class, Map.of("getPersistUnit", "PU1", "getAppUserSeal", "u"));
        final EntityManager em = (EntityManager) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{EntityManager.class}, (proxy, method, args) -> {
                    if ("merge".equals(method.getName())) {
                        merged = new Row();
                        //La instancia administrada puede traer avisos de una grabación anterior
                        merged.setWarnings(Map.of("viejo", new ErrorInfo("viejo", 1, "viejo")));
                        return merged;
                    }
                    return null;
                });

        Dao() throws Exception {
            set("dbManager", proxy(IDBManager.class, Map.of("getEntityIdStrategic", IDBManager.PERTHREAD)));
            set("auditManager", proxy(IAuditManager.class, Map.of("isAuditAble", false)));
        }

        private void set(String name, Object value) throws Exception {
            Field field = AbstractDAO.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(this, value);
        }

        @Override
        public IDBLinkInfo getDBLinkInfo(String sessionId) {
            return link;
        }

        @Override
        protected EntityManager getEntityManager(String keyId) {
            return em;
        }

        private static <T> T proxy(Class<T> type, Map<String, Object> answers) {
            InvocationHandler handler = (proxy, method, args) -> answers.get(method.getName());
            return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
        }
    }

    private Dao dao;
    private Service service;
    private Row row;

    @BeforeEach
    void setUp() throws Exception {
        dao = new Dao();
        service = new Service(dao, true);
        row = new Row();
        row.setAction(IDataRow.UPDATE);
        row.getProperties().put("UNIQUEKEY_NOCHECK", true);
        row.getProperties().put("FOREIGNKEY_NOCHECK", true);
    }

    private static List<String> messages(Map<String, IErrorInfo> map) {
        return map.values().stream().map(IErrorInfo::getMessage).sorted().toList();
    }

    @Test
    @DisplayName("La advertencia no bloquea, no va en los errores y queda en la fila")
    void warningDoesNotBlock() {
        row.first = "warn a";
        Map<String, IErrorInfo> errors = service.checkDataRow(null, row);

        assertTrue(errors.isEmpty());
        assertTrue(row.getErrors().isEmpty());
        assertTrue(row.isRowChecked());
        assertEquals(Set.of("taxid"), row.getWarnings().keySet());
        assertEquals("warn a", row.getWarnings().get("taxid").getMessage());
    }

    @Test
    @DisplayName("Un servicio que no las habilitó no deja advertencias en la fila ni en el resultado")
    void disabledByDefault() throws Exception {
        Service notEnabled = new Service(dao, false);
        row.first = "warn a";
        row.getProperties().put("WARNINGS", true);

        assertTrue(notEnabled.checkDataRow(null, row).isEmpty());
        assertTrue(row.isRowChecked());
        assertTrue(row.getWarnings().isEmpty());

        IDataResult result = notEnabled.merge(null, row);
        assertTrue(result.isSuccessFul());
        assertTrue(result.getWarningsMap().isEmpty());
        assertTrue(result.getRowUpdated().getWarnings().isEmpty());

        row.other = "error";
        assertEquals(Set.of("other"), notEnabled.checkDataRow(null, row).keySet());
    }

    @Test
    @DisplayName("El error bloquea igual que antes, no se graba y no figura como advertencia")
    void errorStillBlocks() throws Exception {
        row.other = "error";
        IDataResult result = service.merge(null, row);

        assertFalse(result.isSuccessFul());
        assertEquals(Set.of("other"), result.getErrorsMap().keySet());
        assertEquals(Set.of("other"), row.getErrors().keySet());
        assertTrue(result.getWarningsMap().isEmpty());
        assertFalse(row.isRowChecked());
        assertNull(dao.merged, "no llega a grabar");
    }

    @Test
    @DisplayName("Una advertencia no tapa el error de otra validación del mismo campo, en cualquier orden")
    void warningDoesNotHideErrorOnSameField() {
        for (String[] answers : new String[][]{{"warn a", "error"}, {"error", "warn a"}}) {
            row.first = answers[0];
            row.second = answers[1];
            Map<String, IErrorInfo> errors = service.checkDataRow(null, row);
            assertEquals(Set.of("taxid"), errors.keySet());
            assertEquals("error", errors.get("taxid").getMessage());
            assertFalse(row.isRowChecked());
        }
    }

    @Test
    @DisplayName("Dos advertencias del mismo campo se conservan las dos")
    void twoWarningsOnSameField() {
        row.first = "warn a";
        row.second = "warn b";
        service.checkDataRow(null, row);
        assertEquals(Set.of("taxid", "taxid#2"), row.getWarnings().keySet());
        assertEquals(List.of("warn a", "warn b"), messages(row.getWarnings()));
    }

    @Test
    @DisplayName("Marcado como advertencia pero sin mensaje, o resultado nulo: no hay advertencia")
    void emptyWarningIsIgnored() {
        row.first = "warn";
        row.other = "null";
        assertTrue(service.checkDataRow(null, row).isEmpty());
        assertTrue(row.getWarnings().isEmpty());
    }

    @Test
    @DisplayName("WARNINGS=false las apaga aunque el servicio las habilite, y los errores siguen")
    void warningsDisabled() {
        row.getProperties().put("WARNINGS", false);
        row.first = "warn a";
        row.other = "error";
        assertEquals(Set.of("other"), service.checkDataRow(null, row).keySet());
        assertTrue(row.getWarnings().isEmpty());
    }

    @Test
    @DisplayName("Volver a validar descarta las advertencias anteriores")
    void revalidationResets() {
        row.first = "warn a";
        service.checkDataRow(null, row);
        row.first = "";
        service.checkDataRow(null, row);
        assertTrue(row.getWarnings().isEmpty());
    }

    @Test
    @DisplayName("Al modificar, la fila que devuelve merge y el resultado llevan las advertencias")
    void updateKeepsWarnings() throws Exception {
        row.first = "warn a";
        IDataResult result = service.merge(null, row);

        assertTrue(result.isSuccessFul());
        assertTrue(result.getErrorsMap().isEmpty());
        assertEquals(List.of("warn a"), messages(result.getWarningsMap()));
        assertNotSame(row, result.getRowUpdated());
        assertSame(dao.merged, result.getRowUpdated());
        assertEquals(List.of("warn a"), messages(result.getRowUpdated().getWarnings()));
    }

    @Test
    @DisplayName("Si un servicio sobreescribe save y devuelve nulo, checkAndSave devuelve nulo como antes")
    void nullSaveResult() throws Exception {
        Service nullSave = new Service(dao, true) {
            @Override
            public IDataResult save(String sessionId, IDataSet dataSet) {
                return null;
            }
        };
        assertNull(nullSave.merge(null, row));
    }

    @Test
    @DisplayName("Sin advertencias, la instancia administrada no conserva las de una grabación anterior")
    void updateClearsStaleWarnings() throws Exception {
        IDataResult result = service.merge(null, row);
        assertTrue(result.isSuccessFul());
        assertTrue(result.getRowUpdated().getWarnings().isEmpty());
    }

    @Test
    @DisplayName("En el alta se conservan, con PERSIST y con MERGE")
    void insertKeepsWarnings() throws Exception {
        for (int mode : new int[]{IDataRow.PERSIST, IDataRow.MERGE}) {
            row.setPersistMode(mode);
            row.first = "warn a";
            IDataResult result = service.persist(null, row);
            assertTrue(result.isSuccessFul());
            assertEquals(List.of("warn a"), messages(result.getWarningsMap()));
            assertEquals(List.of("warn a"), messages(result.getRowUpdated().getWarnings()));
        }
    }

    @Test
    @DisplayName("Una fila ya validada que se graba con save no pierde las advertencias")
    void checkedRowSavedLater() throws Exception {
        row.first = "warn a";
        service.checkDataRow(null, row);
        row.setErrors((Map<String, IErrorInfo>) null);
        IDataResult result = service.save(null, row);
        assertEquals(List.of("warn a"), messages(result.getRowUpdated().getWarnings()));
    }

    @Test
    @DisplayName("La copia de una fila no comparte los cambios, y nulo deja los mapas vacíos")
    void rowAndResultMaps() {
        Map<String, IErrorInfo> source = new HashMap<>(Map.of("a", new ErrorInfo("a", 1, "a")));
        row.setWarnings(source);
        source.clear();
        Row copy = (Row) row.clone();
        copy.setWarnings(null);
        assertEquals(1, row.getWarnings().size());
        assertTrue(copy.getWarnings().isEmpty());

        IDataResult result = new DataResult();
        result.setWarningsMap(null);
        assertTrue(result.getWarningsMap().isEmpty());
    }
}
