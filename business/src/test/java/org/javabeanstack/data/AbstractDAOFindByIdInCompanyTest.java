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
import jakarta.persistence.Id;
import jakarta.transaction.Status;
import jakarta.transaction.TransactionSynchronizationRegistry;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import org.javabeanstack.annotation.DBFilter;
import org.javabeanstack.data.services.AbstractDataService;
import org.javabeanstack.exceptions.CompanyError;
import org.javabeanstack.model.IAppCompany;
import org.javabeanstack.model.appcatalog.AppCompany;
import org.javabeanstack.model.appcatalog.AppUser;
import org.javabeanstack.security.ISessions;
import org.javabeanstack.security.model.UserSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code AbstractDAO.findByIdInCompany}: un registro se devuelve solo si es de
 * la empresa de la sesión o de una que esa empresa agrupa (plan
 * {@code RESTEMP}, §1.2.1).
 *
 * <p>Es un test PURO. La sesión, la empresa y el {@code DBLinkInfo} son los
 * reales, para que la máscara se resuelva con el código de producción; son
 * dobles {@code ISessions} y el {@code EntityManager}, que anota cada lectura:
 * así se comprueba también qué falla antes de leer la base.</p>
 *
 * @author Jorge Enciso
 */
@DisplayName("AbstractDAO.findByIdInCompany: lectura acotada a la empresa (RESTEMP)")
public class AbstractDAOFindByIdInCompanyTest {

    private static final String SESSION = "sesion";
    private static final Long ID = 7L;

    private final AbstractDAO dao = new AbstractDAO() {
    };
    private final List<Object> reads = new ArrayList<>();
    private UserSession session;
    private DataRow stored;

    @BeforeEach
    void setUp() throws Exception {
        login(company(30L, null));
        set("sessions", stub(ISessions.class, (method, args) -> switch (method) {
            case "getUserSession" -> SESSION.equals(args[0]) ? session : null;
            case "getDBLinkInfo" -> linkInfo((String) args[0]);
            default -> null;
        }));
        EntityManager em = stub(EntityManager.class, (method, args) -> {
            reads.add(args[1]);
            return ID.equals(args[1]) ? stored : null;
        });
        set("dbManager", stub(IDBManager.class, (method, args) -> switch (method) {
            case "getEntityIdStrategic" -> IDBManager.PERTHREAD;
            case "getEntityManager" -> em;
            default -> null;
        }));
        dao.tsr = stub(TransactionSynchronizationRegistry.class,
                (method, args) -> Status.STATUS_NO_TRANSACTION);
    }

    @Test
    @DisplayName("Propio: se devuelve")
    void own() throws Exception {
        stored = new WithCompany(30L);
        assertSame(stored, dao.findByIdInCompany(WithCompany.class, SESSION, ID));
    }

    @Test
    @DisplayName("Ajeno: nulo, aunque findById sí lo encuentre")
    void foreign() throws Exception {
        stored = new WithCompany(90L);
        assertNull(dao.findByIdInCompany(WithCompany.class, SESSION, ID));
        assertSame(stored, dao.findById(WithCompany.class, SESSION, ID));
    }

    @Test
    @DisplayName("Inexistente: nulo, igual que el ajeno")
    void missing() throws Exception {
        stored = new WithCompany(30L);
        assertNull(dao.findByIdInCompany(WithCompany.class, SESSION, 8L));
        assertEquals(List.of(8L), reads);
    }

    @Test
    @DisplayName("Id nulo: nulo, sin leer la base")
    void nullId() throws Exception {
        assertNull(dao.findByIdInCompany(WithCompany.class, SESSION, null));
        assertTrue(reads.isEmpty());
    }

    @Test
    @DisplayName("Empresa con máscara: vale la máscara y no el idcompany")
    void maskedCompany() throws Exception {
        login(company(90L, 30L));
        assertOwn(30L);
        assertForeign(90L);
    }

    @Test
    @DisplayName("Máscara en cero: no hay máscara, vale el idcompany")
    void zeroMask() throws Exception {
        login(company(90L, 0L));
        assertOwn(90L);
        assertForeign(0L);
    }

    @Test
    @DisplayName("Empresa que agrupa: valen la propia y las agrupadas, cada una con su máscara")
    void groupedCompanies() throws Exception {
        login(company(30L, null, company(31L, null), company(91L, 32L)));
        assertOwn(30L);
        assertOwn(31L);
        assertOwn(32L);
        assertForeign(91L);
        assertForeign(33L);
    }

    @Test
    @DisplayName("Empresa declarada long o Integer: se compara como número")
    void numericTypes() throws Exception {
        stored = new WithPrimitiveCompany(30L);
        assertSame(stored, dao.findByIdInCompany(WithPrimitiveCompany.class, SESSION, ID));
        stored = new WithPrimitiveCompany(90L);
        assertNull(dao.findByIdInCompany(WithPrimitiveCompany.class, SESSION, ID));
        //Sin asignar: un long vale cero, que no es ninguna empresa
        stored = new WithPrimitiveCompany(0L);
        assertNull(dao.findByIdInCompany(WithPrimitiveCompany.class, SESSION, ID));

        stored = new WithIntegerCompany(30);
        assertSame(stored, dao.findByIdInCompany(WithIntegerCompany.class, SESSION, ID));
        stored = new WithIntegerCompany(90);
        assertNull(dao.findByIdInCompany(WithIntegerCompany.class, SESSION, ID));
    }

    @Test
    @DisplayName("Empresa por anotación: se sigue el camino completo")
    void annotatedPath() throws Exception {
        stored = new Lot(new Block(new WithCompany(30L)));
        assertSame(stored, dao.findByIdInCompany(Lot.class, SESSION, ID));
        stored = new Lot(new Block(new WithCompany(90L)));
        assertNull(dao.findByIdInCompany(Lot.class, SESSION, ID));
    }

    @Test
    @DisplayName("Empresa por anotación con un tramo nulo, en cualquier nivel: nulo")
    void annotatedPathWithNullStep() throws Exception {
        for (Lot lot : List.of(new Lot(null), new Lot(new Block(null)),
                new Lot(new Block(new WithCompany(null))))) {
            stored = lot;
            assertNull(dao.findByIdInCompany(Lot.class, SESSION, ID));
        }
    }

    @Test
    @DisplayName("Registro sin empresa asignada: nulo, también si una agrupada no tiene id")
    void rowWithoutCompany() throws Exception {
        assertForeign(null);
        login(company(30L, null, company(null, null)));
        assertForeign(null);
    }

    @Test
    @DisplayName("Entidad que no declara su empresa: falla con su nombre, antes de leer la base")
    void entityWithoutCompany() {
        stored = new WithoutCompany();
        for (Class<? extends DataRow> type : List.of(WithoutCompany.class,
                WithOtherFilter.class, WithEmptyFilter.class)) {
            IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> dao.findByIdInCompany(type, SESSION, ID));
            assertTrue(error.getMessage().contains(type.getName()));
        }
        assertTrue(reads.isEmpty());
    }

    @Test
    @DisplayName("Sesión nula o inexistente: CompanyError, antes de leer la base")
    void missingSession() {
        stored = new WithCompany(30L);
        assertCompanyError(null);
        assertCompanyError("otra");
    }

    @Test
    @DisplayName("Sesión sin empresa: CompanyError, antes de leer la base")
    void sessionWithoutCompany() {
        stored = new WithCompany(30L);
        login(null);
        assertCompanyError(SESSION);
        session.setIdCompany(0L);
        assertCompanyError(SESSION);
    }

    @Test
    @DisplayName("Sesión vencida: CompanyError, aunque conserve el id de su empresa")
    void expiredSession() {
        stored = new WithCompany(30L);
        //Así la deja Sessions.getUserSession al vencer
        session.setUser(null);
        session.setCompany(null);
        assertEquals(30L, session.getIdCompany());
        assertCompanyError(SESSION);
    }

    @Test
    @DisplayName("Propio de otro período: se devuelve, aunque la sesión filtre por período")
    void ownFromOtherPeriod() throws Exception {
        org.javabeanstack.data.DBFilter filter = new org.javabeanstack.data.DBFilter();
        filter.addFilter("idempresa", 30L, 1);
        filter.addFilter("idperiodo", 2L, 1);
        session.setDBFilter(filter);
        WithCompany row = new WithCompany(30L);
        row.idperiodo = 1L;
        stored = row;
        assertSame(row, dao.findByIdInCompany(WithCompany.class, SESSION, ID));
    }

    @Test
    @DisplayName("El servicio delega en el DAO y conserva el control")
    void serviceDelegates() throws Exception {
        Service service = new Service(dao);
        stored = new WithCompany(30L);
        assertSame(stored, service.findByIdInCompany(WithCompany.class, SESSION, ID));
        stored = new WithCompany(90L);
        assertNull(service.findByIdInCompany(WithCompany.class, SESSION, ID));
    }

    private void assertOwn(Long idempresa) throws Exception {
        stored = new WithCompany(idempresa);
        assertSame(stored, dao.findByIdInCompany(WithCompany.class, SESSION, ID),
                "debería ser propio: " + idempresa);
    }

    private void assertForeign(Long idempresa) throws Exception {
        stored = new WithCompany(idempresa);
        assertNull(dao.findByIdInCompany(WithCompany.class, SESSION, ID),
                "debería ser ajeno: " + idempresa);
    }

    private void assertCompanyError(String sessionId) {
        assertThrows(CompanyError.class,
                () -> dao.findByIdInCompany(WithCompany.class, sessionId, ID));
        assertTrue(reads.isEmpty(), "no debe leer la base");
    }

    /** Abre la sesión en la empresa indicada, como {@code Sessions}. */
    private void login(IAppCompany company) {
        session = new UserSession();
        session.setUser(new AppUser());
        session.setPersistenceUnit("PU1");
        session.setCompany(company);
        session.setIdCompany(company == null ? null : company.getIdcompany());
    }

    private static IAppCompany company(Long idcompany, Long mask, IAppCompany... grouped) {
        AppCompany company = new AppCompany();
        company.setIdcompany(idcompany);
        company.setIdcompanymask(mask);
        company.setCompanyList(List.of(grouped));
        return company;
    }

    /**
     * A diferencia de {@code Sessions.getDBLinkInfo}, entrega también la sesión
     * sin usuario: así se prueba que el método la rechaza por su cuenta.
     */
    private IDBLinkInfo linkInfo(String sessionId) {
        DBLinkInfo info = new DBLinkInfo();
        if (SESSION.equals(sessionId)) {
            info.setUserSession(session);
        }
        return info;
    }

    private void set(String name, Object value) throws Exception {
        Field field = AbstractDAO.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(dao, value);
    }

    private static <T> T stub(Class<T> type, BiFunction<String, Object[], Object> answer) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) -> answer.apply(method.getName(), args)));
    }

    /** Servicio sin contenedor, sobre el DAO del test. */
    static class Service extends AbstractDataService {

        Service(AbstractDAO realDao) {
            dao = realDao;
        }
    }

    /** La forma común: el atributo {@code idempresa}. */
    public static class WithCompany extends DataRow {

        @Id
        private Long id = ID;
        private Long idempresa;
        private Long idperiodo;

        WithCompany(Long idempresa) {
            this.idempresa = idempresa;
        }
    }

    /** La empresa declarada con el tipo primitivo. */
    public static class WithPrimitiveCompany extends DataRow {

        @Id
        private Long id = ID;
        private long idempresa;

        WithPrimitiveCompany(long idempresa) {
            this.idempresa = idempresa;
        }
    }

    /** La empresa declarada con otro tipo numérico. */
    public static class WithIntegerCompany extends DataRow {

        @Id
        private Long id = ID;
        private Integer idempresa;

        WithIntegerCompany(Integer idempresa) {
            this.idempresa = idempresa;
        }
    }

    /** La empresa a dos asociaciones de distancia, como un lote. */
    @DBFilter(fieldKey = "idempresa", fieldName = "block.fraction.idempresa")
    public static class Lot extends DataRow {

        @Id
        private Long id = ID;
        private Block block;

        Lot(Block block) {
            this.block = block;
        }
    }

    /** Tramo intermedio del camino. */
    public static class Block extends DataRow {

        @Id
        private Long id = 1L;
        private WithCompany fraction;

        Block(WithCompany fraction) {
            this.fraction = fraction;
        }
    }

    /** No declara su empresa de ninguna forma. */
    public static class WithoutCompany extends DataRow {

        @Id
        private Long id = ID;
    }

    /** La anotación existe, pero no habla de la empresa. */
    @DBFilter(fieldKey = "idperiodo", fieldName = "idperiodo")
    public static class WithOtherFilter extends DataRow {

        @Id
        private Long id = ID;
        private Long idperiodo;
    }

    /** La anotación habla de la empresa, pero no dice dónde está. */
    @DBFilter(fieldKey = "idempresa")
    public static class WithEmptyFilter extends DataRow {

        @Id
        private Long id = ID;
    }
}
