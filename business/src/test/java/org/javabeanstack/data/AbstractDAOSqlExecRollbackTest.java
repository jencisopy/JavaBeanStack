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

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockTimeoutException;
import jakarta.persistence.Query;
import jakarta.persistence.QueryTimeoutException;
import jakarta.transaction.Status;
import jakarta.transaction.TransactionSynchronizationRegistry;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.javabeanstack.error.IErrorInfo;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Prueba pura (sin servidor) de que {@code AbstractDAO.sqlExec} marca la
 * transacción para deshacer cuando la sentencia falla. Hibernate no lo hace
 * ante un tiempo de espera de bloqueo o de consulta (la especificación JPA los
 * exceptúa, y en SQL Server nada más la marca) y, como {@code sqlExec} captura la excepción, el contenedor
 * confirmaba lo que el lote ya había hecho.
 */
public class AbstractDAOSqlExecRollbackTest {

    private final List<String> marcas = new ArrayList<>();
    private int estado = Status.STATUS_ACTIVE;
    private RuntimeException falla;
    private RuntimeException fallaAlMarcar;
    private boolean conRegistro = true;

    @Test
    @DisplayName("Un tiempo de espera de bloqueo marca la transacción y devuelve el error")
    void bloqueoMarca() throws Exception {
        falla = new LockTimeoutException("bloqueo");
        IErrorInfo error = ejecutar();
        assertEquals(List.of("setRollbackOnly"), marcas);
        assertEquals(1, error.getErrorNumber());
        assertSame(falla, error.getException());
        assertEquals("bloqueo", error.getMessage());
    }

    @Test
    @DisplayName("Un tiempo de espera de consulta marca la transacción")
    void consultaMarca() throws Exception {
        falla = new QueryTimeoutException("consulta");
        ejecutar();
        assertEquals(List.of("setRollbackOnly"), marcas);
    }

    @Test
    @DisplayName("Sin error no marca nada")
    void sinErrorNoMarca() throws Exception {
        IErrorInfo error = ejecutar();
        assertEquals(List.of(), marcas);
        assertEquals(0, error.getErrorNumber());
    }

    @ParameterizedTest
    @DisplayName("Si no hay transacción que deshacer, no marca y devuelve el error")
    @ValueSource(ints = {Status.STATUS_NO_TRANSACTION, Status.STATUS_MARKED_ROLLBACK, Status.STATUS_ROLLEDBACK})
    void sinTransaccionActivaNoMarca(int sinActiva) throws Exception {
        estado = sinActiva;
        falla = new LockTimeoutException("bloqueo");
        IErrorInfo error = ejecutar();
        assertEquals(List.of(), marcas);
        assertSame(falla, error.getException());
    }

    @Test
    @DisplayName("Si no se puede marcar, el error que vuelve es el de la sentencia")
    void fallaAlMarcarNoTapaElError() throws Exception {
        falla = new LockTimeoutException("bloqueo");
        fallaAlMarcar = new IllegalStateException("sin transacción");
        IErrorInfo error = ejecutar();
        assertEquals(List.of("setRollbackOnly"), marcas);
        assertSame(falla, error.getException());
    }

    @Test
    @DisplayName("Fuera del servidor, sin registro de transacciones, devuelve el error")
    void sinRegistroDevuelveElError() throws Exception {
        conRegistro = false;
        falla = new LockTimeoutException("bloqueo");
        assertSame(falla, ejecutar().getException());
    }

    private IErrorInfo ejecutar() throws Exception {
        AbstractDAO dao = new AbstractDAO() {
            @Override
            public IDBLinkInfo getDBLinkInfo(String sessionId) {
                return null;
            }

            @Override
            protected EntityManager getEntityManager(String keyId) {
                return doble(EntityManager.class, metodo -> doble(Query.class, m -> {
                    if (falla != null) {
                        throw falla;
                    }
                    return 1;
                }));
            }

            @Override
            public Map<String, String> getQueryConstants(String persistUnit) {
                return Map.of();
            }
        };
        Field dbManager = AbstractDAO.class.getDeclaredField("dbManager");
        dbManager.setAccessible(true);
        dbManager.set(dao, doble(IDBManager.class, metodo -> "getEntityIdStrategic".equals(metodo) ? IDBManager.PERSESSION : null));
        dao.tsr = !conRegistro ? null : doble(TransactionSynchronizationRegistry.class, metodo -> {
            if ("getTransactionStatus".equals(metodo)) {
                return estado;
            }
            marcas.add(metodo);
            if (fallaAlMarcar != null) {
                throw fallaAlMarcar;
            }
            return null;
        });
        return dao.sqlExec(null, "update tabla set campo = 1", null);
    }

    private <T> T doble(Class<T> tipo, Function<String, Object> respuesta) {
        return tipo.cast(Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{tipo},
                (proxy, metodo, args) -> respuesta.apply(metodo.getName())));
    }
}
