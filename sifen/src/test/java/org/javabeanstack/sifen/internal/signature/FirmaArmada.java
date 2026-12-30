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

import java.io.StringReader;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;
import javax.xml.crypto.dom.DOMStructure;
import javax.xml.crypto.dsig.CanonicalizationMethod;
import javax.xml.crypto.dsig.DigestMethod;
import javax.xml.crypto.dsig.Reference;
import javax.xml.crypto.dsig.SignatureMethod;
import javax.xml.crypto.dsig.SignedInfo;
import javax.xml.crypto.dsig.Transform;
import javax.xml.crypto.dsig.XMLSignature;
import javax.xml.crypto.dsig.XMLSignatureFactory;
import javax.xml.crypto.dsig.dom.DOMSignContext;
import javax.xml.crypto.dsig.keyinfo.KeyInfo;
import javax.xml.crypto.dsig.keyinfo.KeyInfoFactory;
import javax.xml.crypto.dsig.spec.C14NMethodParameterSpec;
import javax.xml.crypto.dsig.spec.TransformParameterSpec;
import javax.xml.crypto.dsig.spec.XPathFilterParameterSpec;
import javax.xml.crypto.dsig.spec.XSLTTransformParameterSpec;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.javabeanstack.sifen.api.SignatureVerification;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.ValidezFirmaDigital;
import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.internal.Constants;
import org.javabeanstack.sifen.internal.cert.CertificateStore;
import org.javabeanstack.sifen.simulator.SifenSimulator;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

/**
 * Apoyo de las pruebas de §7.3.2 (plan JBSSIF, D73, «Verificación de firma: integridad»): arma y firma en memoria los
 * documentos de los casos de forma, con {@link XMLSignatureFactory} y el material del autofirmado del módulo
 * ({@link FirmaEnMemoria#material()}), y compara el veredicto como texto. No es una prueba (0 casos).
 *
 * <p>Cada documento se arma como el caso del mismo nombre de {@code MedirCasosFirma} (renglón 0 de §7.3.2), que midió
 * su tupla en {@code a69ff10f}: DOM con {@code createElementNS} y el {@code Id} registrado; DOM releído para la
 * {@code URI} vacía; {@code gOtro} con {@code Id} «otro» hermano del {@code DE}; {@code rLoteDE} para la firma fuera
 * del {@code rDE} y para el lote; {@code rGesEve}/{@code rEve} con {@code Id} «1» para el evento; la hoja XSLT
 * identidad con {@code xmlns:xsl} como atributo; la {@code Signature} sin espacio de nombres renombrada después de
 * firmar. El {@code DE} lleva el emisor en {@code gDatGralOpe}/{@code gEmis} salvo que se pida otra forma, así que no
 * depende de cómo arma {@link FirmaEnMemoria} el suyo.</p>
 *
 * <p>El segundo certificado (el de la empresa B, {@code 80999901-3}) se carga por la librería
 * ({@link CertificateStore#materialOf(SifenConfig)}), con el recurso de prueba ya versionado junto al autofirmado y la
 * clave de prueba del simulador ({@link SifenSimulator#PASSWORD}), como lo hacen {@code MultiCompanyClientTest} y
 * {@code LoteMezcladoSendBatchTest}. No escribe nada a disco y no imprime nada.</p>
 */
public final class FirmaArmada {

    /** Espacio de nombres de SIFEN. */
    public static final String SIFEN = Constants.SIFEN_NS_URI;
    /** Espacio de nombres de XML-DSig. */
    public static final String DSIG = XMLSignature.XMLNS;
    /** {@code Id} del {@code DE} firmado. */
    public static final String ID = "de-prueba-s732";
    /** RUC y DV del autofirmado del módulo. */
    public static final String RUC = "80123456";
    /** DV del autofirmado del módulo. */
    public static final String DV = "5";
    /** RUC ajeno de los casos de E7-07 (no es de ningún certificado del módulo). */
    public static final String RUC_AJENO = "80999999";
    /** DV del RUC ajeno. */
    public static final String DV_AJENO = "1";

    /** «No se encontró la firma digital…» (texto de hoy, código nulo). */
    public static final String NOFIR = "No se encontró la firma digital en el Documento Electrónico.";
    /** «No se encontró el nodo 'DE'…» (texto de hoy, código nulo). */
    public static final String NODE = "No se encontró el nodo 'DE' en el Documento Electrónico.";
    /** «Ocurrió un error al validar la firma…» (la firma no se puede interpretar, código nulo). */
    public static final String ERR = "Ocurrió un error al validar la firma digital del Documento Electrónico.";
    /** «La firma digital es inválida.» (código nulo). */
    public static final String INV = "La firma digital es inválida.";
    /** El RUC emisor no coincide con el del certificado (código nulo). */
    public static final String NOCO = "El RUC emisor del Documento Electrónico no coincide con el encontrado en la firma digital.";
    /** Sin {@code dRucEm} (código nulo). */
    public static final String NORUC = "No se encontró el nodo 'dRucEm' en el Documento Electrónico.";
    /** Sin {@code dDVEmi} (código nulo). */
    public static final String NODV = "No se encontró el nodo 'dDVEmi' en el Documento Electrónico.";
    /** Código del veredicto sin certificado en la firma (§7.3.2). Como texto: en {@code a69ff10f} no existe. */
    public static final String FIRMA_06 = "JBS-FIRMA-06";
    /** Código del veredicto con la firma o su referencia no esperadas (§7.3.2). Como texto. */
    public static final String FIRMA_07 = "JBS-FIRMA-07";

    private static CertificateStore.Material propio;
    private static CertificateStore.Material empresaB;

    /** Dónde va el emisor dentro del {@code DE}. */
    public enum Emisor {
        /** {@code DE/gDatGralOpe/gEmis/dRucEm} y {@code dDVEmi}: la forma del XSD. */
        CAMINO,
        /** {@code DE/gEmis}, sin {@code gDatGralOpe}. */
        DIRECTO,
        /** {@code gDatGralOpe/gEmis} sin {@code dRucEm}. */
        SIN_RUC,
        /** {@code gDatGralOpe/gEmis} sin {@code dDVEmi}. */
        SIN_DV
    }

    /** Qué lleva el {@code KeyInfo}. */
    public enum Ki {
        /** Un {@code X509Data} con el certificado propio. */
        NORMAL,
        /** Un {@code X509Data} con el propio y el de la empresa B, en ese orden. */
        DOS_EN_UNO,
        /** Dos {@code X509Data}: el primero con el propio y el segundo con el de la empresa B. */
        DOS_X509DATA,
        /** Un {@code X509Data} con solo el {@code X509SubjectName} del propio, sin certificado. */
        SIN_CERT_SUBJECTNAME
    }

    /**
     * Opciones de firma.
     *
     * @param metodo           método de firma.
     * @param digest           método de digest de cada {@code Reference}.
     * @param transformaciones transformaciones de cada {@code Reference}, en orden.
     * @param uris             una {@code Reference} por cada {@code URI}.
     * @param prefijo          prefijo de XML-DSig, o {@code null} sin prefijo.
     * @param ki               contenido del {@code KeyInfo}.
     */
    public record Opciones(String metodo, String digest, List<String> transformaciones, List<String> uris, String prefijo,
            Ki ki) {

        /**
         * La firma de la librería: RSA-SHA256, SHA-256, <i>enveloped</i> + C14N exclusiva, una {@code Reference} al
         * {@code Id} del {@code DE}, sin prefijo y un certificado.
         *
         * @return las opciones.
         */
        public static Opciones normal() {
            return new Opciones(SignatureMethod.RSA_SHA256, DigestMethod.SHA256,
                    List.of(Transform.ENVELOPED, CanonicalizationMethod.EXCLUSIVE), List.of("#" + ID), null, Ki.NORMAL);
        }

        /**
         * Cambia el método de firma.
         *
         * @param m el método.
         * @return opciones nuevas.
         */
        public Opciones metodo(String m) {
            return new Opciones(m, digest, transformaciones, uris, prefijo, ki);
        }

        /**
         * Cambia el digest.
         *
         * @param d el digest.
         * @return opciones nuevas.
         */
        public Opciones digest(String d) {
            return new Opciones(metodo, d, transformaciones, uris, prefijo, ki);
        }

        /**
         * Cambia las transformaciones.
         *
         * @param t las transformaciones.
         * @return opciones nuevas.
         */
        public Opciones transformaciones(List<String> t) {
            return new Opciones(metodo, digest, t, uris, prefijo, ki);
        }

        /**
         * Cambia las {@code URI} (una {@code Reference} por cada una).
         *
         * @param u las {@code URI}.
         * @return opciones nuevas.
         */
        public Opciones uris(List<String> u) {
            return new Opciones(metodo, digest, transformaciones, u, prefijo, ki);
        }

        /**
         * Cambia el prefijo de XML-DSig.
         *
         * @param p el prefijo.
         * @return opciones nuevas.
         */
        public Opciones prefijo(String p) {
            return new Opciones(metodo, digest, transformaciones, uris, p, ki);
        }

        /**
         * Cambia el {@code KeyInfo}.
         *
         * @param k el contenido.
         * @return opciones nuevas.
         */
        public Opciones ki(Ki k) {
            return new Opciones(metodo, digest, transformaciones, uris, prefijo, k);
        }
    }

    private FirmaArmada() {
    }

    /**
     * El material del autofirmado del módulo, el de {@link FirmaEnMemoria#material()}.
     *
     * @return el material; se carga una vez.
     */
    public static synchronized CertificateStore.Material propio() {
        if (propio == null) {
            propio = FirmaEnMemoria.material();
        }
        return propio;
    }

    /**
     * El material del certificado de la empresa B ({@code 80999901-3}), cargado por la librería.
     *
     * @return el material; se carga una vez (si no carga, lanza).
     */
    public static synchronized CertificateStore.Material empresaB() {
        if (empresaB == null) {
            SifenConfig b = FixturesSifen.configuracion();
            b.setClientCertificate(FixturesSifen.rutaPfx().resolveSibling("jbs-sifen-empresa-b.pfx").toString());
            b.setClientCertificatePassword(SifenSimulator.PASSWORD);
            CertificateStore.Material m = new CertificateStore().materialOf(b);
            if (m == null) {
                throw new IllegalStateException("el certificado de la empresa B no cargó");
            }
            empresaB = m;
        }
        return empresaB;
    }

    // ------------------------------------------------------------------ armado

    /**
     * Un {@code rDE} con su {@code DE} y el emisor en la forma pedida, firmado como hijo del {@code rDE}.
     *
     * @param forma dónde va el emisor.
     * @param ruc   {@code dRucEm}.
     * @param dv    {@code dDVEmi}.
     * @param o     las opciones de firma.
     * @return el documento, con el {@code rDE} como raíz.
     * @throws Exception si no se puede armar o firmar.
     */
    public static Document firmado(Emisor forma, String ruc, String dv, Opciones o) throws Exception {
        Document d = nuevo();
        Element rDE = rde(d, null, SIFEN, ID, forma, ruc, dv);
        firmar(rDE, List.of(primerHijo(rDE)), o);
        return d;
    }

    /**
     * El {@code rDE} de siempre ({@link Emisor#CAMINO}, emisor del autofirmado), firmado con las opciones dadas.
     *
     * @param o las opciones de firma.
     * @return el documento.
     * @throws Exception si no se puede armar o firmar.
     */
    public static Document firmado(Opciones o) throws Exception {
        return firmado(Emisor.CAMINO, RUC, DV, o);
    }

    /**
     * Como {@link #firmado(Opciones)}, pero el {@code rDE} sin firmar se serializa y se vuelve a leer antes de firmar
     * (los {@code xmlns} quedan como atributos). Es el armado de la {@code URI} vacía (I7-237).
     *
     * @param o las opciones de firma.
     * @return el documento.
     * @throws Exception si no se puede armar o firmar.
     */
    public static Document firmadoReleido(Opciones o) throws Exception {
        Document crudo = nuevo();
        rde(crudo, null, SIFEN, ID, Emisor.CAMINO, RUC, DV);
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(true);
        Document d = f.newDocumentBuilder().parse(new InputSource(new StringReader(texto(crudo))));
        Element rDE = d.getDocumentElement();
        Element de = primerHijo(rDE);
        de.setIdAttributeNS(null, "Id", true);
        firmar(rDE, List.of(de), o);
        return d;
    }

    /**
     * Un {@code rDE} con un {@code gOtro} ({@code Id} «otro») hermano del {@code DE}, firmado con la {@code Reference} a
     * {@code #otro}.
     *
     * @return el documento.
     * @throws Exception si no se puede armar o firmar.
     */
    public static Document firmadoConOtroId() throws Exception {
        Document d = nuevo();
        Element rDE = rde(d, null, SIFEN, ID, Emisor.CAMINO, RUC, DV);
        Element otroEl = d.createElementNS(SIFEN, "gOtro");
        otroEl.setAttributeNS(null, "Id", "otro");
        otroEl.setIdAttributeNS(null, "Id", true);
        otroEl.setTextContent("x");
        rDE.appendChild(otroEl);
        firmar(rDE, List.of(primerHijo(rDE), otroEl), Opciones.normal().uris(List.of("#otro")));
        return d;
    }

    /**
     * Un {@code rLoteDE} con un {@code rDE} sin firma propia: la firma es hermana del {@code rDE}, hija del lote.
     *
     * @return el documento.
     * @throws Exception si no se puede armar o firmar.
     */
    public static Document firmaFueraDelRde() throws Exception {
        return firmaFueraDelRde(Opciones.normal());
    }

    /**
     * Como {@link #firmaFueraDelRde()}, con las opciones de firma dadas.
     *
     * @param o las opciones de firma.
     * @return el documento.
     * @throws Exception si no se puede armar o firmar.
     */
    public static Document firmaFueraDelRde(Opciones o) throws Exception {
        Document d = nuevo();
        Element lote = d.createElementNS(SIFEN, "rLoteDE");
        d.appendChild(lote);
        Element rDE = rde(d, lote, SIFEN, ID, Emisor.CAMINO, RUC, DV);
        firmar(lote, List.of(primerHijo(rDE)), o);
        return d;
    }

    /**
     * El {@code rDE} de siempre con una segunda firma hija del {@code rDE}, copia de la primera.
     *
     * @return el documento.
     * @throws Exception si no se puede armar o firmar.
     */
    public static Document dosFirmasEnElRde() throws Exception {
        Document d = firmado(Opciones.normal());
        Node s = d.getElementsByTagNameNS(DSIG, "Signature").item(0);
        s.getParentNode().appendChild(s.cloneNode(true));
        return d;
    }

    /**
     * El {@code rDE} de siempre con la {@code Signature} renombrada, después de firmar, a un elemento sin espacio de
     * nombres (los hijos quedan como estaban).
     *
     * @return el documento.
     * @throws Exception si no se puede armar o firmar.
     */
    public static Document firmaSinEspacio() throws Exception {
        Document d = firmado(Opciones.normal());
        Element s = (Element) d.getElementsByTagNameNS(DSIG, "Signature").item(0);
        Element n = d.createElementNS(null, "Signature");
        while (s.getFirstChild() != null) {
            n.appendChild(s.getFirstChild());
        }
        s.getParentNode().replaceChild(n, s);
        return d;
    }

    /**
     * Un evento firmado en la prueba: {@code rGesEve}/{@code rEve} ({@code Id} «1»), sin {@code DE}.
     *
     * @return el documento.
     * @throws Exception si no se puede armar o firmar.
     */
    public static Document eventoFirmado() throws Exception {
        Document d = nuevo();
        Element ges = d.createElementNS(SIFEN, "rGesEve");
        d.appendChild(ges);
        Element eve = d.createElementNS(SIFEN, "rEve");
        eve.setAttributeNS(null, "Id", "1");
        eve.setIdAttributeNS(null, "Id", true);
        ges.appendChild(eve);
        Element f = d.createElementNS(SIFEN, "dFecFirma");
        f.setTextContent("2026-12-06T10:00:00");
        eve.appendChild(f);
        Element v = d.createElementNS(SIFEN, "dVerFor");
        v.setTextContent("150");
        eve.appendChild(v);
        firmar(ges, List.of(eve), Opciones.normal().uris(List.of("#1")));
        return d;
    }

    /**
     * Un {@code rLoteDE} con dos {@code rDE} firmados; el {@code dDVEmi} del segundo se altera después de firmar, así
     * que su firma deja de validar.
     *
     * @return el documento.
     * @throws Exception si no se puede armar o firmar.
     */
    public static Document lote() throws Exception {
        Document d = nuevo();
        Element lote = d.createElementNS(SIFEN, "rLoteDE");
        d.appendChild(lote);
        Element a = rde(d, lote, SIFEN, ID, Emisor.CAMINO, RUC, DV);
        firmar(a, List.of(primerHijo(a)), Opciones.normal());
        Element b = rde(d, lote, SIFEN, ID + "-b", Emisor.CAMINO, RUC, DV);
        firmar(b, List.of(primerHijo(b)), Opciones.normal().uris(List.of("#" + ID + "-b")));
        b.getElementsByTagNameNS(SIFEN, "dDVEmi").item(0).setTextContent("4");
        return d;
    }

    /**
     * Un {@code rDE} firmado con el emisor dado y, fuera del {@code DE} firmado, un {@code gEmis} suelto con otro
     * emisor: antes del {@code DE} o después de la firma.
     *
     * @param ruc       {@code dRucEm} del {@code DE} firmado.
     * @param dv        {@code dDVEmi} del {@code DE} firmado.
     * @param rucSuelto {@code dRucEm} del {@code gEmis} suelto.
     * @param dvSuelto  {@code dDVEmi} del {@code gEmis} suelto.
     * @param antes     {@code true}: primer hijo del {@code rDE}; {@code false}: último, después de la firma.
     * @return el documento.
     * @throws Exception si no se puede armar o firmar.
     */
    public static Document conEmisorSuelto(String ruc, String dv, String rucSuelto, String dvSuelto, boolean antes)
            throws Exception {
        Document d = firmado(Emisor.CAMINO, ruc, dv, Opciones.normal());
        Element rDE = d.getDocumentElement();
        Element g = d.createElementNS(SIFEN, "gEmis");
        Element r = d.createElementNS(SIFEN, "dRucEm");
        r.setTextContent(rucSuelto);
        Element v = d.createElementNS(SIFEN, "dDVEmi");
        v.setTextContent(dvSuelto);
        g.appendChild(r);
        g.appendChild(v);
        if (antes) {
            rDE.insertBefore(g, rDE.getFirstChild());
        } else {
            rDE.appendChild(g);
        }
        return d;
    }

    /**
     * El {@code rDE} de siempre con un {@code DE} falso agregado, después de firmar, delante del firmado: una copia con
     * otro emisor ({@link #RUC_AJENO}).
     *
     * @param o  las opciones de firma.
     * @param id el {@code Id} del {@code DE} falso.
     * @return el documento.
     * @throws Exception si no se puede armar o firmar.
     */
    public static Document conDeFalsoDelante(Opciones o, String id) throws Exception {
        Document d = firmado(o);
        Element rDE = d.getDocumentElement();
        Element de = primerHijo(rDE);
        Element falso = (Element) de.cloneNode(true);
        falso.setAttributeNS(null, "Id", id);
        falso.getElementsByTagNameNS(SIFEN, "dRucEm").item(0).setTextContent(RUC_AJENO);
        rDE.insertBefore(falso, de);
        return d;
    }

    /**
     * Quita, después de firmar, todos los hijos del {@code KeyInfo}.
     *
     * @param d el documento firmado.
     * @return el mismo documento.
     */
    public static Document sinHijosEnKeyInfo(Document d) {
        Element ki = (Element) d.getElementsByTagNameNS(DSIG, "KeyInfo").item(0);
        while (ki.getFirstChild() != null) {
            ki.removeChild(ki.getFirstChild());
        }
        return d;
    }

    /**
     * Quita, después de firmar, la {@code Reference} del {@code SignedInfo}.
     *
     * @param d el documento firmado.
     * @return el mismo documento.
     */
    public static Document sinReference(Document d) {
        Node r = d.getElementsByTagNameNS(DSIG, "Reference").item(0);
        r.getParentNode().removeChild(r);
        return d;
    }

    // ------------------------------------------------------------------ veredicto como texto

    /**
     * El mensaje de un código por su texto, si el código existe; si no, un texto que no puede salir de la librería.
     * Así la prueba compila y falla por aserción mientras el código no exista.
     *
     * @param codigo el código ({@code JBS-FIRMA-06}).
     * @return el mensaje.
     */
    public static String mensaje(String codigo) {
        return ErrorCode.byCode(codigo).map(c -> c.message()).orElse("<sin el código " + codigo + ">");
    }

    /**
     * La tupla esperada.
     *
     * @param valido  válido.
     * @param codigo  código, o {@code null}.
     * @param motivo  motivo, o {@code null}.
     * @param sujetos cantidad de sujetos.
     * @return la tupla como texto.
     */
    public static String tupla(boolean valido, String codigo, String motivo, int sujetos) {
        return valido + "|" + nz(codigo) + "|" + nz(motivo) + "|" + sujetos;
    }

    /**
     * La tupla del verificador, tolerando el código nulo.
     *
     * @param r el resultado.
     * @return la tupla como texto.
     */
    public static String tupla(SignatureResult r) {
        return tupla(r.valid(), r.code() == null ? null : r.code().getCode(), r.reason(), r.subjects().size());
    }

    /**
     * La tupla del veredicto de la fachada heredada.
     *
     * @param v el veredicto.
     * @return la tupla como texto.
     */
    public static String tupla(ValidezFirmaDigital v) {
        return tupla(v.isValido(), v.getCode(), v.getMotivoInvalidez(),
                v.getSujetosCertificado() == null ? -1 : v.getSujetosCertificado().size());
    }

    /**
     * La tupla del veredicto del cliente.
     *
     * @param v el veredicto.
     * @return la tupla como texto.
     */
    public static String tupla(SignatureVerification v) {
        return tupla(v.isValid(), v.getCode(), v.getReason(), v.getSubjects() == null ? -1 : v.getSubjects().size());
    }

    /**
     * La tupla de {@link SignatureVerifier#verify(String, String)} sobre el documento serializado.
     *
     * @param d el documento.
     * @return la tupla como texto.
     * @throws Exception si no se puede serializar o el verificador lanza.
     */
    public static String verificar(Node d) throws Exception {
        return tupla(SignatureVerifier.verify(texto(d), "XML"));
    }

    // ------------------------------------------------------------------ utilidades

    /**
     * Serializa el nodo como texto, sin declaración XML.
     *
     * @param n el nodo.
     * @return el XML.
     * @throws Exception si no se puede serializar.
     */
    public static String texto(Node n) throws Exception {
        Transformer t = TransformerFactory.newInstance().newTransformer();
        t.setOutputProperty(OutputKeys.OMIT_XML_DECLARATION, "yes");
        StringWriter w = new StringWriter();
        t.transform(new DOMSource(n), new StreamResult(w));
        return w.toString();
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static Document nuevo() throws Exception {
        DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
        f.setNamespaceAware(true);
        return f.newDocumentBuilder().newDocument();
    }

    /** {@code rDE} con su {@code DE} ({@code Id} registrado) y el emisor con la forma pedida; lo agrega a padre o como raíz. */
    private static Element rde(Document d, Node padre, String ns, String id, Emisor forma, String ruc, String dv) {
        Element rDE = d.createElementNS(ns, "rDE");
        if (padre == null) {
            d.appendChild(rDE);
        } else {
            padre.appendChild(rDE);
        }
        Element de = d.createElementNS(ns, "DE");
        de.setAttributeNS(null, "Id", id);
        de.setIdAttributeNS(null, "Id", true);
        rDE.appendChild(de);
        Element base = de;
        if (forma != Emisor.DIRECTO) {
            Element op = d.createElementNS(ns, "gDatGralOpe");
            de.appendChild(op);
            base = op;
        }
        Element gEmis = d.createElementNS(ns, "gEmis");
        base.appendChild(gEmis);
        if (forma != Emisor.SIN_RUC) {
            Element r = d.createElementNS(ns, "dRucEm");
            r.setTextContent(ruc);
            gEmis.appendChild(r);
        }
        if (forma != Emisor.SIN_DV) {
            Element v = d.createElementNS(ns, "dDVEmi");
            v.setTextContent(dv);
            gEmis.appendChild(v);
        }
        return rDE;
    }

    private static void firmar(Element padre, List<Element> conId, Opciones o) throws Exception {
        CertificateStore.Material m = propio();
        XMLSignatureFactory f = XMLSignatureFactory.getInstance("DOM");
        List<Reference> refs = new ArrayList<>();
        for (String uri : o.uris()) {
            List<Transform> ts = new ArrayList<>();
            for (String t : o.transformaciones()) {
                ts.add(transform(f, t));
            }
            refs.add(f.newReference(uri, f.newDigestMethod(o.digest(), null), ts, null, null));
        }
        SignedInfo si = f.newSignedInfo(
                f.newCanonicalizationMethod(CanonicalizationMethod.EXCLUSIVE, (C14NMethodParameterSpec) null),
                f.newSignatureMethod(o.metodo(), null), refs);
        KeyInfoFactory kf = f.getKeyInfoFactory();
        KeyInfo ki = switch (o.ki()) {
            case NORMAL -> kf.newKeyInfo(List.of(kf.newX509Data(List.of(m.certificate()))));
            case DOS_EN_UNO -> kf.newKeyInfo(List.of(kf.newX509Data(List.of(m.certificate(), empresaB().certificate()))));
            case DOS_X509DATA -> kf.newKeyInfo(List.of(kf.newX509Data(List.of(m.certificate())),
                    kf.newX509Data(List.of(empresaB().certificate()))));
            case SIN_CERT_SUBJECTNAME -> kf.newKeyInfo(List.of(kf.newX509Data(
                    List.of(m.certificate().getSubjectX500Principal().getName()))));
        };
        DOMSignContext ctx = new DOMSignContext(m.privateKey(), padre);
        if (o.prefijo() != null) {
            ctx.setDefaultNamespacePrefix(o.prefijo());
        }
        for (Element e : conId) {
            ctx.setIdAttributeNS(e, null, "Id");
        }
        f.newXMLSignature(si, ki).sign(ctx);
    }

    private static Transform transform(XMLSignatureFactory f, String uri) throws Exception {
        if (Transform.XPATH.equals(uri)) {
            return f.newTransform(uri, new XPathFilterParameterSpec("1"));
        }
        if (Transform.XSLT.equals(uri)) {
            Document x = nuevo();
            String xsl = "http://www.w3.org/1999/XSL/Transform";
            Element hoja = x.createElementNS(xsl, "xsl:stylesheet");
            hoja.setAttributeNS("http://www.w3.org/2000/xmlns/", "xmlns:xsl", xsl);
            hoja.setAttribute("version", "1.0");
            x.appendChild(hoja);
            Element plantilla = x.createElementNS(xsl, "xsl:template");
            plantilla.setAttribute("match", "/");
            hoja.appendChild(plantilla);
            Element copia = x.createElementNS(xsl, "xsl:copy-of");
            copia.setAttribute("select", ".");
            plantilla.appendChild(copia);
            return f.newTransform(uri, new XSLTTransformParameterSpec(new DOMStructure(hoja)));
        }
        return f.newTransform(uri, (TransformParameterSpec) null);
    }

    private static Element primerHijo(Node n) {
        for (Node c = n.getFirstChild(); c != null; c = c.getNextSibling()) {
            if (c instanceof Element e) {
                return e;
            }
        }
        return null;
    }
}
