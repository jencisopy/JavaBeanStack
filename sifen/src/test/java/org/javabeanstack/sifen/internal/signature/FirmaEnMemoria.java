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
package org.javabeanstack.sifen.internal.signature;

import jakarta.xml.soap.MessageFactory;
import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;
import java.io.StringWriter;
import javax.xml.crypto.dsig.XMLSignature;
import javax.xml.namespace.QName;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.javabeanstack.sifen.internal.Constants;
import org.javabeanstack.sifen.internal.cert.CertificateStore;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.w3c.dom.Attr;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Soporte de las pruebas de firma de M7-64 (plan JBSSIF, §7.2.6): arma en memoria un {@code rDE} mínimo, lo firma con
 * {@link XmlSigner} y lo serializa, sin archivos temporales.
 *
 * <p>El {@code DE} lleva un {@code Id} que no es un CDC, registrado como atributo de identidad como lo hace
 * {@code DocumentoElectronico}, y como emisor el RUC ficticio del autofirmado ({@code 80123456-5}), en
 * {@code gDatGralOpe} → {@code gEmis}, donde lo lee la verificación (E7-07). El material es el del autofirmado, por
 * {@link FixturesSifen#configuracion()}, en un {@link CertificateStore} propio, sin tocar otro. No imprime nada.</p>
 */
public final class FirmaEnMemoria {

    /** {@code Id} del {@code DE} firmado. */
    public static final String ID = "de-prueba-m7-64";

    private FirmaEnMemoria() {
    }

    /**
     * El material del autofirmado del módulo, en un almacén nuevo.
     *
     * @return el material; nunca {@code null} (si el certificado no carga, lanza).
     */
    public static CertificateStore.Material material() {
        CertificateStore.Material m = new CertificateStore().materialOf(FixturesSifen.configuracion());
        if (m == null) {
            throw new IllegalStateException("el certificado autofirmado del módulo no cargó");
        }
        return m;
    }

    /**
     * Arma un {@code rDE} sin firmar, con su {@code DE} y el emisor dentro de {@code gDatGralOpe} → {@code gEmis}.
     *
     * @param ruc el RUC del emisor, sin DV.
     * @param dv  su DV.
     * @return el {@code rDE}, que recibe la firma como hijo.
     * @throws SOAPException si SAAJ no puede armar el mensaje.
     */
    public static SOAPElement rDE(String ruc, String dv) throws SOAPException {
        SOAPElement rDE = MessageFactory.newInstance().createMessage().getSOAPBody()
                .addChildElement(new QName(Constants.SIFEN_NS_URI, "rDE"));
        SOAPElement de = rDE.addChildElement("DE");
        de.setAttribute("Id", ID);
        Attr id = de.getAttributeNode("Id");
        de.setIdAttributeNode(id, true);
        SOAPElement emisor = de.addChildElement("gDatGralOpe").addChildElement("gEmis");
        emisor.addChildElement("dRucEm").setTextContent(ruc);
        emisor.addChildElement("dDVEmi").setTextContent(dv);
        return rDE;
    }

    /**
     * Cantidad de elementos {@code ds:Signature} bajo el nodo.
     *
     * @param nodo el nodo.
     * @return la cantidad.
     */
    public static int firmas(SOAPElement nodo) {
        return nodo.getElementsByTagNameNS(XMLSignature.XMLNS, "Signature").getLength();
    }

    /**
     * Un {@code rDE} con el emisor del certificado, firmado con el autofirmado del módulo.
     *
     * @return el {@code rDE} firmado.
     * @throws Exception si no se puede armar o firmar.
     */
    public static SOAPElement firmado() throws Exception {
        CertificateStore.Material material = material();
        SOAPElement rDE = rDE("80123456", "5");
        XmlSigner.sign(rDE, ID, () -> material);
        return rDE;
    }

    /**
     * Quita el {@code ds:KeyInfo} de la firma del {@code rDE}.
     *
     * @param rDE el {@code rDE} firmado.
     * @return el mismo {@code rDE}, sin {@code KeyInfo}.
     */
    public static SOAPElement sinKeyInfo(SOAPElement rDE) {
        NodeList l = rDE.getElementsByTagNameNS(XMLSignature.XMLNS, "KeyInfo");
        if (l.getLength() != 1) {
            throw new IllegalStateException("se esperaba un KeyInfo, hay " + l.getLength());
        }
        Node keyInfo = l.item(0);
        keyInfo.getParentNode().removeChild(keyInfo);
        return rDE;
    }

    /**
     * Serializa el nodo como texto, sin declaración XML.
     *
     * @param nodo el nodo.
     * @return el XML.
     * @throws TransformerException si no se puede serializar.
     */
    public static String texto(Node nodo) throws TransformerException {
        var t = TransformerFactory.newInstance().newTransformer();
        t.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
        StringWriter w = new StringWriter();
        t.transform(new DOMSource(nodo), new StreamResult(w));
        return w.toString();
    }
}
