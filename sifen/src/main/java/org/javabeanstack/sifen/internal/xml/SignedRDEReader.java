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

import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.Constants;
import org.javabeanstack.sifen.internal.calc.QrLinkCalculator;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.nio.charset.StandardCharsets;

/**
 * Lectura de un {@code rDE} firmado (plan JBSSIF, Fase 7, §7.2.4, renglón 5; ADR {@code Jbs_sifen_arquitectura.md},
 * «I7-76 — {@code XmlText}, {@code SignedRDE} y {@code SignedRDEReader}»): lee el {@code rDE} y comprueba su CDC, su
 * firma y su QR.
 *
 * <p><b>Regla de §7.2: «mueve, no corrige».</b> {@link #readSignedRDE} es {@code SifenUtil.readSignedRDE}, copiado
 * sin cambios con sus auxiliares privados: los mismos controles, en el mismo orden y con los mismos códigos. Cambia
 * solo a quién se le piden tres cosas: el {@code rDE} y su serialización a {@link XmlText}, que son
 * {@code SifenUtil.parseRDE} y {@code SifenUtil.serialize} copiados, y el hexadecimal del {@code DigestValue} a
 * {@code QrLinkCalculator.hex}, en el que {@code SifenUtil.bytesToHex} ya delegaba desde §7.2.2 (la flecha
 * {@code xml → calc}). El método viejo de {@code SifenUtil} queda delegando acá hasta §7.2.9.</p>
 */
public final class SignedRDEReader {

    /** Espacio de nombres de XML-DSig. */
    private static final String NS_DSIG = "http://www.w3.org/2000/09/xmldsig#";

    private SignedRDEReader() {
    }

    /**
     * Lee un {@code rDE} firmado sin recalcular, redondear ni firmar (plan JBSSIF, §4.1, §4.4): comprueba que
     * esté bien formado, que tenga {@code DE}, firma y QR, que el CDC sea coherente con sus datos y que el QR
     * lleve el CDC y el {@code DigestValue} de la firma (E0-02: un QR de otra firma no corresponde al DE). No
     * verifica la firma criptográficamente (eso es {@code verifySignature}).
     *
     * <p>Acepta el {@code rDE} como raíz —lo que devuelve {@link DocumentoElectronico#generateSignedXml}— o
     * dentro de otro XML, como el sobre {@code rEnviDe} de {@code generarXml} o un {@code rLoteDE}
     * (toma el primero).</p>
     *
     * <p>Códigos: vacío ⇒ {@code JBS-XML-01}; mal formado o con DOCTYPE ⇒ {@code JBS-XML-03}; sin
     * {@code DE} ⇒ {@code JBS-XML-02}; sin {@code Id}, firma, QR o {@code dFecFirma} ⇒ {@code JBS-XML-06};
     * un CDC o un QR que no corresponden a los datos o a la firma ⇒ {@code JBS-XML-07} (I4-05, §10.3,
     * carril F); un dato del documento que no se puede leer ⇒ el código de
     * {@code new DocumentoElectronico(xml)}.</p>
     *
     * @param xml el XML firmado.
     * @return los datos del {@code rDE}.
     * @throws SifenException si el XML no es un {@code rDE} firmado utilizable.
     */
    public static SignedRDE readSignedRDE(String xml) throws SifenException {
        Element rDE = XmlText.parseRDE(xml);
        Element de = child(rDE, Constants.SIFEN_NS_URI, "DE");
        if (de == null) {
            throw SifenException.of(ErrorCode.JBS_XML_02, "rDE sin DE", null);
        }
        String cdc = de.getAttribute("Id");
        if (cdc.isBlank()) {
            throw SifenException.of(ErrorCode.JBS_XML_06, "DE sin Id", null, "el Id del DE");
        }
        Element signature = child(rDE, NS_DSIG, "Signature");
        String digest = signature == null ? null : firstText(signature, NS_DSIG, "DigestValue");
        if (digest == null || digest.isBlank()) {
            throw SifenException.of(ErrorCode.JBS_XML_06, "rDE sin firma (Signature/DigestValue)", null, "la firma (Signature)");
        }
        Element gCamFuFD = child(rDE, Constants.SIFEN_NS_URI, "gCamFuFD");
        String qr = gCamFuFD == null ? null : firstText(gCamFuFD, Constants.SIFEN_NS_URI, "dCarQR");
        if (qr == null || qr.isBlank()) {
            throw SifenException.of(ErrorCode.JBS_XML_06, "rDE sin gCamFuFD/dCarQR", null, "el QR (dCarQR)");
        }
        if (!cdc.equals(qrParam(qr, "Id")) || !QrLinkCalculator.hex(digest.trim().getBytes(StandardCharsets.US_ASCII)).equals(qrParam(qr, "DigestValue"))) {
            throw SifenException.of(ErrorCode.JBS_XML_07, "el QR no lleva el CDC o el DigestValue de la firma (E0-02)", null, "QR (dCarQR)");
        }

        // CDC coherente con los datos: lo recalcula la lectura del modelo (sus códigos JBS-XML-04/05)
        DocumentoElectronico leido = new DocumentoElectronico(xml);
        if (!cdc.equals(leido.getId())) {
            throw SifenException.of(ErrorCode.JBS_XML_07, "el CDC del DE (" + cdc + ") no corresponde a sus datos ("
                    + leido.getId() + ")", null, "CDC");
        }
        if (leido.getdFecFirma() == null) {
            throw SifenException.of(ErrorCode.JBS_XML_06, "DE sin dFecFirma", null, "la fecha de firma (dFecFirma)");
        }
        String number = leido.getgTimb().getdEst() + "-" + leido.getgTimb().getdPunExp() + "-" + leido.getgTimb().getdNumDoc();
        String ruc = leido.getgDatGralOpe().getgEmis().getdRucEm() + "-" + leido.getgDatGralOpe().getgEmis().getdDVEmi();
        String rdeXml = rDE == rDE.getOwnerDocument().getDocumentElement() ? xml : XmlText.serialize(rDE);
        return new SignedRDE(rdeXml, cdc, qr, digest.trim(), leido.getdFecFirma(), leido.getgTimb().getiTiDE(), number, ruc);
    }

    /** Primer hijo directo con ese nombre, o {@code null}. */
    private static Element child(Element parent, String ns, String localName) {
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element e && localName.equals(e.getLocalName()) && ns.equals(e.getNamespaceURI())) {
                return e;
            }
        }
        return null;
    }

    /** Texto del primer descendiente con ese nombre, o {@code null}. */
    private static String firstText(Element parent, String ns, String localName) {
        NodeList l = parent.getElementsByTagNameNS(ns, localName);
        return l.getLength() == 0 ? null : l.item(0).getTextContent();
    }

    /** Valor de un parámetro de la URL del QR, o {@code null}. */
    private static String qrParam(String qr, String name) {
        int q = qr.indexOf('?');
        for (String p : qr.substring(q + 1).split("&")) {
            int i = p.indexOf('=');
            if (i > 0 && p.substring(0, i).equals(name)) {
                return p.substring(i + 1);
            }
        }
        return null;
    }
}
