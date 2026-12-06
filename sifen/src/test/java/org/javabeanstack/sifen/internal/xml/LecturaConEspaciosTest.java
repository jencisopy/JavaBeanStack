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

import java.io.StringReader;
import java.time.LocalDateTime;
import org.javabeanstack.sifen.core.fields.request.event.TrGesEve;
import org.javabeanstack.sifen.core.fields.response.de.TrContEv;
import org.javabeanstack.sifen.core.fields.response.de.TxContenDE;
import org.javabeanstack.sifen.internal.xml.event.TrGesEveXml;
import org.javabeanstack.sifen.internal.xml.response.TrContEvXml;
import org.javabeanstack.sifen.internal.xml.response.TxContenDEXml;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

/**
 * Los cuatro bucles que recorrían los hijos de un elemento sin saltear los que no son elementos leen igual con espacios
 * entre esos hijos (plan JBSSIF, Fase 7, §7.3.3, E7-03 y E7-04): {@code rEve} en {@link TrGesEveXml},
 * {@code rResEnviEventoDe} en {@link TrContEvXml}, y {@code rDE} y {@code gCamFuFD} en {@link TxContenDEXml}. Hasta
 * 2.2 el espacio entre dos hijos daba {@code NullPointerException}.
 *
 * <p>Cada caso lee el mismo elemento compacto y con espacios (salto de línea y sangría) entre los hijos del elemento
 * que recorre el bucle, y pide que los dos den lo mismo. Las pruebas entran por los lectores, no por
 * {@code new DocumentoElectronico(xml)}: {@code DEXml.read} quita los blancos entre etiquetas antes de parsear, así que
 * por ahí nunca se llega a estos bucles. {@code rDE} y {@code gCamFuFD} salen de {@code golden/DE-01.xml}, que es
 * ficticio; los otros dos se arman acá, sin datos de ningún emisor.</p>
 */
class LecturaConEspaciosTest {

    private static final String NS = "http://ekuatia.set.gov.py/sifen/xsd";
    private static final String XMLNS = " xmlns=\"" + NS + "\"";
    private static final String SANGRIA = "\n    ";

    @Test
    void rEveWithWhitespaceBetweenChildrenIsRead() throws Exception {
        // Given: el mismo rEve, compacto y con espacios entre sus hijos
        String compacto = "<rEve" + XMLNS + " Id=\"1\"><dFecFirma>2026-11-23T10:00:05</dFecFirma></rEve>";
        String conEspacios = "<rEve" + XMLNS + " Id=\"1\">" + SANGRIA + "<dFecFirma>2026-11-23T10:00:05</dFecFirma>\n</rEve>";

        // When
        TrGesEve esperado = new TrGesEve();
        TrGesEveXml.readChild(esperado, element(compacto));
        TrGesEve leido = new TrGesEve();
        TrGesEveXml.readChild(leido, element(conEspacios));

        // Then: lee lo mismo que el compacto
        Assertions.assertEquals(LocalDateTime.of(2026, 11, 23, 10, 0, 5), esperado.getdFecFirma());
        Assertions.assertEquals(esperado.getId(), leido.getId());
        Assertions.assertEquals(esperado.getdFecFirma(), leido.getdFecFirma());
    }

    @Test
    void rResEnviEventoDeWithWhitespaceBetweenChildrenIsRead() throws Exception {
        // Given: el mismo rResEnviEventoDe, compacto y con espacios entre sus hijos
        String retorno = "<rRetEnviEventoDe><dFecProc>2026-11-23T10:00:05</dFecProc></rRetEnviEventoDe>";
        String compacto = "<rResEnviEventoDe" + XMLNS + ">" + retorno + "</rResEnviEventoDe>";
        String conEspacios = "<rResEnviEventoDe" + XMLNS + ">" + SANGRIA + retorno + "\n</rResEnviEventoDe>";

        // When
        TrContEv esperado = new TrContEv();
        TrContEvXml.readChild(esperado, element(compacto));
        TrContEv leido = new TrContEv();
        TrContEvXml.readChild(leido, element(conEspacios));

        // Then: la respuesta queda leída, igual que con el compacto
        Assertions.assertNotNull(esperado.getrResEnviEventoDe());
        Assertions.assertEquals(LocalDateTime.of(2026, 11, 23, 10, 0, 5), esperado.getrResEnviEventoDe().getdFecProc());
        Assertions.assertNotNull(leido.getrResEnviEventoDe());
        Assertions.assertEquals(esperado.getrResEnviEventoDe().getdFecProc(), leido.getrResEnviEventoDe().getdFecProc());
    }

    @Test
    void rDEWithWhitespaceBetweenChildrenIsRead() throws Exception {
        // Given: el rDE del golden, compacto y con espacios entre los hijos de rDE
        Element compacto = compactRde();
        Element conEspacios = (Element) compacto.cloneNode(true);
        indent(conEspacios);

        // When
        TxContenDE esperado = new TxContenDE();
        TxContenDEXml.readChild(esperado, compacto);
        TxContenDE leido = new TxContenDE();
        TxContenDEXml.readChild(leido, conEspacios);

        // Then: el DE queda leído, con el mismo CDC y el mismo enlace del QR que con el compacto
        Assertions.assertNotNull(esperado.getDE());
        Assertions.assertNotNull(esperado.getDE().getId());
        Assertions.assertNotNull(leido.getDE());
        Assertions.assertEquals(esperado.getDE().getId(), leido.getDE().getId());
        Assertions.assertEquals(esperado.getDE().getEnlaceQR(), leido.getDE().getEnlaceQR());
    }

    @Test
    void gCamFuFDWithWhitespaceBetweenChildrenIsRead() throws Exception {
        // Given: el rDE del golden, compacto, y el mismo con espacios solo entre los hijos de gCamFuFD
        Element compacto = compactRde();
        Element conEspacios = (Element) compacto.cloneNode(true);
        indent(child(conEspacios, "gCamFuFD"));

        // When
        TxContenDE esperado = new TxContenDE();
        TxContenDEXml.readChild(esperado, compacto);
        TxContenDE leido = new TxContenDE();
        TxContenDEXml.readChild(leido, conEspacios);

        // Then: toma el dCarQR como el compacto
        Assertions.assertNotNull(esperado.getDE().getEnlaceQR());
        Assertions.assertEquals(esperado.getDE().getEnlaceQR(), leido.getDE().getEnlaceQR());
    }

    // ------------------------------------------------------------------ ayudantes

    private static Element element(String xml) throws Exception {
        return XmlSecurity.newDocumentBuilder().parse(new InputSource(new StringReader(xml))).getDocumentElement();
    }

    /** El {@code rDE} de {@code golden/DE-01.xml}, sin nodos de texto en blanco entre sus hijos ni entre los de {@code gCamFuFD}. */
    private static Element compactRde() throws Exception {
        Element rDE = (Element) element(FixturesSifen.recurso("golden/DE-01.xml")).getElementsByTagNameNS(NS, "rDE").item(0);
        Assertions.assertNotNull(rDE, "golden/DE-01.xml sin rDE");
        compact(rDE);
        compact(child(rDE, "gCamFuFD"));
        return rDE;
    }

    /** El primer hijo elemento con ese nombre local; falla la prueba si no está. */
    private static Element child(Element parent, String localName) {
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n.getNodeType() == Node.ELEMENT_NODE && localName.equals(n.getLocalName())) {
                return (Element) n;
            }
        }
        return Assertions.fail(parent.getLocalName() + " sin " + localName);
    }

    /** Quita los nodos de texto en blanco que son hijos directos del elemento. */
    private static void compact(Element element) {
        Node n = element.getFirstChild();
        while (n != null) {
            Node next = n.getNextSibling();
            if (n.getNodeType() == Node.TEXT_NODE && n.getNodeValue().isBlank()) {
                element.removeChild(n);
            }
            n = next;
        }
    }

    /** Pone un salto de línea con sangría antes de cada hijo directo del elemento y uno al final, como un XML indentado. */
    private static void indent(Element element) {
        Node n = element.getFirstChild();
        while (n != null) {
            Node next = n.getNextSibling();
            element.insertBefore(element.getOwnerDocument().createTextNode(SANGRIA), n);
            n = next;
        }
        element.appendChild(element.getOwnerDocument().createTextNode("\n"));
    }
}
