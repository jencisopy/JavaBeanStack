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

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import java.io.Serializable;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.javabeanstack.data.DataRow;
import org.javabeanstack.data.IDataRow;
import org.javabeanstack.data.IGenericDAO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Pruebas de {@code getDataRows} con {@code fetchAssociations} (SIFBAN I4-05,
 * DA20): la página en dos pasos, sin servidor. El DAO es un proxy que registra
 * las sentencias y devuelve datos fijos; la sentencia de selección es fija.
 */
public class AbstractDataServiceFetchAssociationsTest {

    /** Hija del lado dueño, para la asociación a uno; sigue la cadena hasta {@link Greatest}. */
    public static class Child extends DataRow {
        @Id
        private Long idchild;
        @ManyToOne
        private Grand grand;
        @OneToMany(mappedBy = "child")
        private List<Grand> grands;
        private String code;
    }

    /** Segundo tramo. */
    public static class Grand extends DataRow {
        @Id
        private Long idgrand;
        @ManyToOne
        private Great great;
    }

    /** Tercer tramo. */
    public static class Great extends DataRow {
        @Id
        private Long idgreat;
        @OneToOne
        private Greatest greatest;
    }

    /** Cuarto tramo: pasa el tope de profundidad. */
    public static class Greatest extends DataRow {
        @Id
        private Long idgreatest;
    }

    /** Raíz con 13 asociaciones a uno, para el tope de 24 join. */
    public static class Wide extends DataRow {
        @Id
        private Long idwide;
        @ManyToOne private Child c1;
        @ManyToOne private Child c2;
        @ManyToOne private Child c3;
        @ManyToOne private Child c4;
        @ManyToOne private Child c5;
        @ManyToOne private Child c6;
        @ManyToOne private Child c7;
        @ManyToOne private Child c8;
        @ManyToOne private Child c9;
        @ManyToOne private Child c10;
        @ManyToOne private Child c11;
        @ManyToOne private Child c12;
        @ManyToOne private Child c13;
    }

    /** Raíz con clave simple, dos asociaciones a uno, una colección y un campo común. */
    public static class Root extends DataRow {
        @Id
        private Long idroot;
        @OneToOne(mappedBy = "root")
        private Child inverse;
        @ManyToOne
        private Child owner;
        @OneToMany(mappedBy = "root")
        private List<Child> children;
        private String name;

        Root() {
        }

        Root(Long idroot) {
            this.idroot = idroot;
        }
    }

    /** Superclase con la clave y una asociación a uno heredada. */
    public static class BaseRoot extends DataRow {
        @Id
        private Long idderived;
        @ManyToOne
        private Child baseOwner;
    }

    /** Raíz que hereda la clave y la asociación. */
    public static class DerivedRoot extends BaseRoot {
        @ManyToOne
        private Child own;
    }

    /** Clave incrustada. */
    public static class EmbeddedKey implements Serializable {
        private Long a;
        private Long b;
    }

    /** Raíz con clave compuesta: no se trae en dos pasos. */
    public static class CompositeRoot extends DataRow {
        @EmbeddedId
        private EmbeddedKey id;
        @ManyToOne
        private Child owner;
    }

    /** Servicio de prueba: sentencia fija y el camino de siempre registrado. */
    static class Service extends AbstractDataService {
        final List<String> queries = new ArrayList<>();
        final List<Object[]> pages = new ArrayList<>();
        String selectCmd = "select o from Root o  where name = :name order by name, o.idroot";
        int classicCalls;
        List<Long> keys = List.of();
        List<Root> rows = List.of();

        Service() {
            dao = (IGenericDAO) Proxy.newProxyInstance(getClass().getClassLoader(),
                    new Class<?>[]{IGenericDAO.class}, (proxy, method, args) -> {
                        if ("findListObjsByQuery".equals(method.getName()) && args.length == 5) {
                            queries.add((String) args[1]);
                            pages.add(new Object[]{args[3], args[4]});
                            return new ArrayList<>(keys);
                        }
                        if ("findListByQuery".equals(method.getName()) && args.length == 3) {
                            queries.add((String) args[1]);
                            @SuppressWarnings("unchecked")
                            Map<String, Object> params = (Map<String, Object>) args[2];
                            assertEquals(keys, params.get("jbsFetchKeys"));
                            return new ArrayList<>(rows);
                        }
                        throw new UnsupportedOperationException(method.getName());
                    });
        }

        @Override
        public <T extends IDataRow> String getSelectCmd(String sessionId, Class<T> type, String order, String filter) {
            return selectCmd;
        }

        @Override
        public <T extends IDataRow> List<T> getDataRows(String sessionId, Class<T> type, String order, String filter,
                Map<String, Object> params, int firstRow, int maxRows) throws Exception {
            classicCalls++;
            return new ArrayList<>();
        }
    }

    private static List<Long> ids(List<Root> rows) {
        List<Long> ids = new ArrayList<>();
        for (Root row : rows) {
            ids.add(row.idroot);
        }
        return ids;
    }

    @Test
    public void sinAsociacionesEsElCaminoDeSiempre() throws Exception {
        Service srv = new Service();
        srv.getDataRows("s", Root.class, "name", "name = :name", new HashMap<>(), 0, 20, null);
        srv.getDataRows("s", Root.class, "name", "name = :name", new HashMap<>(), 0, 20, List.of());
        assertEquals(2, srv.classicCalls);
        assertTrue(srv.queries.isEmpty());
    }

    @Test
    public void laInterfazPorOmisionDelegaEnLaDeSieteParametros() throws Exception {
        List<String> calls = new ArrayList<>();
        IDataService ds = (IDataService) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{IDataService.class}, (proxy, method, args) -> {
                    if (method.isDefault()) {
                        return java.lang.reflect.InvocationHandler.invokeDefault(proxy, method, args);
                    }
                    calls.add(method.getName() + "/" + args.length);
                    return new ArrayList<>();
                });
        ds.getDataRows("s", Root.class, "", "", null, 0, 20, List.of("owner"));
        assertEquals(List.of("getDataRows/7"), calls);
    }

    @Test
    public void ignoraConUnAvisoLoQueNoEsUnaAsociacionAUno() throws Exception {
        // Atributo simple, colección, inexistente, ruta con punto y nulo: se ignoran y la página no falla.
        Service srv = new Service();
        List<String> malos = new ArrayList<>(List.of("name", "children", "noexiste", "owner.idchild"));
        malos.add(null);
        srv.getDataRows("s", Root.class, "", "", null, 0, 20, malos);
        assertEquals(1, srv.classicCalls, "sin ninguna válida, el camino de siempre");
        assertTrue(srv.queries.isEmpty());
        // Mezclados con una válida: se queda solo con la válida, sin repetir.
        srv.keys = List.of(1L);
        srv.rows = List.of(new Root(1L));
        srv.getDataRows("s", Root.class, "", "", null, 0, 20, List.of("children", "owner", "name", "owner"));
        assertEquals(1, srv.classicCalls);
        assertEquals("select o from Root o left join fetch o.owner jbs_f1 where o.idroot in :jbsFetchKeys", srv.queries.get(1));
    }

    @Test
    public void unaColeccionNoEsUnaAsociacionAUno() {
        assertEquals(List.of(), AbstractDataService.validFetchAssociations(Root.class, List.of("children")));
        assertEquals(List.of("inverse", "owner"),
                AbstractDataService.validFetchAssociations(Root.class, List.of("inverse", "children", "owner")));
    }

    @Test
    public void aceptaUnaAsociacionDeclaradaEnUnaSuperclase() throws Exception {
        assertEquals(List.of("baseOwner", "own"),
                AbstractDataService.validFetchAssociations(DerivedRoot.class, List.of("baseOwner", "own")));
        Service srv = new Service();
        srv.selectCmd = "select o from DerivedRoot o ";
        srv.keys = List.of(5L);
        srv.rows = List.of();
        srv.getDataRows("s", DerivedRoot.class, "", "", null, 0, 20, List.of("baseOwner"));
        assertEquals(List.of("select o.idderived from DerivedRoot o ",
                "select o from DerivedRoot o left join fetch o.baseOwner jbs_f1 where o.idderived in :jbsFetchKeys"),
                srv.queries);
    }

    @Test
    public void dosPasosConElOrdenDelPrimero() throws Exception {
        Service srv = new Service();
        srv.keys = List.of(30L, 10L, 20L, 10L);
        // El segundo paso devuelve en otro orden y sin duplicados.
        srv.rows = List.of(new Root(10L), new Root(20L), new Root(30L));
        Map<String, Object> params = new HashMap<>();
        params.put("name", "x");
        List<Root> page = srv.getDataRows("s", Root.class, "name", "name = :name", params, 40, 20,
                List.of("inverse", "owner"));
        assertEquals(List.of(30L, 10L, 20L, 10L), ids(page));
        assertEquals(0, srv.classicCalls);
        assertEquals(List.of(
                "select o.idroot from Root o  where name = :name order by name, o.idroot",
                "select o from Root o left join fetch o.inverse jbs_f1 left join fetch o.owner jbs_f2 where o.idroot in :jbsFetchKeys"),
                srv.queries);
        assertArrayEquals(new Object[]{40, 20}, srv.pages.get(0));
    }

    @Test
    public void unaClaveQueYaNoEstaSeOmite() throws Exception {
        Service srv = new Service();
        srv.keys = List.of(1L, 2L);
        srv.rows = List.of(new Root(2L));
        List<Root> page = srv.getDataRows("s", Root.class, "", "", null, 0, 20, List.of("owner"));
        assertEquals(List.of(2L), ids(page));
    }

    @Test
    public void paginaVaciaNoHaceElSegundoPaso() throws Exception {
        Service srv = new Service();
        List<Root> page = srv.getDataRows("s", Root.class, "", "", null, 0, 20, List.of("owner"));
        assertTrue(page.isEmpty());
        assertEquals(1, srv.queries.size());
    }

    @Test
    public void vuelveAlCaminoDeSiempreFueraDeLosLimites() throws Exception {
        Service srv = new Service();
        srv.getDataRows("s", Root.class, "", "", null, 0, 0, List.of("owner"));
        srv.getDataRows("s", Root.class, "", "", null, 0, -1, List.of("owner"));
        srv.getDataRows("s", Root.class, "", "", null, 0, 1001, List.of("owner"));
        srv.getDataRows("s", CompositeRoot.class, "", "", null, 0, 20, List.of("owner"));
        srv.selectCmd = "select o, function('f', o.idroot) from Root o ";
        srv.getDataRows("s", Root.class, "", "", null, 0, 20, List.of("owner"));
        assertEquals(5, srv.classicCalls);
        assertTrue(srv.queries.isEmpty());
        // El límite es inclusivo.
        srv.selectCmd = "select o from Root o ";
        srv.getDataRows("s", Root.class, "", "", null, 0, 1000, List.of("owner"));
        assertEquals(5, srv.classicCalls);
        assertEquals(1, srv.queries.size());
    }

    @Test
    public void rutaConPuntoYPrefijoCompartidoSinDuplicarElJoin() {
        List<String> rutas = AbstractDataService.validFetchAssociations(Root.class,
                List.of("owner.grand", "owner.grand.great", "owner", "inverse.grand", "owner.grand"));
        assertEquals(List.of("owner.grand", "owner.grand.great", "owner", "inverse.grand"), rutas);
        assertEquals(" left join fetch o.owner jbs_f1 left join fetch jbs_f1.grand jbs_f2"
                + " left join fetch jbs_f2.great jbs_f3 left join fetch o.inverse jbs_f4 left join fetch jbs_f4.grand jbs_f5",
                AbstractDataService.fetchJoins(rutas));
    }

    @Test
    public void unTramoInvalidoIgnoraLaRutaEntera() {
        assertEquals(List.of("owner"), AbstractDataService.validFetchAssociations(Root.class,
                List.of("owner.code", "owner.nope", "owner..grand", "owner.grand.", ".owner", " ", "owner")));
    }

    @Test
    public void unaColeccionIntermediaOFinalIgnoraLaRuta() {
        assertEquals(List.of(), AbstractDataService.validFetchAssociations(Root.class,
                List.of("children.grand", "owner.grands", "owner.grands.great")));
    }

    @Test
    public void profundidadCuatroSeIgnoraYTresNo() {
        assertEquals(List.of("owner.grand.great"), AbstractDataService.validFetchAssociations(Root.class,
                List.of("owner.grand.great.greatest", "owner.grand.great")));
        assertEquals(List.of("grand.great.greatest"), AbstractDataService.validFetchAssociations(Child.class,
                List.of("grand.great.greatest")), "los tres tramos a uno, también el @OneToOne del último");
    }

    @Test
    public void masDeVeinticuatroJoinIgnoraLaRutaQueSePasa() {
        List<String> pedidas = new ArrayList<>();
        for (int i = 1; i <= 13; i++) {
            pedidas.add("c" + i + ".grand");
        }
        pedidas.add("c1");          // sin prefijos nuevos: entra aunque el total ya está en 24
        pedidas.add("c13");         // un prefijo nuevo: se pasaría de 24
        List<String> rutas = AbstractDataService.validFetchAssociations(Wide.class, pedidas);
        assertEquals(13, rutas.size(), rutas.toString());
        assertFalse(rutas.contains("c13.grand"));
        assertFalse(rutas.contains("c13"));
        assertTrue(rutas.contains("c12.grand") && rutas.contains("c1"));
        assertEquals(24, AbstractDataService.fetchJoins(rutas).split(" left join fetch ").length - 1);
    }

    @Test
    public void filasIgualAClavesSinDuplicadosNiAjenas() throws Exception {
        Service srv = new Service();
        srv.keys = List.of(1L, 2L);
        // El segundo paso devuelve duplicados y una fila ajena a la lista: no pasan.
        srv.rows = List.of(new Root(2L), new Root(1L), new Root(2L), new Root(99L));
        List<Root> page = srv.getDataRows("s", Root.class, "", "", null, 0, 20, List.of("owner.grand"));
        assertEquals(List.of(1L, 2L), ids(page));
        assertEquals("select o from Root o left join fetch o.owner jbs_f1 left join fetch jbs_f1.grand jbs_f2"
                + " where o.idroot in :jbsFetchKeys", srv.queries.get(1));
    }

    @Test
    public void elAvisoSaleUnaSolaVezPorTipoYRuta() {
        // Nombre de ruta propio de esta prueba, para no depender del orden de las otras.
        assertTrue(AbstractDataService.warnFetchIgnored(Root.class, "aviso.unico", "motivo"));
        assertFalse(AbstractDataService.warnFetchIgnored(Root.class, "aviso.unico", "motivo"), "la segunda página no repite el WARN");
        assertTrue(AbstractDataService.warnFetchIgnored(Wide.class, "aviso.unico", "motivo"), "otro tipo, otro aviso");
        assertTrue(AbstractDataService.warnFetchIgnored(Root.class, "aviso.otro", "motivo"), "otra ruta, otro aviso");
    }

    @Test
    public void unErrorDelSegundoPasoSePropagaSinVolverAlCaminoDeSiempre() {
        Service srv = new Service() {
            {
                IGenericDAO base = dao;
                dao = (IGenericDAO) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{IGenericDAO.class},
                        (proxy, method, args) -> {
                            if ("findListByQuery".equals(method.getName())) {
                                throw new IllegalStateException("falla del paso 2");
                            }
                            return method.invoke(base, args);
                        });
            }
        };
        srv.keys = List.of(1L);
        Exception e = assertThrows(Exception.class,
                () -> srv.getDataRows("s", Root.class, "", "", null, 0, 20, List.of("owner")));
        assertTrue(String.valueOf(e.getMessage()).contains("falla del paso 2")
                || (e.getCause() != null && String.valueOf(e.getCause().getMessage()).contains("falla del paso 2")), e.toString());
        assertEquals(0, srv.classicCalls, "no se reintenta por el camino de siempre");
    }

    @Test
    public void claveSimple() {
        assertEquals("idroot", AbstractDataService.simpleKeyField(Root.class).getName());
        assertNull(AbstractDataService.simpleKeyField(CompositeRoot.class));
    }
}
