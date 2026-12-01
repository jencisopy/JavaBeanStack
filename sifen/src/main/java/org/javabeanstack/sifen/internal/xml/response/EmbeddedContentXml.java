/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso Email: jorge.enciso.r@gmail.com jenciso@javabeanstack.org
*
* This library is free software; you can redistribute it and/or modify it under the terms of the GNU Lesser General
* Public License as published by the Free Software Foundation; either version 3 of the License, or (at your option) any
* later version.
*
* This library is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied
* warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public License for more
* details.
*
* You should have received a copy of the GNU Lesser General Public License along with this library; if not, write to the
* Free Software Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA 02110-1301 USA
 */
package org.javabeanstack.sifen.internal.xml.response;

import java.io.IOException;
import java.io.StringReader;
import java.util.HashSet;
import java.util.Set;
import javax.xml.XMLConstants;
import javax.xml.parsers.ParserConfigurationException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.internal.xml.XmlSecurity;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

/**
 * El contenido de un {@code xContenDE}, en línea o escapado (plan JBSSIF, Fase 7, §7.2.8; E3-13, I8-04; ADR {@code
 * Jbs_sifen_arquitectura.md}, «Lectura de respuestas: lo que se fija para §7.2.8», punto 6). Reemplaza el desescape
 * global y la relectura de {@code ResponseUtil.parseSoapMessage}: el resto de la respuesta no se desescapa nunca. La
 * usan la lectura del modelo ({@link RespuestaConsultaDEXml}, con {@link TxContenDEXml}) y {@code SifenClientResults},
 * que saca de ahí el {@code rDE}, el {@code DigestValue} y los eventos.
 *
 * <p>Si el elemento trae elementos (el contenido en línea, como lo manda SIFEN-test), se usan tal cual. Si trae solo
 * texto con un {@code <} (el contenido escapado del Manual Técnico), ese texto se lee aparte con la fábrica de
 * respuestas de {@link XmlSecurity}:</p>
 * <ul>
 * <li>antes se le aplican las dos expresiones de hoy, y solo esas, en el mismo orden: se quita la declaración
 * {@code <?xml version="1.0" encoding="UTF-8"?>}, escrita exactamente así, y {@code >[\s\r\n]*<} pasa a {@code ><}. No
 * se recorta ni se normaliza nada más. Sin la segunda, el {@code rDE} tendría nodos de texto entre sus hijos y {@code
 * TxContenDEXml.readChild} daría {@code NullPointerException};</li>
 * <li>se lee como caracteres: la codificación que nombre una declaración interna no tiene efecto;</li>
 * <li>se lee dentro de un elemento envoltorio con el mismo nombre calificado que el {@code xContenDE} y las
 * declaraciones de espacios de nombres que están en alcance ahí (sección 70): el contenido tiene varias raíces ({@code
 * rDE}, {@code dProtAut}, {@code xContEv}). Es lo que hacía la relectura, donde el texto quedaba dentro del {@code
 * xContenDE} del sobre: los prefijos se resuelven igual y la ruta de un campo que no se puede convertir no cambia. Una
 * declaración distinta de la estándar queda dentro del envoltorio y el parser la rechaza, como hoy.</li>
 * </ul>
 * <p>Si el texto no se puede leer, se usa el elemento sin el contenido (la respuesta conserva su {@code dCodRes}) y, si
 * se pide, sale el aviso {@code JBS-RESP-03} con la categoría de esta clase.</p>
 */
public final class EmbeddedContentXml {

    private static final Logger LOGGER = LogManager.getLogger(EmbeddedContentXml.class);
    private static final String STANDARD_DECLARATION = "<\\?xml version=\"1.0\" encoding=\"UTF-8\"\\?>";
    private static final String SPACES_BETWEEN_TAGS = ">[\\s\r\n]*<";

    private EmbeddedContentXml() {
    }

    /**
     * Devuelve el elemento cuyos hijos son el contenido: el mismo {@code xContenDE} si trae elementos, si no trae un
     * {@code <} o si su texto no se puede leer; si no, el envoltorio leído aparte.
     *
     * @param element el elemento {@code xContenDE}.
     * @param warn si avisa con {@code JBS-RESP-03} cuando el texto no se puede leer (lo pide la lectura del modelo;
     *                {@code SifenClientResults} lee la misma respuesta después y no repite el aviso).
     * @return el elemento con el contenido.
     */
    public static Node read(Node element, boolean warn) {
        if (!isEscaped(element)) {
            return element;
        }
        try {
            String xml = wrapper(element, element.getTextContent()
                    .replaceAll(STANDARD_DECLARATION, "")
                    .replaceAll(SPACES_BETWEEN_TAGS, "><"));
            return XmlSecurity.newResponseDocumentBuilder().parse(new InputSource(new StringReader(xml)))
                    .getDocumentElement();
        } catch (ParserConfigurationException | SAXException | IOException e) {
            if (warn) {
                LOGGER.warn("{} No se pudo releer la respuesta desescapada ({}); se usa la original",
                        ErrorCode.JBS_RESP_03.getCode(), e.getClass().getName());
            }
            return element;
        }
    }

    /**
     * Indica si el contenido viene escapado: el elemento no tiene elementos hijos y su texto trae un {@code <} (I8-04).
     *
     * @param element el elemento {@code xContenDE}.
     * @return {@code true} si hay que leer su texto aparte.
     */
    public static boolean isEscaped(Node element) {
        for (Node n = element.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n.getNodeType() == Node.ELEMENT_NODE) {
                return false;
            }
        }
        String texto = element.getTextContent();
        return texto != null && texto.indexOf('<') >= 0;
    }

    /** El texto dentro de un elemento con el nombre calificado del original y los espacios de nombres en alcance. */
    private static String wrapper(Node element, String texto) {
        StringBuilder sb = new StringBuilder("<").append(element.getNodeName());
        Set<String> vistos = new HashSet<>();
        for (Node n = element; n instanceof Element e; n = n.getParentNode()) {
            NamedNodeMap atributos = e.getAttributes();
            for (int i = 0; i < atributos.getLength(); i++) {
                Node a = atributos.item(i);
                if (XMLConstants.XMLNS_ATTRIBUTE_NS_URI.equals(a.getNamespaceURI()) && vistos.add(a.getNodeName())) {
                    sb.append(' ').append(a.getNodeName()).append("=\"").append(a.getNodeValue().replace("&", "&amp;")
                            .replace("<", "&lt;").replace("\"", "&quot;")).append('"');
                }
            }
        }
        return sb.append('>').append(texto).append("</").append(element.getNodeName()).append('>').toString();
    }
}
