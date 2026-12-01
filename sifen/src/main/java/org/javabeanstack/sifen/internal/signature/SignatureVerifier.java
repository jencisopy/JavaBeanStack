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
import org.javabeanstack.sifen.internal.util.SifenUtil;
import org.javabeanstack.sifen.internal.xml.XmlSecurity;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Verificación de la firma de un DE (plan JBSSIF, §7.2.5; I7-24, I7-98).
 *
 * <p>Es la copia de la verificación que tenía {@code SignatureHelper}: sus dos {@code validateSignatureOrThrow},
 * {@code validateParsed}, {@code checkDocumentIssuer}, {@code getCertificateSubjects}, {@code getAttributeFromSubject} y
 * {@code X509KeySelector}. Lanza los mismos {@link SifenException} y devuelve un {@link SignatureResult} con los mismos
 * textos, en vez del {@code ValidezFirmaDigital}, que es del modelo y lo arma la fachada. Lo que acepta y rechaza es
 * lo de hoy:</p>
 * <ul>
 *   <li>la firma es el primer elemento {@code Signature}, sin prefijo, y la {@code Reference} se resuelve contra el
 *       {@code Id} del primer {@code DE};</li>
 *   <li>el método de firma solo puede ser RSA-SHA256 con clave RSA. El algoritmo del digest no se filtra: lo resuelve
 *       el JDK con el que declare la {@code Reference};</li>
 *   <li>el texto y el archivo se leen con el parser endurecido ({@link XmlSecurity}).</li>
 * </ul>
 *
 * <p>Los sujetos del certificado se guardan como vienen. El número se normaliza con
 * {@link CertificateSubjects#normalizeDocumentNumber(String)} en el mismo punto donde hoy se arma cada sujeto, el del
 * sujeto principal dentro de su {@code try}, y solo se usa para el veredicto {@code JBS-FIRMA-05} y para compararlo
 * con el emisor ({@link CertificateSubjects#matchesIssuer(String, String, String)}). Es la misma función que usa
 * {@code ValidezFirmaDigital.SujetoCertificado.create}, así que el número es el mismo.</p>
 *
 * <p>Se conserva también lo que hoy se pierde o falla, y se corrige en §7.3: el veredicto de una firma que no se
 * puede interpretar no lleva los sujetos ya leídos, y una firma sin {@code KeyInfo} lanza una
 * {@code NullPointerException} (E7-05).</p>
 *
 * <p>La fábrica de firma se crea en cada verificación, sin estáticos (I10-14). El registro de depuración de la firma
 * ilegible sale con la categoría de esta clase (sexta excepción a la regla 1, I7-98).</p>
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
     * Verifica la firma de un XML (texto o ruta de archivo) y lanza cuando la verificación no se puede hacer.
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
            return validateParsed(XmlSecurity.newDocumentBuilder().parse(new InputSource(new StringReader(xml))));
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
        try {
            // Find Signature
            NodeList signatureNodes = document.getElementsByTagName("Signature");
            if (signatureNodes.getLength() == 0) {
                return new SignatureResult(false, "No se encontró la firma digital en " +
                        "el Documento Electrónico.", null, List.of());
            }

            // Get signed element from document
            DOMValidateContext valContext = new DOMValidateContext(new X509KeySelector(), signatureNodes.item(0));
            NodeList DENodes = document.getElementsByTagName("DE");
            if (DENodes.getLength() > 0) {
                valContext.setIdAttributeNS((Element) DENodes.item(0), null, "Id");
            } else {
                return new SignatureResult(false, "No se encontró el nodo 'DE' en el " +
                        "Documento Electrónico.", null, List.of());
            }
            XMLSignature signature = factory().unmarshalXMLSignature(valContext);

            // Get subjects from certificate for further validation
            List<Sujeto> certificateSubjects = getCertificateSubjects(signature.getKeyInfo());

            // Validate the Signature
            boolean isValid = signature.validate(valContext);
            if (!isValid) {
                return new SignatureResult(false, "La firma digital es inválida.", null,
                        crudos(certificateSubjects));
            }

            return checkDocumentIssuer(document, certificateSubjects);
        } catch (MarshalException | XMLSignatureException e) {
            // la firma del XML no se puede interpretar: es un veredicto, no una falla de la librería
            LOGGER.debug("No se pudo interpretar la firma: {}", e.getClass().getName());
            return new SignatureResult(false, "Ocurrió un error al validar la firma " +
                    "digital del Documento Electrónico.", null, List.of());
        }
    }

    private static SignatureResult checkDocumentIssuer(Document document, List<Sujeto> certificateSubjects) {
        // Get Issuer RUC from Electronic Document
        NodeList dRucEmNodes = document.getElementsByTagName("dRucEm");
        if (dRucEmNodes.getLength() == 0) {
            return new SignatureResult(false, "No se encontró el nodo 'dRucEm' en " +
                    "el Documento Electrónico.", null, crudos(certificateSubjects));
        }

        NodeList dDVEmiNodes = document.getElementsByTagName("dDVEmi");
        if (dDVEmiNodes.getLength() == 0) { // E0-07: la línea base volvía a mirar dRucEmNodes
            return new SignatureResult(false, "No se encontró el nodo 'dDVEmi' en " +
                    "el Documento Electrónico.", null, crudos(certificateSubjects));
        }

        String issuerRuc = dRucEmNodes.item(0).getTextContent();
        String issuerDv = dDVEmiNodes.item(0).getTextContent();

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

    private static List<Sujeto> getCertificateSubjects(KeyInfo keyInfo) {
        List<Sujeto> certificateSubjects = new ArrayList<>();

        // Get certificate from Electronic Document
        X509Certificate certificate = null;
        for (Object o : keyInfo.getContent()) {
            if (o instanceof X509Data) {
                X509Data x509Data = (X509Data) o;
                for (Object c : x509Data.getContent()) {
                    if (c instanceof X509Certificate) {
                        X509Certificate cert = (X509Certificate) c;
                        certificate = cert;
                        break;
                    }
                }
            }
        }
        if (certificate == null) return certificateSubjects;

        // Get main subject information from certificate. El número se normaliza dentro del try, como hoy lo hacía
        // SujetoCertificado.create: si falla, el sujeto principal se saltea.
        try {
            String subject = certificate.getSubjectDN().getName();

            certificateSubjects.add(sujeto(
                    getAttributeFromSubject(subject, "SERIALNUMBER"),
                    SifenUtil.coalesce(getAttributeFromSubject(subject, "CN"), getAttributeFromSubject(subject, "O"))
            ));
        } catch (Exception ignored) {
        }

        // Get alternatives subjects from certificate. E2-05: el dirName viene en RFC 2253 con el OID
        // 2.5.4.5 en hexadecimal; CertificateSubjects lo reinterpreta y devuelve el SERIALNUMBER.
        for (CertificateSubjects.CertificateSubject sujeto : CertificateSubjects.ofSan(certificate)) {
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

    private static String getAttributeFromSubject(String subject, String attributeName) {
        Pattern pattern = Pattern.compile("(?<=" + attributeName + "=)[\\w\\s-]+");
        Matcher matcher = pattern.matcher(subject);
        if (matcher.find()) {
            return matcher.group();
        }
        return null;
    }

    private static class X509KeySelector extends KeySelector {
        public KeySelectorResult select(KeyInfo keyInfo, Purpose purpose, AlgorithmMethod method,
                                        XMLCryptoContext context) throws KeySelectorException {
            X509Certificate certificate = getCertificate(keyInfo);
            if (certificate != null) {
                final PublicKey key = certificate.getPublicKey();
                if (key.getAlgorithm().equalsIgnoreCase("RSA") && method.getAlgorithm().equalsIgnoreCase(Constants.RSA_SHA256)) {
                    return () -> key;
                }
            }
            throw new KeySelectorException("No key was found");
        }

        public static X509Certificate getCertificate(KeyInfo keyInfo) {
            for (Object value : keyInfo.getContent()) {
                XMLStructure info = (XMLStructure) value;
                if (!(info instanceof X509Data)) continue;

                X509Data x509Data = (X509Data) info;
                for (Object certificate : x509Data.getContent()) {
                    if (!(certificate instanceof X509Certificate)) continue;

                    return ((X509Certificate) certificate);
                }
            }
            return null;
        }
    }
}
