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
package org.javabeanstack.sifen.internal.calc;

import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Stream;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.CasosFase12;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.w3c.dom.Document;
import org.xml.sax.InputSource;

/**
 * Apoyo de los tests de {@code internal.calc} (plan JBSSIF, §7.2.2): las fuentes de la caracterización y las
 * referencias fijadas antes del paso.
 *
 * <p>Las fuentes son las mismas 136 de {@code CaracterizacionTest.fuentes()} (que es de paquete y no se puede usar
 * desde acá): el catálogo por objeto, si tiene constructor, y leído de su XML de entrada; la Fase 12 por objeto y
 * leída de {@code casos/fase12}. {@link #cdcDeLaLineaBase()} lee el CDC de cada una de
 * {@code caracterizacion/sign.tsv}, la foto fijada en §7.2.1, antes de que el cálculo pasara a {@code calc}.</p>
 */
final class CalcFixtures {

    private CalcFixtures() {
    }

    /** Un DE de la foto: clave y fábrica de instancias nuevas. */
    record Source(String key, Supplier<DocumentoElectronico> create) {
    }

    /** Las 136 fuentes de {@code sign} y {@code calculados}, con las claves de la foto. */
    static List<Source> sources() {
        List<Source> l = new ArrayList<>();
        for (CasosDePrueba.Caso c : CasosDePrueba.documentos()) {
            if (c.tieneConstructor()) {
                l.add(new Source(c.getId() + "/obj", c::construir));
            }
            l.add(new Source(c.getId() + "/xml", () -> {
                try {
                    return c.leer(FixturesSifen.entrada(c));
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }));
        }
        for (CasosFase12.Caso c : CasosFase12.documentos()) {
            l.add(new Source(c.id() + "/obj", c::construir));
            l.add(new Source(c.id() + "/xml", () -> {
                try {
                    return new DocumentoElectronico(FixturesSifen.recurso("casos/fase12/" + c.archivo() + ".xml"));
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            }));
        }
        return l;
    }

    /**
     * CDC de cada fuente en la foto {@code sign} de la línea base ({@code <huella> <CDC> ref=… …}); {@code null} si la
     * fuente daba error.
     */
    static Map<String, String> cdcDeLaLineaBase() throws Exception {
        Map<String, String> m = new LinkedHashMap<>();
        for (String linea : FixturesSifen.recurso("caracterizacion/sign.tsv").split("\n")) {
            if (linea.isBlank() || linea.startsWith("#")) {
                continue;
            }
            String[] kv = linea.split("\t", 2);
            String[] partes = kv[1].split(" ");
            m.put(kv[0], partes[0].equals("ERROR") ? null : partes[1]);
        }
        return m;
    }

    /** Un {@code rDE} firmado de los golden o los candidatos: clave y el XML del {@code rDE}. */
    record SignedRde(String key, String xml) {
    }

    /** Cada {@code rDE} de {@code golden/*.xml} y {@code golden/candidatos/*.xml} (los eventos no tienen). */
    static List<SignedRde> signedRdes() throws Exception {
        List<SignedRde> out = new ArrayList<>();
        for (String carpeta : List.of("golden", "golden/candidatos")) {
            for (String archivo : listar(carpeta)) {
                String xml = FixturesSifen.recurso(carpeta + "/" + archivo);
                for (int i = 0; ; i++) {
                    String rDE = org.javabeanstack.sifen.test.caracterizacion.Caracterizacion.elemento(xml, "rDE", i);
                    if (rDE == null) {
                        break;
                    }
                    out.add(new SignedRde(carpeta + "/" + archivo + "#" + (i + 1), rDE));
                }
            }
        }
        return out;
    }

    /** Archivos {@code .xml} de una carpeta de recursos, sin recursión y ordenados. */
    static List<String> listar(String carpeta) throws Exception {
        Path p = Paths.get(FixturesSifen.class.getClassLoader().getResource(carpeta).toURI());
        List<String> out = new ArrayList<>();
        try (Stream<Path> s = Files.list(p)) {
            s.filter(f -> Files.isRegularFile(f) && f.getFileName().toString().endsWith(".xml")).sorted()
                    .forEach(f -> out.add(f.getFileName().toString()));
        }
        return out;
    }

    /**
     * Un ítem sintético con {@code gValorItem} y {@code gValorRestaItem}. Los calculados que no tienen setter
     * ({@code dPorcDesIt}, {@code dTotOpeItem}, {@code dTotOpeGs}) se cargan con {@link #cargar}, por la lectura
     * pública ({@code setValueFromChildNode} con un nodo), no por reflexión sobre los campos: es el valor que tendría el
     * modelo leído de un XML o generado antes, y que el armado conserva cuando no lo recalcula. Así la carga no depende
     * de dónde guarda el modelo esos valores, que el paso (c0) de §7.2.3 cambia (I7-51).
     */
    static org.javabeanstack.sifen.core.fields.request.de.TgCamItem item(java.math.BigDecimal precio,
            java.math.BigDecimal cantidad, java.math.BigDecimal tiCamIt, java.math.BigDecimal desc,
            java.math.BigDecimal descGlo, java.math.BigDecimal ant, java.math.BigDecimal antGlo,
            java.math.BigDecimal porcDesItPrevio, java.math.BigDecimal totOpeItemPrevio, java.math.BigDecimal totOpeGsPrevio) {
        org.javabeanstack.sifen.core.fields.request.de.TgCamItem item = new org.javabeanstack.sifen.core.fields.request.de.TgCamItem();
        item.setdCantProSer(cantidad);
        org.javabeanstack.sifen.core.fields.request.de.TgValorItem v = new org.javabeanstack.sifen.core.fields.request.de.TgValorItem();
        v.setdPUniProSer(precio);
        v.setdTiCamIt(tiCamIt);
        org.javabeanstack.sifen.core.fields.request.de.TgValorRestaItem r = new org.javabeanstack.sifen.core.fields.request.de.TgValorRestaItem();
        r.setdDescItem(desc);
        r.setdDescGloItem(descGlo);
        r.setdAntPreUniIt(ant);
        r.setdAntGloPreUniIt(antGlo);
        cargar(r, "dPorcDesIt", porcDesItPrevio);
        cargar(r, "dTotOpeItem", totOpeItemPrevio);
        cargar(r, "dTotOpeGs", totOpeGsPrevio);
        v.setgValorRestaItem(r);
        item.setgValorItem(v);
        return item;
    }

    /** El IVA sintético de un ítem, con los calculados ya cargados (como los dejaría un armado anterior). */
    static org.javabeanstack.sifen.core.fields.request.de.TgCamIVA iva(org.javabeanstack.sifen.core.types.TiAfecIVA afec,
            java.math.BigDecimal prop, java.math.BigDecimal tasa, java.math.BigDecimal basGrav, java.math.BigDecimal liq,
            java.math.BigDecimal basExe) {
        org.javabeanstack.sifen.core.fields.request.de.TgCamIVA g = new org.javabeanstack.sifen.core.fields.request.de.TgCamIVA();
        g.setiAfecIVA(afec);
        g.setdPropIVA(prop);
        g.setdTasaIVA(tasa);
        g.setdBasGravIVA(basGrav);
        g.setdLiqIVAItem(liq);
        g.setdBasExe(basExe);
        return g;
    }

    /**
     * Carga un calculado de {@code gValorRestaItem} como lo carga la lectura de un XML: un elemento con ese nombre local,
     * en el espacio de nombres de SIFEN, con el texto de {@link java.math.BigDecimal#toString()} (vuelve al mismo valor y
     * a la misma escala, también negativa), pasado a {@code setValueFromChildNode}. Con {@code null} no hace nada: los
     * tres calculados arrancan en {@code null} en un {@code TgValorRestaItem} nuevo, y la lectura no puede cargar un nulo.
     * Después comprueba por el getter que quedó el mismo valor.
     */
    static void cargar(org.javabeanstack.sifen.core.fields.request.de.TgValorRestaItem r, String nombre,
            java.math.BigDecimal valor) {
        if (valor == null) {
            return;
        }
        try {
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setNamespaceAware(true);
            Document d = f.newDocumentBuilder().newDocument();
            org.w3c.dom.Element e = d.createElementNS(org.javabeanstack.sifen.internal.Constants.SIFEN_NS_URI, nombre);
            e.setTextContent(valor.toString());
            r.setValueFromChildNode(e);
        } catch (Exception e) {
            throw new IllegalStateException(nombre, e);
        }
        java.math.BigDecimal leido = switch (nombre) {
            case "dPorcDesIt" -> r.getdPorcDesIt();
            case "dTotOpeItem" -> r.getdTotOpeItem();
            case "dTotOpeGs" -> r.getdTotOpeGs();
            default -> throw new IllegalArgumentException(nombre);
        };
        if (!valor.equals(leido)) {   // equals compara también la escala
            throw new IllegalStateException(nombre + ": se cargó " + valor + " y el getter da " + leido);
        }
    }

    /** Carga un campo privado de un objeto del modelo (solo para preparar el caso). */
    static void set(Object o, String campo, Object valor) {
        try {
            java.lang.reflect.Field f = o.getClass().getDeclaredField(campo);
            f.setAccessible(true);
            f.set(o, valor);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(campo, e);
        }
    }

    /** Parseo DOM con espacios de nombres y sin DTD ni entidades externas. */
    static Document parse(String xml) throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(true);
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        f.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        f.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
        f.setExpandEntityReferences(false);
        DocumentBuilder b = f.newDocumentBuilder();
        return b.parse(new InputSource(new StringReader(xml)));
    }

    /** Texto del primer elemento con ese nombre local, o {@code null}. */
    static String text(Document d, String localName) {
        org.w3c.dom.NodeList n = d.getElementsByTagNameNS("*", localName);
        return n.getLength() == 0 ? null : n.item(0).getTextContent();
    }
}
