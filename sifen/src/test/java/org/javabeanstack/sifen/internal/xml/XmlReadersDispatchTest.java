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
package org.javabeanstack.sifen.internal.xml;

import java.io.IOException;
import java.io.StringReader;
import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.de.TgCamAE;
import org.javabeanstack.sifen.core.fields.request.de.TgTotSub;
import org.javabeanstack.sifen.core.fields.response.TgResProc;
import org.javabeanstack.sifen.core.fields.response.ruc.TxContRuc;
import org.javabeanstack.sifen.internal.Constants;
import org.javabeanstack.sifen.internal.response.BaseResponse;
import org.javabeanstack.sifen.internal.response.SifenObjectBase;
import org.javabeanstack.sifen.internal.util.SifenUtil;
import org.javabeanstack.sifen.internal.xml.de.TgCamAEXml;
import org.javabeanstack.sifen.internal.xml.de.TgTotSubXml;
import org.javabeanstack.sifen.test.caracterizacion.Caracterizacion;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

/**
 * El despacho de la base a la tabla {@link XmlReaders} (plan JBSSIF, Fase 7, §7.2.4, I7-75; ADR
 * {@code Jbs_sifen_arquitectura.md}, «I7-75 — Despacho de la base y las 76 redefiniciones», «Para test-developer»).
 * Reemplaza lo que aseguraba el {@code abstract} de {@code SifenObjectBase.setValueFromChildNode}: ninguna clase del
 * modelo queda sin lectura.
 *
 * <p>Es la forma <b>estricta</b> (quinta excepción a la regla 4 del ADR, I7-75; secciones 29.5, 30.4 y 31.2 de
 * code-approver): toda clase concreta de {@code core.fields.request.*}, {@code core.fields.response.*},
 * {@code core.beans} y {@code core.beans.response} que hereda de la base tiene lector en {@code XmlReaders}, y el
 * conjunto de las que redefinen {@code setValueFromChildNode} como propia es <b>igual</b> a {@link #ADMITIDAS}
 * ({@code TgResProc} y {@code TxContRuc}, que conservan la redefinición sin {@code throws} por G5). Se compara por
 * igualdad de conjuntos, no por inclusión: una redefinición de más, o una admitida que deja de redefinir, hace fallar la
 * prueba con el nombre de la clase. El criterio está en un solo lugar, {@link #fallasEstrictas}, y lo usan la prueba
 * sobre las clases de {@code src/main} y el control negativo sobre clases sintéticas de esta prueba. Ni la cantidad de
 * clases ni la de filas de {@code XmlReaders} son aserción (I7-88): el censo solo se informa.</p>
 *
 * <p>{@code XmlReaders} no expone la tabla: una clase tiene lector si {@link XmlReaders#readChild} (llamado directo, no
 * por {@code setValueFromChildNode}, que una redefinición taparía) con un hijo que no reconoce no lanza
 * {@code JBS-INT-00}. Las clases salen de los {@code .class} de {@code src/main} (la raíz de
 * {@code SifenObjectBase}), solo de esos paquetes y sin entrar en carpetas de certificados.</p>
 */
public class XmlReadersDispatchTest {
    private static final String NS = Constants.SIFEN_NS_URI;
    private static final List<String> PAQUETES = List.of("org/javabeanstack/sifen/core/fields/request",
            "org/javabeanstack/sifen/core/fields/response", "org/javabeanstack/sifen/core/beans");
    /** Con {@code -Djbs.sifen.i7_75.salida=<archivo>} escribe el censo de las clases. */
    private static final String SALIDA = System.getProperty("jbs.sifen.i7_75.salida");
    /** Las 39 de L1, ya delegadas en el renglón 1: tienen lector y lo conservan. */
    private static final Set<String> L1 = Set.of("TgActEco", "TgCamAE", "TgCamCarg", "TgCamEnt", "TgCamEsp", "TgCamFE", "TgCamGen",
            "TgCamIVA", "TgCamNCDE", "TgCamNRE", "TgCamSal", "TgCamTrans", "TgCompPub", "TgCuotas", "TgEmis", "TgGrupAdi", "TgGrupEner",
            "TgGrupPolSeg", "TgGrupSeg", "TgGrupSup", "TgOblAfe", "TgOpeCom", "TgOpeDE", "TgPagCred", "TgRasMerc", "TgRespDE", "TgTotSub",
            "TgTransp", "TgValorItem", "TgValorRestaItem", "TgVehNuevo", "TgVehTras", "TrGeVeCan", "TrGeVeConf", "TrGeVeDescon",
            "TrGeVeDisconf", "TrGeVeNom", "TrGeVeNotRec", "TrGeVeTr");
    /**
     * Las únicas clases que pueden redefinir {@code setValueFromChildNode} (I7-75, forma estricta): conservan la
     * redefinición sin {@code throws}, que vigila G5, y delegan en la base. Se compara por igualdad de conjuntos.
     */
    private static final Set<String> ADMITIDAS = Set.of(TgResProc.class.getName(), TxContRuc.class.getName());

    @Test
    public void everyConcreteModelClassHasAReaderOrItsOwnOverride() throws Exception {
        List<Class<?>> clases = clasesDelModelo();
        Despacho d = evaluar(clases);
        for (Class<?> c : clases) {
            if (L1.contains(c.getSimpleName())) {
                Assertions.assertTrue(d.conLector.contains(c.getName()), c.getName() + ": las 39 de L1 tienen lector en XmlReaders");
                Assertions.assertFalse(d.redefinen.contains(c.getName()), c.getName() + ": las 39 de L1 ya no redefinen setValueFromChildNode");
            }
        }
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, String> e : d.censo.entrySet()) {
            out.add(e.getKey() + "\t" + e.getValue());
        }
        out.add("clases concretas que heredan de SifenObjectBase: " + clases.size() + "; con lector " + d.conLector.size()
                + "; con redefinición propia " + d.redefinen.size() + "; sin ninguna de las dos: " + d.sinNinguna.size());
        System.out.println("XmlReadersDispatchTest: " + out.get(out.size() - 1));
        if (SALIDA != null) {
            Files.write(Paths.get(SALIDA), out, StandardCharsets.UTF_8);
        }
        Assertions.assertTrue(clases.size() >= L1.size(), "se encontraron " + clases.size() + " clases");
        for (String c : L1) {
            Assertions.assertTrue(d.censo.keySet().stream().anyMatch(n -> n.endsWith("." + c)), "no se encontró " + c);
        }
        Assertions.assertEquals(List.of(), fallasEstrictas(d, ADMITIDAS),
                "forma estricta: toda clase concreta tiene lector y solo " + ADMITIDAS + " redefinen setValueFromChildNode");
    }

    /**
     * Control negativo de la forma estricta, sentido 1 (I7-75, sección 31.2): una redefinición de más hace fallar el
     * criterio y la falla nombra esa clase y ninguna otra. {@link RedefineDeMas} tiene lector (la fila de
     * {@code TgCamAE}), así que falla solo por el conjunto. Con el par admitido incompleto también falla: se compara por
     * igualdad, no por inclusión. El caso base, sin la clase de más, no falla: el criterio no falla siempre.
     */
    @Test
    public void strictCheckFailsOnAnOverrideOutsideTheAdmittedSetAndNamesIt() throws Exception {
        Assertions.assertEquals(List.of(), fallasEstrictas(evaluar(base()), ADMITIDAS), "caso base");

        List<Class<?>> conDeMas = new ArrayList<>(base());
        conDeMas.add(RedefineDeMas.class);
        Despacho d = evaluar(conDeMas);
        Assertions.assertTrue(d.conLector.contains(RedefineDeMas.class.getName()), "RedefineDeMas tiene lector: falla solo por el conjunto");
        List<String> f = fallasEstrictas(d, ADMITIDAS);
        Assertions.assertEquals(1, f.size(), () -> "una sola falla: " + f);
        Assertions.assertTrue(f.get(0).contains(RedefineDeMas.class.getName()), () -> "la falla nombra la clase: " + f);

        List<Class<?>> sinTxContRuc = List.of(TgCamAE.class, TgResProc.class);
        List<String> g = fallasEstrictas(evaluar(sinTxContRuc), ADMITIDAS);
        Assertions.assertEquals(1, g.size(), () -> "una sola falla: " + g);
        Assertions.assertTrue(g.get(0).contains(TxContRuc.class.getName()), () -> "igualdad de conjuntos, no inclusión: " + g);
    }

    /**
     * Control negativo de la forma estricta, sentido 2 (I7-75, sección 31.2): una clase sin lector hace fallar el
     * criterio y la falla nombra esa clase y ninguna otra. {@link SinLector} no redefine nada, así que falla solo por el
     * lector. {@link RedefineSinLector}, que la forma de convivencia aceptaba (redefinición propia sin lector), también
     * falla. El caso base no falla.
     */
    @Test
    public void strictCheckFailsOnAClassWithoutReaderAndNamesIt() throws Exception {
        Assertions.assertEquals(List.of(), fallasEstrictas(evaluar(base()), ADMITIDAS), "caso base");

        List<Class<?>> conSinLector = new ArrayList<>(base());
        conSinLector.add(SinLector.class);
        Despacho d = evaluar(conSinLector);
        Assertions.assertFalse(d.redefinen.contains(SinLector.class.getName()), "SinLector no redefine: falla solo por el lector");
        List<String> f = fallasEstrictas(d, ADMITIDAS);
        Assertions.assertEquals(1, f.size(), () -> "una sola falla: " + f);
        Assertions.assertTrue(f.get(0).contains(SinLector.class.getName()), () -> "la falla nombra la clase: " + f);

        List<Class<?>> conRedefineSinLector = new ArrayList<>(base());
        conRedefineSinLector.add(RedefineSinLector.class);
        List<String> g = fallasEstrictas(evaluar(conRedefineSinLector), ADMITIDAS);
        Assertions.assertFalse(g.isEmpty(), "la convivencia la aceptaba; la forma estricta no");
        for (String s : g) {
            Assertions.assertTrue(s.contains(RedefineSinLector.class.getName()), () -> "las fallas nombran la clase: " + g);
        }
    }

    /** Lista sintética base del control negativo: una clase de L1 y las dos admitidas. No da ninguna falla. */
    private static List<Class<?>> base() {
        return List.of(TgCamAE.class, TgResProc.class, TxContRuc.class);
    }

    /** Subclase de {@code TgCamAE} que redefine el método: tiene lector por la fila de {@code TgCamAE}. */
    private static final class RedefineDeMas extends TgCamAE {
        @Override
        public void setValueFromChildNode(Node value) throws SifenException {
            super.setValueFromChildNode(value);
        }
    }

    /** Subclase directa de la base, sin redefinición: no tiene lector. */
    private static final class SinLector extends SifenObjectBase {
    }

    /** Subclase directa de la base con redefinición propia y sin lector. */
    private static final class RedefineSinLector extends SifenObjectBase {
        @Override
        public void setValueFromChildNode(Node value) {
        }
    }

    /** Subclase con nombre de {@code TgTotSub} (de L1), como la que escribiría un cliente; no redefine nada. */
    private static final class TgTotSubConNombre extends TgTotSub {
        TgTotSubConNombre(Boolean redondeo) {
            super(redondeo);
        }
    }

    /** Una subclase de un grupo de L1 se lee como su clase de la librería: {@link TgTotSubConNombre} (de esta prueba). */
    @Test
    public void aSubclassOfTgTotSubIsReadAsTgTotSub() throws Exception {
        Node n = primero("golden/DE-01.xml", "gTotSub");
        TgTotSubConNombre porLaBase = new TgTotSubConNombre(true);
        TgTotSubConNombre directo = new TgTotSubConNombre(true);
        TgTotSub comoLaLibreria = new TgTotSub(true);
        int hijos = 0;
        for (Node h = n.getFirstChild(); h != null; h = h.getNextSibling()) {
            if (h.getNodeType() != Node.ELEMENT_NODE) {
                continue;
            }
            porLaBase.setValueFromChildNode(h);
            TgTotSubXml.readChild(directo, h);
            TgTotSubXml.readChild(comoLaLibreria, h);
            hijos++;
        }
        Assertions.assertTrue(hijos > 10, "gTotSub de DE-01 con sus hijos");
        Assertions.assertEquals(estado(directo), estado(porLaBase), "TgTotSubConNombre por la base = TgTotSubXml.readChild");
        Assertions.assertEquals(estado(comoLaLibreria), estado(porLaBase), "y lo mismo que un TgTotSub");
        Assertions.assertNotEquals(estado(new TgTotSubConNombre(true)), estado(porLaBase), "la lectura cargó algo");
    }

    /** Una subclase anónima de {@code TgCamAE} (de L1) se lee como {@code TgCamAE}. */
    @Test
    public void anAnonymousSubclassOfTgCamAEIsReadAsTgCamAE() throws Exception {
        Node n = primero("golden/DE-20.xml", "gCamAE");
        TgCamAE anonima = new TgCamAE() {
        };
        TgCamAE comoLaLibreria = new TgCamAE();
        int hijos = 0;
        for (Node h = n.getFirstChild(); h != null; h = h.getNextSibling()) {
            if (h.getNodeType() != Node.ELEMENT_NODE) {
                continue;
            }
            anonima.setValueFromChildNode(h);
            TgCamAEXml.readChild(comoLaLibreria, h);
            hijos++;
        }
        Assertions.assertTrue(hijos > 3, "gCamAE de DE-20 con sus hijos");
        Assertions.assertNotEquals(TgCamAE.class, anonima.getClass());
        Assertions.assertEquals(estado(comoLaLibreria), estado(anonima), "la anónima se lee como TgCamAE");
        Assertions.assertNotEquals(estado(new TgCamAE()), estado(anonima), "la lectura cargó algo");
    }

    /** Una clase sin lector (una subclase anónima de la base, y la base misma) da {@code JBS-INT-00} con su nombre. */
    @Test
    public void aClassWithoutReaderFailsWithJbsInt00AndItsName() throws Exception {
        Node h = hijoDesconocido();
        SifenObjectBase anonima = new SifenObjectBase() {
        };
        for (SifenObjectBase o : List.of(anonima, new SifenObjectBase())) {
            SifenException e = Assertions.assertThrows(SifenException.class, () -> o.setValueFromChildNode(h));
            Assertions.assertEquals("JBS-INT-00", e.getCode(), o.getClass().getName());
            Assertions.assertTrue(String.valueOf(e.getTechnicalDetail()).contains(o.getClass().getName())
                    || String.valueOf(e.getMessage()).contains(o.getClass().getName()), () -> "el error nombra la clase: " + e);
            SifenException d = Assertions.assertThrows(SifenException.class, () -> XmlReaders.readChild(o, h));
            Assertions.assertEquals("JBS-INT-00", d.getCode());
        }
        Assertions.assertTrue(anonima.getClass().isAnonymousClass());
    }

    /**
     * I7-88 (ADR, «I7-88 — {@code BaseResponse} en {@code XmlReaders}»), caso 1: una subclase anónima de
     * {@code BaseResponse} que no redefine el método carga {@code dCodRes} y {@code dMsgRes}, y con un hijo que no
     * conoce no hace nada y no lanza. Va por {@code setValueFromChildNode}, la llamada virtual: con el código de la
     * convivencia la atiende la redefinición de {@code BaseResponse}; después de delegar, la fila de {@code BaseResponse}
     * en la tabla (sin ella, {@code JBS-INT-00}).
     */
    @Test
    public void anAnonymousSubclassOfBaseResponseReadsTheCommonData() throws Exception {
        Document d = SifenUtil.newSecureDocumentBuilder().newDocument();
        BaseResponse anonima = new BaseResponse() {
        };
        Assertions.assertTrue(anonima.getClass().isAnonymousClass());
        Assertions.assertEquals(BaseResponse.class, anonima.getClass().getSuperclass());
        List<String> fresca = estado(new BaseResponse() {
        });
        anonima.setValueFromChildNode(hoja(d, "zzzDesconocido", "1"));
        Assertions.assertEquals(fresca, estado(anonima), "un hijo que no conoce no cambia nada");
        anonima.setValueFromChildNode(hoja(d, "dCodRes", "0260"));
        anonima.setValueFromChildNode(hoja(d, "dMsgRes", "Autorización del DE satisfactoria"));
        Assertions.assertEquals("0260", anonima.getdCodRes());
        Assertions.assertEquals("Autorización del DE satisfactoria", anonima.getdMsgRes());
        anonima.setValueFromChildNode(hoja(d, "zzzDesconocido", "2"));
        Assertions.assertEquals("0260", anonima.getdCodRes(), "el desconocido después tampoco cambia nada");
        Assertions.assertEquals("Autorización del DE satisfactoria", anonima.getdMsgRes());
    }

    /**
     * I7-88, caso 2: una subclase de {@code BaseResponse} que redefine el método, carga un dato propio y en la otra rama
     * llama a {@code super} carga su dato y además {@code dCodRes} y {@code dMsgRes}. Es la forma de
     * {@code RespuestaConsultaDE}. Después de delegar, el {@code super} llega a la base y la base a la fila de
     * {@code BaseResponse}.
     */
    @Test
    public void aSubclassOfBaseResponseThatCallsSuperReadsItsOwnAndTheCommonData() throws Exception {
        final class Propia extends BaseResponse {
            private String dPropio;

            @Override
            public void setValueFromChildNode(Node value) throws SifenException {
                if ("dPropio".equals(value.getLocalName())) {
                    dPropio = value.getTextContent();
                } else {
                    super.setValueFromChildNode(value);
                }
            }

            String propio() {
                return dPropio;
            }
        }
        Document d = SifenUtil.newSecureDocumentBuilder().newDocument();
        Propia p = new Propia();
        p.setValueFromChildNode(hoja(d, "dPropio", "x1"));
        p.setValueFromChildNode(hoja(d, "dCodRes", "0300"));
        p.setValueFromChildNode(hoja(d, "zzzDesconocido", "1"));
        p.setValueFromChildNode(hoja(d, "dMsgRes", "Lote recibido con éxito"));
        Assertions.assertEquals("x1", p.propio(), "su dato");
        Assertions.assertEquals("0300", p.getdCodRes(), "dCodRes, por super");
        Assertions.assertEquals("Lote recibido con éxito", p.getdMsgRes(), "dMsgRes, por super");
    }

    /**
     * Una subclase de {@code DocumentoElectronico} se lee como su clase de la librería, por la fila de
     * {@code DocumentoElectronico} en {@link XmlReaders} (plan JBSSIF, Fase 7, §7.2.4: el caso pendiente del encargo 2
     * del renglón 1, que esperaba a que la raíz delegara en el renglón 4; sección 30.4 de code-approver). Ni la clase de
     * la librería ni la subclase redefinen {@code setValueFromChildNode}: la llamada va a la base y la base, a la tabla.
     * Dos caminos, cada uno contra {@code DocumentoElectronico}:
     * <ul>
     * <li>hijo por hijo: la subclase por {@code setValueFromChildNode} contra {@code DEXml.readChild} directo;</li>
     * <li>el constructor con el XML, que es el uso de un cliente: {@code super(xml)} pasa por {@code leer},
     * {@code DEXml.read} y el despacho virtual.</li>
     * </ul>
     * {@code DE-01} trae {@code dCodSeg}, que se afirma: sin él, {@code TgOpeDE()} lo sortea (I7-80) y los estados
     * diferirían por azar.
     */
    @Test
    public void aSubclassOfDocumentoElectronicoIsReadAsDocumentoElectronicoThroughTheTable() throws Exception {
        Assertions.assertEquals(SifenObjectBase.class, DocumentoElectronico.class.getMethod("setValueFromChildNode", Node.class)
                .getDeclaringClass(), "DocumentoElectronico ya no redefine setValueFromChildNode");
        Assertions.assertEquals(SifenObjectBase.class, DESub.class.getMethod("setValueFromChildNode", Node.class).getDeclaringClass(),
                "la subclase tampoco");
        String xml = FixturesSifen.recurso("golden/DE-01.xml");

        // hijo por hijo, con los espacios entre elementos quitados como en DEXml.read
        Document doc = SifenUtil.newSecureDocumentBuilder().parse(new InputSource(new StringReader(xml.replaceAll(">[\\s\r\n]*<", "><"))));
        Node de = doc.getElementsByTagNameNS(NS, "DE").item(0);
        Assertions.assertNotNull(de, "DE-01 con DE");
        DESub porLaBase = new DESub();
        DocumentoElectronico anonima = new DocumentoElectronico() {
        };
        DocumentoElectronico comoLaLibreria = new DocumentoElectronico();
        int hijos = 0;
        for (Node h = de.getFirstChild(); h != null; h = h.getNextSibling()) {
            if (h.getNodeType() != Node.ELEMENT_NODE) {
                continue;
            }
            porLaBase.setValueFromChildNode(h);
            anonima.setValueFromChildNode(h);
            DEXml.readChild(comoLaLibreria, h);
            hijos++;
        }
        Assertions.assertTrue(hijos > 5, "DE de DE-01 con sus hijos: " + hijos);
        Assertions.assertEquals("000000001", comoLaLibreria.getgOpeDE().getdCodSeg(), "DE-01 trae dCodSeg (I7-80)");
        Assertions.assertTrue(anonima.getClass().isAnonymousClass());
        Assertions.assertEquals(estado(comoLaLibreria), estado(porLaBase), "la subclase, por la base = DEXml.readChild");
        Assertions.assertEquals(estado(comoLaLibreria), estado(anonima), "la anónima, por la base = DEXml.readChild");
        Assertions.assertNotEquals(estado(new DocumentoElectronico()), estado(porLaBase), "la lectura cargó algo");

        // el constructor con el XML
        DESub sub = new DESub(xml);
        DocumentoElectronico libreria = new DocumentoElectronico(xml);
        Assertions.assertNotEquals(DocumentoElectronico.class, sub.getClass());
        Assertions.assertEquals("000000001", libreria.getgOpeDE().getdCodSeg(), "DE-01 trae dCodSeg (I7-80)");
        Assertions.assertEquals(estado(libreria), estado(sub), "new DESub(xml) = new DocumentoElectronico(xml)");
        Assertions.assertNotNull(sub.getEnlaceQR(), "el dCarQR de DE-01 quedó como enlace del QR");
        Assertions.assertEquals(libreria.getEnlaceQR(), sub.getEnlaceQR());
    }

    /** Subclase con nombre de {@code DocumentoElectronico}, como la que escribiría un cliente; no redefine nada. */
    private static final class DESub extends DocumentoElectronico {
        DESub() {
        }

        DESub(String xml) throws SifenException {
            super(xml);
        }
    }

    // ------------------------------------------------------------------ apoyo

    /** Lo que se mide de una lista de clases: el censo, las que tienen lector y las que redefinen como propia. */
    private static final class Despacho {
        final Map<String, String> censo = new TreeMap<>();
        final Set<String> conLector = new TreeSet<>();
        final Set<String> redefinen = new TreeSet<>();
        /** Sin lector (con su línea del censo). */
        final List<String> sinLector = new ArrayList<>();
        /** Sin lector ni redefinición propia: el recuento que informa el censo. */
        final List<String> sinNinguna = new ArrayList<>();
    }

    /**
     * Mide cada clase igual que antes de la forma estricta: tiene lector si {@link XmlReaders#readChild}, llamado directo
     * con un hijo que no reconoce, no lanza {@code JBS-INT-00}; redefine como propia si {@code setValueFromChildNode} se
     * declara en la clase misma.
     */
    private static Despacho evaluar(List<Class<?>> clases) throws Exception {
        Despacho d = new Despacho();
        for (Class<?> c : clases) {
            Class<?> declara = c.getMethod("setValueFromChildNode", Node.class).getDeclaringClass();
            boolean propia = declara == c;
            boolean lector;
            Constructor<?> k;
            try {
                k = c.getDeclaredConstructor();
            } catch (NoSuchMethodException e) {
                k = null;
            }
            String nota;
            if (k == null) {
                lector = false;
                nota = "sin constructor vacío: no se puede probar el lector";
            } else {
                k.setAccessible(true);
                SifenObjectBase o = (SifenObjectBase) k.newInstance();
                String r = intentar(o);
                lector = r == null;
                nota = r == null ? "readChild no lanza JBS-INT-00" : r;
            }
            String linea = (lector ? "LECTOR" : "-") + "\t" + (propia ? "REDEFINE" : declara == SifenObjectBase.class ? "-"
                    : "hereda la redefinición de " + declara.getName()) + "\t" + nota;
            d.censo.put(c.getName(), linea);
            if (lector) {
                d.conLector.add(c.getName());
            } else {
                d.sinLector.add(c.getName() + " (" + linea + ")");
            }
            if (propia) {
                d.redefinen.add(c.getName());
            }
            if (!lector && !propia) {
                d.sinNinguna.add(c.getName());
            }
        }
        return d;
    }

    /**
     * El criterio de la forma estricta, en un solo lugar: una línea por cada clase sin lector, por cada redefinición
     * propia fuera de {@code admitidas} y por cada admitida que no redefine. Vacía si se cumple.
     */
    private static List<String> fallasEstrictas(Despacho d, Set<String> admitidas) {
        List<String> f = new ArrayList<>();
        for (String s : d.sinLector) {
            f.add("sin lector en XmlReaders: " + s);
        }
        Set<String> deMas = new TreeSet<>(d.redefinen);
        deMas.removeAll(admitidas);
        for (String s : deMas) {
            f.add("redefine setValueFromChildNode y no está entre las admitidas: " + s);
        }
        Set<String> faltan = new TreeSet<>(admitidas);
        faltan.removeAll(d.redefinen);
        for (String s : faltan) {
            f.add("admitida que no redefine setValueFromChildNode: " + s);
        }
        return f;
    }

    private static Element hoja(Document d, String nombre, String valor) {
        Element e = d.createElementNS(NS, nombre);
        e.appendChild(d.createTextNode(valor));
        return e;
    }

    /** {@code null} si {@code readChild} no lanza {@code JBS-INT-00} con un hijo desconocido; si no, la causa. */
    private static String intentar(SifenObjectBase o) throws Exception {
        Node h = hijoDesconocido();
        try {
            XmlReaders.readChild(o, h);
            return null;
        } catch (SifenException e) {
            return "JBS-INT-00".equals(e.getCode()) ? "JBS-INT-00" : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static Node hijoDesconocido() throws Exception {
        Document d = SifenUtil.newSecureDocumentBuilder().newDocument();
        Element e = d.createElementNS(NS, "zzzDesconocido");
        e.appendChild(d.createTextNode("1"));
        return e;
    }

    private static Node primero(String recurso, String elemento) throws Exception {
        Document doc = SifenUtil.newSecureDocumentBuilder().parse(new InputSource(new StringReader(FixturesSifen.recurso(recurso))));
        NodeList l = doc.getElementsByTagNameNS("*", elemento);
        Assertions.assertTrue(l.getLength() > 0, recurso + " sin " + elemento);
        return l.item(0);
    }

    /**
     * Volcado por getters y base interna. La primera línea del volcado nombra la clase del objeto ({@code $ = TgTotSub});
     * se deja afuera, porque acá se comparan una subclase y su clase de la librería.
     */
    private static List<String> estado(SifenObjectBase o) {
        List<String> l = new ArrayList<>(Caracterizacion.volcar(o));
        Assertions.assertTrue(l.get(0).startsWith("$ = "), l.get(0));
        l.remove(0);
        l.add("internalDerived = " + o.internalDerived());
        return l;
    }

    /**
     * Las clases concretas que heredan de la base, de los {@code .class} de {@code src/main} de los cuatro paquetes del
     * modelo (con las anidadas; sin abstractas, anónimas, locales ni sintéticas).
     */
    static List<Class<?>> clasesDelModelo() throws IOException, URISyntaxException, ClassNotFoundException {
        Path raiz = Paths.get(SifenObjectBase.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        List<String> nombres = new ArrayList<>();
        for (String p : PAQUETES) {
            Path dir = raiz.resolve(p);
            Assertions.assertTrue(Files.isDirectory(dir), dir.toString());
            Files.walkFileTree(dir, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path d, BasicFileAttributes a) {
                    String n = d.getFileName().toString();
                    return n.equals("certificados") || n.equals("certificates") ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path f, BasicFileAttributes a) {
                    String s = raiz.relativize(f).toString();
                    if (s.endsWith(".class")) {
                        nombres.add(s.substring(0, s.length() - 6).replace('/', '.'));
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        }
        List<Class<?>> out = new ArrayList<>();
        for (String n : nombres) {
            Class<?> c = Class.forName(n, false, SifenObjectBase.class.getClassLoader());
            if (c == SifenObjectBase.class || !SifenObjectBase.class.isAssignableFrom(c) || c.isInterface()
                    || Modifier.isAbstract(c.getModifiers()) || c.isAnonymousClass() || c.isLocalClass() || c.isSynthetic()) {
                continue;
            }
            out.add(c);
        }
        out.sort((a, b) -> a.getName().compareTo(b.getName()));
        return out;
    }
}
