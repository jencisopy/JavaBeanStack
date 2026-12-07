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
package org.javabeanstack.sifen.test.golden;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.CasosFase12;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.javabeanstack.sifen.test.entrada.TablaCampoPorCampo;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Grafo contra grafo, de diagnóstico (plan JBSENT, §5.2, CA5-03; diseño, «Verificación»): el documento que devuelve
 * {@code toDocument} para cada uno de los 35 casos, <b>antes</b> del ajuste {@code Tg*} del caso, contra el de su caso
 * {@code Tg*} (el constructor por objeto; para DE-01, que no tiene, {@code Caso.leer(xml)}), getter por getter en los
 * setters que alimenta el conversor («Entrada» y «Estructura» de la tabla campo por campo).
 *
 * <p>Informa todas las diferencias con su ruta; las únicas que se admiten son las de {@link #ADMITIDAS}, cada una con
 * su motivo, y la regla general «lista nula ≡ lista vacía» (S6, S8, S9 y S11: el conversor crea la lista vacía donde el
 * caso {@code Tg*} la deja nula, y el armado no escribe nada en ninguno de los dos casos), que aplica
 * {@link TablaCampoPorCampo#aplanar}. Los {@code BigDecimal} se comparan con {@code equals}: la escala cuenta.</p>
 */
public class GrafoContraGrafoTest {
    private static ISifenClient cliente;

    /** Una diferencia admitida: el caso, la ruta (expresión regular) y por qué. */
    public record Admitida(String caso, String ruta, String motivo) {
        boolean cubre(String id, String r) {
            return caso.equals(id) && Pattern.matches(ruta, r);
        }
    }

    /** Las diferencias admitidas, cada una con su motivo. */
    public static final List<Admitida> ADMITIDAS = List.of(
            new Admitida("DE-01", "gDtipDE\\.gCamCond\\.gPaConEIni\\[\\d+\\]\\.dDesTiPag|gDtipDE\\.gCamFE\\.dDesIndPres",
                    "DE-01 no tiene constructor por objeto y su referencia es el XML releído: las descripciones que escribe "
                    + "la librería (del tipo de pago y del indicador de presencia) vuelven cargadas; la entrada no las carga y "
                    + "el armado escribe las mismas"),
            new Admitida("DE-01", "gDtipDE\\.gCamItem\\[\\d+\\]\\.gValorItem\\.gValorRestaItem\\.(dAntPreUniIt|dAntGloPreUniIt)",
                    "DE-01 releído del XML: los anticipos que el armado escribe en 0 vuelven como 0; la entrada sin anticipo "
                    + "los deja sin cargar y el armado escribe el mismo 0"),
            new Admitida("DE-01", "gTotSub\\.Redondeo",
                    "DE-01 releído del XML: el redondeo se deduce de dRedon (0 porque 143.000 ya es múltiplo de 50, I4-09) y "
                    + "vuelve en false; la entrada lleva el valor por omisión true, que con ese total da el mismo XML"),
            new Admitida("DE-23", "gDtipDE\\.gCamItem\\[\\d+\\]\\.(cRelMerc|dCanQuiMer|dPorQuiMer)",
                    "D42: el valor por omisión de la remisión pone la relevancia de la mercadería (1, 0 y 0); el golden no la "
                    + "lleva y el caso la vacía por Tg* (CasosDeEntradaNeutra.vaciarRelevancia)"));

    @BeforeAll
    public static void configurar() throws Exception {
        cliente = SifenClient.create(FixturesSifen.configuracion());
    }

    @AfterAll
    public static void cerrar() {
        if (cliente != null) {
            cliente.close();
        }
    }

    static Stream<CasosDeEntradaNeutra.Caso> casos() {
        return CasosDeEntradaNeutra.todos().stream();
    }

    /** Lo que se compara: los setters de «Entrada» y de «Estructura». */
    static Set<String> comparados() {
        Set<String> s = new LinkedHashSet<>(TablaCampoPorCampo.setters(TablaCampoPorCampo.CLASES).keySet());
        s.removeAll(TablaCampoPorCampo.CALCULADO);
        s.removeAll(TablaCampoPorCampo.EXCLUIDO);
        return s;
    }

    /**
     * El documento del caso {@code Tg*} de referencia.
     *
     * @param id el id del caso.
     * @return el documento, nuevo.
     * @throws Exception si no se puede leer.
     */
    static DocumentoElectronico referencia(String id) throws Exception {
        for (CasosDePrueba.Caso c : CasosDePrueba.documentos()) {
            if (c.getId().equals(id)) {
                return c.tieneConstructor() ? c.construir() : c.leer(FixturesSifen.entrada(c));
            }
        }
        for (CasosFase12.Caso c : CasosFase12.documentos()) {
            if (c.id().equals(id)) {
                return c.construir();
            }
        }
        throw new IllegalArgumentException("Sin caso Tg* para " + id);
    }

    /**
     * Las diferencias entre dos grafos, con su ruta, en los setters comparados.
     *
     * @param entrada el documento de la entrada.
     * @param tg el documento de referencia.
     * @return las rutas que difieren, con los dos valores.
     */
    static List<String> diferencias(DocumentoElectronico entrada, DocumentoElectronico tg) {
        Map<String, Object> a = TablaCampoPorCampo.aplanar(entrada, comparados());
        Map<String, Object> b = TablaCampoPorCampo.aplanar(tg, comparados());
        Set<String> rutas = new TreeSet<>(a.keySet());
        rutas.addAll(b.keySet());
        List<String> l = new ArrayList<>();
        for (String r : rutas) {
            if (!Objects.equals(a.get(r), b.get(r))) {
                l.add(r + ": entrada=" + a.get(r) + " tg=" + b.get(r));
            }
        }
        return l;
    }

    private static String ruta(String diferencia) {
        return diferencia.substring(0, diferencia.indexOf(':'));
    }

    /** CA5-03: sin diferencias fuera de la lista admitida. */
    @ParameterizedTest(name = "{0}: grafo de la entrada contra el caso Tg*")
    @MethodSource("casos")
    public void sinDiferenciasFueraDeLaListaAdmitida(CasosDeEntradaNeutra.Caso caso) throws Exception {
        DocumentoElectronico porEntrada = cliente.toDocument(caso.entrada().get().build());
        List<String> fuera = new ArrayList<>();
        for (String d : diferencias(porEntrada, referencia(caso.id()))) {
            String r = ruta(d);
            if (ADMITIDAS.stream().noneMatch(x -> x.cubre(caso.id(), r))) {
                fuera.add(d);
            }
        }
        Assertions.assertEquals(List.of(), fuera, caso.id() + ": diferencias fuera de la lista admitida");
    }

    /** Cada diferencia admitida aparece de verdad (la lista no tiene filas muertas) y lleva su motivo. */
    @Test
    public void cadaDiferenciaAdmitidaAparece() throws Exception {
        for (Admitida x : ADMITIDAS) {
            Assertions.assertFalse(x.motivo().isBlank());
            CasosDeEntradaNeutra.Caso caso = CasosDeEntradaNeutra.todos().stream().filter(c -> c.id().equals(x.caso())).findFirst()
                    .orElseThrow();
            List<String> d = diferencias(cliente.toDocument(caso.entrada().get().build()), referencia(caso.id()));
            Assertions.assertTrue(d.stream().anyMatch(s -> x.cubre(caso.id(), ruta(s))), x.caso() + " " + x.ruta() + ": no aparece");
        }
    }

    /** Negativo: el comparador ve un dato cambiado por {@code Tg*} y lo informa con su ruta. */
    @Test
    public void unDatoCambiadoSeInformaConSuRuta() throws Exception {
        DocumentoElectronico de = cliente.toDocument(CasosDeEntradaNeutra.golden().get(1).entrada().get().build());
        de.getgDtipDE().getgCamItemList().get(0).getgValorItem().setdPUniProSer(new java.math.BigDecimal("47790"));
        List<String> d = diferencias(de, referencia("DE-05"));
        Assertions.assertEquals(1, d.size(), d.toString());
        Assertions.assertTrue(d.get(0).startsWith("gDtipDE.gCamItem[0].gValorItem.dPUniProSer: entrada=47790 tg=47789"), d.get(0));
    }

    /** Negativo: la escala cuenta ({@code 47789} y {@code 47789.0} son distintos). */
    @Test
    public void laEscalaCuenta() throws Exception {
        DocumentoElectronico de = referencia("DE-05");
        de.getgDtipDE().getgCamItemList().get(0).getgValorItem().setdPUniProSer(new java.math.BigDecimal("47789.0"));
        List<String> d = diferencias(de, referencia("DE-05"));
        Assertions.assertEquals(List.of("gDtipDE.gCamItem[0].gValorItem.dPUniProSer: entrada=47789.0 tg=47789"), d);
    }
}
