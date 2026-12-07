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
package org.javabeanstack.sifen.test.entrada;

import java.io.IOException;
import java.lang.reflect.Method;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;

/**
 * Cada valor por omisión, regla de estructura y normalización tiene su caso (plan JBSENT, §5.6, CA5-07, RF9, RF11):
 * la cuenta de casos es igual a la de elementos de las tres listas cerradas del diseño.
 *
 * <p>Los casos son tests que ya existían o que se escribieron en esta fase, marcados con {@link CasoDeLista}; este test
 * recorre las clases de test compiladas y exige <b>exactamente uno</b> por elemento. Cuenta calculada:
 * {@value #VALORES_POR_OMISION} filas de «Valores por omisión» + {@value #REGLAS_DE_ESTRUCTURA} reglas S +
 * {@value #NORMALIZACIONES} normalizaciones N = <b>36</b> casos. La unidad de «Valores por omisión» es la fila de la
 * tabla del diseño (la de los DV cubre los cinco DV en un caso).</p>
 */
public class ListasCerradasEntradaTest {
    /** Filas de la tabla «Valores por omisión» del diseño. */
    public static final int VALORES_POR_OMISION = 15;
    /** Reglas de estructura del conversor (S1 a S15). */
    public static final int REGLAS_DE_ESTRUCTURA = 15;
    /** Normalizaciones de {@code build()} (N1 a N6, D12). */
    public static final int NORMALIZACIONES = 6;

    /** Los elementos de las tres listas, con lo que dice el diseño de cada uno. */
    public static final Map<String, String> ELEMENTOS;

    static {
        Map<String, String> m = new LinkedHashMap<>();
        m.put("V01", "dDVEmi, dDVRec, dDVTrans, dDVProTar, dDVAg: el DV calculado sobre el RUC");
        m.put("V02", "cPaisRec: PRY en el contribuyente");
        m.put("V03", "cUniMed: UNI");
        m.put("V04", "dDescItem, dDescGloItem: 0 si el ítem tiene precio unitario");
        m.put("V05", "dPropIVA: 100 con iAfecIVA 1 y sin proporción");
        m.put("V06", "dTipIdenVeh: 2 con matrícula; si no, 1 con identificación");
        m.put("V07", "dSisFact: 1");
        m.put("V08", "iTipEmi: NORMAL");
        m.put("V09", "iTImp: IVA (en la remisión, null)");
        m.put("V10", "Redondeo: true (en la remisión, null)");
        m.put("V11", "dCodSeg: uno al azar de 9 dígitos");
        m.put("V12", "cMoneTiPag: la moneda de la operación");
        m.put("V13", "cMoneCuo: la moneda de la operación");
        m.put("V14", "dCuotas: el tamaño de la lista final de cuotas");
        m.put("V15", "cRelMerc, dCanQuiMer, dPorQuiMer: 1, 0 y 0 en la remisión sin ninguno de los tres");
        m.put("S1", "Siempre gOpeDE, gTimb, gDatGralOpe y gDtipDE con la lista de ítems");
        m.put("S2", "El grupo propio del tipo de documento, aunque no tenga datos");
        m.put("S3", "gOpeCom salvo en la remisión; en la remisión, solo si se cargó alguno de sus datos");
        m.put("S4", "gTotSub salvo en la remisión; en la remisión, solo con comisión o redondeo");
        m.put("S5", "gCamCond solo con contado, contadoEfectivo o credito, en cualquier tipo");
        m.put("S6", "gPagCred solo con credito; gPaConEIni, lista vacía si no hay");
        m.put("S7", "gValorItem y gValorRestaItem solo con precio; gCamIVA solo con afectación, tasa o proporción");
        m.put("S8", "gEmis y gDatRec solo si se cargaron; gActEco, lista vacía si no hay");
        m.put("S9", "gTransp solo con transporte; gCamSal y gCamTrans si se cargaron; las listas con lo cargado");
        m.put("S10", "gCamAE con los datos del vendedor; sin vendedor, vacío");
        m.put("S11", "gCamDEAsoc, lista con lo cargado; vacía si no hay");
        m.put("S12", "dCondTiCam: 1 con tipoCambio, 2 con tipoCambioPorItem; sin ninguno, sin cargar");
        m.put("S13", "Un dato que no corresponde al tipo de documento se carga igual");
        m.put("S14", "El orden de los setters no importa; el de las listas es el de carga");
        m.put("S15", "El conversor copia cada getter que no es null, también los valores por omisión");
        m.put("N1", "Ceros a la izquierda");
        m.put("N2", "Códigos primitivos");
        m.put("N3", "Fechas con hora en la hora de Asunción, sin fracciones de segundo");
        m.put("N4", "Textos: trim(); vacío es no cargado");
        m.put("N5", "Importes: atajos String y long");
        m.put("N6", "GTIN como texto");
        ELEMENTOS = java.util.Collections.unmodifiableMap(m);
    }

    /** Los métodos de test marcados con {@link CasoDeLista}, por elemento. */
    static Map<String, List<String>> casos() throws IOException, URISyntaxException, ClassNotFoundException {
        Path raiz = Paths.get(ListasCerradasEntradaTest.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        Map<String, List<String>> m = new TreeMap<>();
        List<Path> clases;
        try (Stream<Path> s = Files.walk(raiz)) {
            clases = s.filter(p -> p.toString().endsWith(".class") && !p.getFileName().toString().contains("$")).toList();
        }
        ClassLoader cl = ListasCerradasEntradaTest.class.getClassLoader();
        for (Path p : clases) {
            String nombre = raiz.relativize(p).toString().replace('/', '.').replace('\\', '.');
            nombre = nombre.substring(0, nombre.length() - ".class".length());
            if (!nombre.startsWith("org.javabeanstack.sifen.")) {
                continue;
            }
            Class<?> c = Class.forName(nombre, false, cl);
            for (Method x : c.getDeclaredMethods()) {
                CasoDeLista a = x.getAnnotation(CasoDeLista.class);
                if (a != null) {
                    Assertions.assertTrue(x.isAnnotationPresent(Test.class) || x.isAnnotationPresent(ParameterizedTest.class),
                            c.getSimpleName() + "." + x.getName() + " está marcado y no es un test");
                    m.computeIfAbsent(a.value(), k -> new ArrayList<>()).add(c.getSimpleName() + "." + x.getName());
                }
            }
        }
        return m;
    }

    /** CA5-07: cuenta de casos = elementos de las tres listas (36), uno por elemento. */
    @Test
    public void hayUnCasoPorCadaElementoDeLasTresListas() throws Exception {
        Assertions.assertEquals(36, VALORES_POR_OMISION + REGLAS_DE_ESTRUCTURA + NORMALIZACIONES);
        Assertions.assertEquals(VALORES_POR_OMISION + REGLAS_DE_ESTRUCTURA + NORMALIZACIONES, ELEMENTOS.size());
        Map<String, List<String>> casos = casos();
        List<String> problemas = new ArrayList<>();
        for (String e : ELEMENTOS.keySet()) {
            List<String> l = casos.get(e);
            if (l == null) {
                problemas.add(e + ": sin caso (" + ELEMENTOS.get(e) + ")");
            } else if (l.size() > 1) {
                problemas.add(e + ": más de un caso " + l);
            }
        }
        for (String e : casos.keySet()) {
            if (!ELEMENTOS.containsKey(e)) {
                problemas.add(e + ": no es un elemento de las listas " + casos.get(e));
            }
        }
        Assertions.assertEquals(List.of(), problemas);
        int cuenta = casos.values().stream().mapToInt(List::size).sum();
        Assertions.assertEquals(ELEMENTOS.size(), cuenta, "cuenta de casos = elementos de las tres listas");
    }
}
