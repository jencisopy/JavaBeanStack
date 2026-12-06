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

import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.Constants;
import org.javabeanstack.sifen.internal.cert.CertificateSubjects;
import org.javabeanstack.sifen.internal.xml.XmlSecurity;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import javax.xml.crypto.*;
import javax.xml.crypto.dsig.*;
import javax.xml.crypto.dsig.dom.DOMValidateContext;
import javax.xml.crypto.dsig.keyinfo.KeyInfo;
import javax.xml.crypto.dsig.keyinfo.X509Data;
import javax.xml.parsers.ParserConfigurationException;
import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.security.PublicKey;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Verificación de la firma de un DE (plan JBSSIF, §7.3.2; E3-08, E7-05, E7-07, E7-09).
 *
 * <p>Comprueba la <b>integridad</b>: que el XML esté firmado en la forma que exige SIFEN, que la firma valide y que el
 * certificado de la firma sea del emisor del {@code DE} firmado. No comprueba la <b>confianza</b> en ese certificado:
 * no valida su cadena contra un almacén, ni su vigencia en la fecha de firma, ni su revocación, así que un certificado
 * autofirmado que declare el RUC del emisor da firma válida.</p>
 *
 * <p>Lanza {@link SifenException} cuando la verificación no se puede hacer (XML vacío o mal formado, archivo que no se
 * puede leer). Si se puede, devuelve un {@link SignatureResult}, en vez del {@code ValidezFirmaDigital}, que es del
 * modelo y lo arma la fachada. El veredicto lo decide el primer control que no se cumple, en este orden:</p>
 * <ul>
 *   <li><b>1</b>: hay al menos una {@code Signature} del espacio de nombres de XML-DSig, con o sin prefijo. Si no,
 *       «No se encontró la firma digital…», sin código;</li>
 *   <li><b>2</b>: hay un {@code DE} del espacio de nombres de SIFEN; se toma el primero en orden de documento. Si no,
 *       «No se encontró el nodo 'DE'…», sin código: es el veredicto de un evento firmado, que no lleva {@code DE};</li>
 *   <li><b>3</b>: el padre de ese {@code DE} es el {@code rDE} y tiene una sola {@code Signature} hija directa, que es
 *       la firma que se verifica. Si no, {@code JBS-FIRMA-07}, sin sujetos. En un lote se verifica el primer
 *       {@code rDE};</li>
 *   <li><b>5a</b>: esa firma tiene, en el DOM, el camino {@code KeyInfo} → {@code X509Data} →
 *       {@code X509Certificate}. Si no, {@code JBS-FIRMA-06}, sin sujetos. Se mira antes de leer la firma (4), así el
 *       veredicto de un {@code KeyInfo} vacío no depende de lo que diga el JDK;</li>
 *   <li><b>4</b>: el JDK lee la firma con su validación segura puesta de forma explícita y con el {@code Id} del
 *       {@code DE} como único atributo de identidad. Lo que rechace da «Ocurrió un error al validar la firma…», sin
 *       código y sin sujetos;</li>
 *   <li><b>5b</b>: el certificado es uno solo, el primero del {@code KeyInfo}: de él salen la clave que valida la firma
 *       y los sujetos ({@link CertificateSubjects#of}, que lee el sujeto principal completo). Desde acá el veredicto
 *       lleva los sujetos;</li>
 *   <li><b>6</b>: el {@code SignedInfo} tiene una sola {@code Reference}, a {@code #} más el {@code Id} del
 *       {@code DE}, con las transformaciones y el digest que admite {@code SignaturePolicy}. Si no,
 *       {@code JBS-FIRMA-07};</li>
 *   <li><b>7</b>: el método de firma y la clave los admite {@code SignaturePolicy}. Si no, «Ocurrió un error al
 *       validar la firma…», sin código;</li>
 *   <li><b>8</b>: la firma valida. Si no, «La firma digital es inválida.», sin código;</li>
 *   <li><b>9</b>: el emisor se lee del {@code DE} de 2, que es el que resolvió la {@code Reference}, por el camino
 *       {@code gDatGralOpe} → {@code gEmis} → {@code dRucEm} y {@code dDVEmi}, hijos directos y del espacio de nombres
 *       de SIFEN. Si falta uno, «No se encontró el nodo 'dRucEm'…» o «…'dDVEmi'…», sin código;</li>
 *   <li><b>10</b>: algún sujeto trae el número de documento del titular ({@code JBS-FIRMA-05} si ninguno) y coincide
 *       con el emisor (si no, «El RUC emisor del Documento Electrónico no coincide…», sin código).</li>
 * </ul>
 *
 * <p>Los sujetos se guardan como vienen. El número se normaliza con
 * {@link CertificateSubjects#normalizeDocumentNumber(String)} solo para {@code JBS-FIRMA-05} y para compararlo con el
 * emisor ({@link CertificateSubjects#matchesIssuer(String, String, String)}); es la misma función que usa
 * {@code ValidezFirmaDigital.SujetoCertificado.create}, así que el número es el mismo.</p>
 *
 * <p>El texto y el archivo se leen con el parser endurecido ({@link XmlSecurity}). La fábrica de firma se crea en cada
 * verificación, sin estáticos. El registro de depuración de la firma ilegible sale con la categoría de esta clase.</p>
 */
public final class SignatureVerifier {
    private static final Logger LOGGER = LogManager.getLogger(SignatureVerifier.class);

    /** Un sujeto leído: como viene del certificado y con el número normalizado para el veredicto. */
    private record Sujeto(CertificateSubjects.CertificateSubject crudo, String numero) {
    }

    private SignatureVerifier() {
    }

    /** Fábrica de firma XML del proveedor DOM, nueva en cada llamada. */
    private static XMLSignatureFactory factory() {
        return XMLSignatureFactory.getInstance();
    }

    /**
     * Verifica la firma de un XML (texto o ruta de archivo) y lanza cuando la verificación no se puede hacer. Al texto
     * se le quita antes la marca de orden de bytes inicial, con {@link XmlSecurity#withoutByteOrderMark} (§7.3.3,
     * M7-43).
     *
     * @param xml  el XML ({@code type} = {@code "XML"}) o la ruta del archivo.
     * @param type {@code "XML"}; cualquier otro valor ({@code "PATH"}) toma {@code xml} como ruta.
     * @return el veredicto.
     * @throws SifenException {@code JBS-XML-01} si el XML está vacío, {@code JBS-FIRMA-01} si la ruta no
     *                        sirve, {@code JBS-XML-03} si el XML está mal formado, {@code JBS-INT-00} si no se
     *                        puede leer.
     */
    public static SignatureResult verify(String xml, String type) throws SifenException {
        boolean esTexto = "XML".equals(type);
        if (xml == null || xml.isBlank()) {
            throw SifenException.of(esTexto ? ErrorCode.JBS_XML_01 : ErrorCode.JBS_FIRMA_01,
                    esTexto ? "XML vacío" : "ruta vacía", null);
        }
        if (!esTexto) {
            return verify(new File(xml));
        }
        // §4.7 (E4-01): el XML se valida en memoria, sin archivos temporales.
        try {
            return validateParsed(XmlSecurity.newDocumentBuilder().parse(
                    new InputSource(new StringReader(XmlSecurity.withoutByteOrderMark(xml)))));
        } catch (SAXException e) {
            throw SifenException.of(ErrorCode.JBS_XML_03, e.getClass().getName() + ": " + e.getMessage(), e);
        } catch (IOException e) {
            throw SifenException.of(ErrorCode.JBS_INT_00, e.getClass().getName() + ": " + e.getMessage(), e);
        } catch (ParserConfigurationException e) {
            throw SifenException.of(ErrorCode.JBS_INT_00, e.getClass().getName() + ": " + e.getMessage(), e);
        }
    }

    // E4-02 (= F:E10-03, E0-09): el texto y el archivo se leen con el parser endurecido único,
    // XmlSecurity.newDocumentBuilder().

    /**
     * Verifica la firma del XML de un archivo y lanza cuando la verificación no se puede hacer.
     *
     * @param xml archivo.
     * @return el veredicto.
     * @throws SifenException {@code JBS-FIRMA-01} si el archivo no existe o no se puede leer,
     *                        {@code JBS-XML-03} si está mal formado, {@code JBS-INT-00} si no se puede armar el parser.
     */
    public static SignatureResult verify(File xml) throws SifenException {
        if (xml == null || !xml.isFile() || !xml.canRead()) {
            throw SifenException.of(ErrorCode.JBS_FIRMA_01, xml == null ? "archivo nulo" : "archivo: " + xml, null);
        }
        Document document;
        try {
            document = XmlSecurity.newDocumentBuilder().parse(xml);
        } catch (SAXException e) {
            throw SifenException.of(ErrorCode.JBS_XML_03, e.getClass().getName() + ": " + e.getMessage(), e);
        } catch (IOException e) {
            throw SifenException.of(ErrorCode.JBS_FIRMA_01, e.getClass().getName() + ": " + e.getMessage(), e);
        } catch (ParserConfigurationException e) {
            throw SifenException.of(ErrorCode.JBS_INT_00, e.getClass().getName() + ": " + e.getMessage(), e);
        }
        return validateParsed(document);
    }

    /** Verifica la firma de un documento ya leído (§4.7: el mismo camino para el texto y para el archivo). */
    private static SignatureResult validateParsed(Document document) throws SifenException {
        // Control 5b: los sujetos se leen después de leer la firma; si después falla, el veredicto los conserva.
        List<Sujeto> certificateSubjects = List.of();
        try {
            // Control 1: al menos una Signature de XML-DSig, con o sin prefijo
            if (document.getElementsByTagNameNS(XMLSignature.XMLNS, "Signature").getLength() == 0) {
                return new SignatureResult(false, "No se encontró la firma digital en " +
                        "el Documento Electrónico.", null, List.of());
            }

            // Control 2: el DE del espacio de nombres de SIFEN, el primero en orden de documento
            NodeList DENodes = document.getElementsByTagNameNS(Constants.SIFEN_NS_URI, "DE");
            if (DENodes.getLength() == 0) {
                return new SignatureResult(false, "No se encontró el nodo 'DE' en el " +
                        "Documento Electrónico.", null, List.of());
            }
            Element de = (Element) DENodes.item(0);

            // Control 3: la firma que se verifica es la única Signature hija directa del rDE de ese DE
            Element signatureElement = signatureOf(de);
            if (signatureElement == null) {
                return unexpected(List.of());
            }

            // Control 5a: el certificado tiene que estar en el DOM de la firma antes de que el JDK la lea (E7-05)
            if (!hasCertificateElement(signatureElement)) {
                return withoutCertificate();
            }

            // Control 4: validación segura del JDK puesta de forma explícita y el Id del DE como único atributo de
            // identidad. Lo que el JDK rechace al leer la firma es una firma ilegible.
            DOMValidateContext valContext = new DOMValidateContext(new X509KeySelector(), signatureElement);
            valContext.setProperty("org.jcp.xml.dsig.secureValidation", Boolean.TRUE);
            String deId = de.getAttributeNS(null, "Id");
            if (deId != null && !deId.isEmpty()) {
                valContext.setIdAttributeNS(de, null, "Id");
            }
            XMLSignature signature = factory().unmarshalXMLSignature(valContext);

            // Control 5b: la clave y los sujetos salen del mismo certificado, el primero del KeyInfo (E7-09)
            X509Certificate certificate = firstCertificate(signature.getKeyInfo());
            if (certificate == null) {
                return withoutCertificate();
            }
            certificateSubjects = subjectsOf(certificate);

            // Control 6: una sola Reference, al Id del DE, con transformaciones y digest admitidos
            SignedInfo signedInfo = signature.getSignedInfo();
            if (!admitsReference(signedInfo, deId)) {
                return unexpected(certificateSubjects);
            }

            // Control 7: método de firma y clave admitidos; si no, es una firma que no se puede interpretar
            if (!SignaturePolicy.admitsSignatureMethod(signedInfo.getSignatureMethod().getAlgorithm())
                    || !SignaturePolicy.admitsKey(certificate.getPublicKey())) {
                return unreadable(certificateSubjects);
            }

            // Control 8: la firma valida
            boolean isValid = signature.validate(valContext);
            if (!isValid) {
                return new SignatureResult(false, "La firma digital es inválida.", null,
                        crudos(certificateSubjects));
            }

            return checkDocumentIssuer(de, certificateSubjects);
        } catch (MarshalException | XMLSignatureException e) {
            // la firma del XML no se puede interpretar: es un veredicto, no una falla de la librería
            LOGGER.debug("No se pudo interpretar la firma: {}", e.getClass().getName());
            return unreadable(certificateSubjects);
        }
    }

    /** El veredicto de una firma que no se puede interpretar: sin código, con los sujetos ya leídos. */
    private static SignatureResult unreadable(List<Sujeto> certificateSubjects) {
        return new SignatureResult(false, "Ocurrió un error al validar la firma " +
                "digital del Documento Electrónico.", null, crudos(certificateSubjects));
    }

    /** El veredicto de una firma o una referencia que no son las esperadas: inválido, {@code JBS-FIRMA-07}. */
    private static SignatureResult unexpected(List<Sujeto> certificateSubjects) {
        return new SignatureResult(false, ErrorCode.JBS_FIRMA_07.message(), ErrorCode.JBS_FIRMA_07,
                crudos(certificateSubjects));
    }

    /**
     * Control 3: la única {@code Signature} de XML-DSig hija directa del padre del {@code DE}, si ese padre es el
     * {@code rDE}.
     *
     * @return la firma, o {@code null} si el padre no es {@code rDE} o no tiene exactamente una.
     */
    private static Element signatureOf(Element de) {
        if (!(de.getParentNode() instanceof Element rDE) || !"rDE".equals(rDE.getLocalName())) {
            return null;
        }
        List<Element> signatures = dsigChildren(rDE, "Signature");
        return signatures.size() == 1 ? signatures.get(0) : null;
    }

    /**
     * Control 6: el {@code SignedInfo} tiene una sola {@code Reference}; su {@code URI} es {@code #} más el {@code Id}
     * del {@code DE}, que no puede estar vacío; sus transformaciones y su digest los admite {@link SignaturePolicy}.
     */
    private static boolean admitsReference(SignedInfo signedInfo, String deId) {
        List<Reference> references = signedInfo.getReferences();
        if (references.size() != 1 || deId == null || deId.isEmpty()) {
            return false;
        }
        Reference reference = references.get(0);
        if (!("#" + deId).equals(reference.getURI())) {
            return false;
        }
        List<String> transforms = new ArrayList<>();
        for (Transform transform : reference.getTransforms()) {
            transforms.add(transform.getAlgorithm());
        }
        return SignaturePolicy.admitsTransforms(transforms)
                && SignaturePolicy.admitsDigest(reference.getDigestMethod().getAlgorithm());
    }

    /** El veredicto de una firma sin certificado: inválido, {@code JBS-FIRMA-06}, sin sujetos (E7-05). */
    private static SignatureResult withoutCertificate() {
        return new SignatureResult(false, ErrorCode.JBS_FIRMA_06.message(), ErrorCode.JBS_FIRMA_06, List.of());
    }

    /**
     * Control 5a, sobre el DOM y antes de leer la firma: la {@code Signature} tiene una hija directa {@code KeyInfo}
     * y esa {@code KeyInfo}, al menos un {@code X509Certificate} por el camino {@code KeyInfo} → {@code X509Data} →
     * {@code X509Certificate}, hijos directos y los tres del espacio de nombres de XML-DSig. Mira que el elemento
     * exista, no que se pueda leer: un certificado ilegible lo rechaza el JDK al leer la firma (control 4).
     */
    private static boolean hasCertificateElement(Element signature) {
        for (Element keyInfo : dsigChildren(signature, "KeyInfo")) {
            for (Element x509Data : dsigChildren(keyInfo, "X509Data")) {
                if (!dsigChildren(x509Data, "X509Certificate").isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Los hijos directos del elemento con ese nombre local y del espacio de nombres de XML-DSig, en orden. */
    private static List<Element> dsigChildren(Element parent, String localName) {
        return children(parent, XMLSignature.XMLNS, localName);
    }

    /**
     * El primer hijo directo con ese nombre local y del espacio de nombres de SIFEN; {@code null} si no hay ninguno o
     * si el padre es {@code null}.
     */
    private static Element sifenChild(Element parent, String localName) {
        if (parent == null) {
            return null;
        }
        List<Element> l = children(parent, Constants.SIFEN_NS_URI, localName);
        return l.isEmpty() ? null : l.get(0);
    }

    /** Los hijos directos del elemento con ese espacio de nombres y ese nombre local, en orden. */
    private static List<Element> children(Element parent, String namespace, String localName) {
        List<Element> l = new ArrayList<>();
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element e && namespace.equals(e.getNamespaceURI()) && localName.equals(e.getLocalName())) {
                l.add(e);
            }
        }
        return l;
    }

    /**
     * Controles 9 y 10: el emisor se lee del {@code DE} firmado, el que resolvió la {@code Reference}, por camino
     * ({@code gDatGralOpe} → {@code gEmis} → {@code dRucEm} y {@code dDVEmi}, hijos directos y del espacio de nombres
     * de SIFEN; E7-07), y se compara con los sujetos del certificado.
     */
    private static SignatureResult checkDocumentIssuer(Element de, List<Sujeto> certificateSubjects) {
        // Get Issuer RUC from Electronic Document
        Element gEmis = sifenChild(sifenChild(de, "gDatGralOpe"), "gEmis");
        Element dRucEm = sifenChild(gEmis, "dRucEm");
        if (dRucEm == null) {
            return new SignatureResult(false, "No se encontró el nodo 'dRucEm' en " +
                    "el Documento Electrónico.", null, crudos(certificateSubjects));
        }

        Element dDVEmi = sifenChild(gEmis, "dDVEmi");
        if (dDVEmi == null) { // E0-07: el DV se busca en su propio nodo
            return new SignatureResult(false, "No se encontró el nodo 'dDVEmi' en " +
                    "el Documento Electrónico.", null, crudos(certificateSubjects));
        }

        String issuerRuc = dRucEm.getTextContent();
        String issuerDv = dDVEmi.getTextContent();

        // §3.8 (JBS-FIRMA-05): ningún sujeto del certificado trae el número de documento del titular.
        boolean algunNumero = false;
        for (Sujeto subject : certificateSubjects) {
            algunNumero |= subject.numero() != null;
        }
        if (!algunNumero) {
            return new SignatureResult(false, ErrorCode.JBS_FIRMA_05.message(), ErrorCode.JBS_FIRMA_05,
                    crudos(certificateSubjects));
        }

        // E2-05: un sujeto sin número de documento no coincide (la línea base daba NullPointerException).
        for (Sujeto subject : certificateSubjects) {
            if (CertificateSubjects.matchesIssuer(subject.numero(), issuerRuc, issuerDv)) {
                return new SignatureResult(true, null, null, crudos(certificateSubjects));
            }
        }

        return new SignatureResult(false, "El RUC emisor del Documento Electrónico " +
                "no coincide con el encontrado en la firma digital.", null, crudos(certificateSubjects));
    }

    /**
     * El certificado de la firma: el primer {@code X509Certificate} del primer {@code X509Data} que trae uno, en el
     * orden del {@code KeyInfo}. Es el único que se usa: de él salen la clave que valida la firma
     * ({@link X509KeySelector}) y los sujetos (E7-09).
     *
     * @param keyInfo el {@code KeyInfo} de la firma leída; {@code null} da {@code null}.
     * @return el certificado, o {@code null} si no hay ninguno.
     */
    private static X509Certificate firstCertificate(KeyInfo keyInfo) {
        if (keyInfo == null) {
            return null;
        }
        for (Object value : keyInfo.getContent()) {
            if (value instanceof X509Data x509Data) {
                for (Object c : x509Data.getContent()) {
                    if (c instanceof X509Certificate certificate) {
                        return certificate;
                    }
                }
            }
        }
        return null;
    }

    /**
     * Los sujetos del certificado, el principal y los del SAN, como los lee {@link CertificateSubjects#of} (E0-08: el
     * sujeto principal con {@code LdapName}, completo también con punto, coma o acento), con el número normalizado.
     */
    private static List<Sujeto> subjectsOf(X509Certificate certificate) {
        List<Sujeto> certificateSubjects = new ArrayList<>();
        for (CertificateSubjects.CertificateSubject sujeto : CertificateSubjects.of(certificate)) {
            certificateSubjects.add(sujeto(sujeto.documentNumber(), sujeto.name()));
        }
        return certificateSubjects;
    }

    /** Un sujeto como viene, con su número normalizado ({@code null} si no trae prefijo conocido). */
    private static Sujeto sujeto(String documentNumber, String name) {
        String numero = CertificateSubjects.normalizeDocumentNumber(documentNumber);
        return new Sujeto(new CertificateSubjects.CertificateSubject(documentNumber, name), numero);
    }

    /** Los sujetos como vienen, en el orden en que se leyeron. */
    private static List<CertificateSubjects.CertificateSubject> crudos(List<Sujeto> sujetos) {
        List<CertificateSubjects.CertificateSubject> l = new ArrayList<>(sujetos.size());
        for (Sujeto s : sujetos) {
            l.add(s.crudo());
        }
        return l;
    }

    private static class X509KeySelector extends KeySelector {
        public KeySelectorResult select(KeyInfo keyInfo, Purpose purpose, AlgorithmMethod method,
                                        XMLCryptoContext context) throws KeySelectorException {
            X509Certificate certificate = firstCertificate(keyInfo);
            if (certificate != null) {
                final PublicKey key = certificate.getPublicKey();
                if (SignaturePolicy.admitsKey(key) && SignaturePolicy.admitsSignatureMethod(method.getAlgorithm())) {
                    return () -> key;
                }
            }
            throw new KeySelectorException("No key was found");
        }
    }
}
