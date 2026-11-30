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
package org.javabeanstack.sifen.internal.facade;

import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.validation.ConfigValidator;
import org.javabeanstack.sifen.core.validation.DEValidator;
import org.javabeanstack.sifen.core.validation.ValidationMessages;
import org.javabeanstack.sifen.internal.calc.CdcCalculator;
import org.javabeanstack.sifen.internal.calc.QrLinkCalculator;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.internal.cert.CertificateStore;
import org.javabeanstack.sifen.internal.request.SoapHelper;
import org.javabeanstack.sifen.internal.http.TlsContext;
import org.javabeanstack.sifen.internal.request.ReqRecDe;
import org.javabeanstack.sifen.internal.signature.XmlSigner;
import org.javabeanstack.sifen.internal.util.ResponseUtil;
import org.javabeanstack.sifen.internal.xml.DEXml;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.javabeanstack.sifen.internal.xml.XmlText;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import javax.xml.crypto.dsig.Reference;
import javax.xml.crypto.dsig.SignedInfo;
import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;
import jakarta.xml.soap.SOAPMessage;

/**
 * Armado del Documento Electrónico (plan JBSSIF, Fase 7, §7.2.6; I7-115, I7-121, I7-123): validar, calcular el CDC,
 * escribir, firmar y armar el QR, en ese orden y con los mismos errores que el modelo.
 *
 * <p><b>Qué entradas validan.</b> Solo {@link #generate} y {@link #sign}: configuración y certificado, contenido y
 * coherencia del DE con el certificado, cuando la validación previa está activa. {@link #envelope} y los dos
 * {@code assemble} solo arman: por ahí llega el envío, que ya validó en la fachada.</p>
 *
 * <p><b>El orden del armado</b> ({@link #assemble(DocumentoElectronico, GenerationCtx, SOAPElement, SifenConfig, String)}):
 * borra el {@code rDE} firmado que se conservaba, abre el {@code rDE}, asigna el CDC con
 * {@code obtenerCDC(String)}, escribe el {@code DE} y sus grupos, firma, calcula el enlace del QR y lo entrega al
 * modelo, y escribe {@code gCamFuFD}. La escritura está en {@link DEXml}, en tres tramos, porque el CDC, la firma y el QR
 * van entre ellos. El cálculo de los importes lo pide cada clase {@code Xml} en el punto donde escribe (Q56 (a)).</p>
 *
 * <p><b>Cómo vuelve el resultado al modelo.</b> Por los setters públicos ({@code setId}, {@code setEnlaceQR}) y, lo que
 * no tiene setter ({@code dDVId}, {@code signedXml}), por la base ({@code internalStore}; D60).</p>
 *
 * <p>No traduce ni registra errores: eso lo hace {@code Operations.execute} en la operación pública que llama. Sin
 * estado: solo métodos estáticos.</p>
 */
public final class DEPipeline {

    private DEPipeline() {
    }

    /**
     * Genera el XML del documento dentro del sobre {@code rEnviDe}, con {@code dId} 1. Valida antes de armar, según
     * {@link SifenConfig#isPreValidationEnabled()}, y serializa el mensaje sin los espacios entre etiquetas.
     *
     * @param de            el documento.
     * @param generationCtx el contexto de generación.
     * @param sifenConfig   la configuración.
     * @return el XML; nunca {@code null}.
     * @throws SifenException {@code JBS-CFG-01} sin configuración; {@code SifenValidationException} si la validación
     *                        previa falla; {@code JBS-INT-01} si SAAJ no puede armar el mensaje; o lo que lance el
     *                        armado.
     */
    public static String generate(DocumentoElectronico de, GenerationCtx generationCtx, SifenConfig sifenConfig)
            throws SifenException {
        validate(de, generationCtx, sifenConfig);
        try {
            SOAPMessage message = envelope(de, generationCtx, 1, sifenConfig);
            return ResponseUtil.getXmlFromMessage(message, true);
        } catch (SOAPException e) {
            throw SifenException.of(ErrorCode.JBS_INT_01, "Se produjo un error al generar el XML: "
                    + e.getClass().getName() + ": " + e.getMessage(), e);
        }
    }

    /**
     * Arma el {@code rDE}, lo firma una vez y devuelve su XML, sin sobre ni {@code dId}: el texto es exactamente el que
     * se firmó. Lo conserva en el modelo, que lo devuelve con {@code getSignedXml()}.
     *
     * <p>Con la configuración nula lanza {@code JBS-CFG-01} antes de todo. Arma el contexto de generación desde la
     * configuración y después valida, como {@link #generate}. El {@code rDE} se arma dentro de un contenedor
     * {@code xDE} sin espacio de nombres, y el {@code rDE} declara el suyo.</p>
     *
     * @param de          el documento.
     * @param sifenConfig la configuración, con el certificado, el CSC y el ambiente.
     * @return el {@code rDE} firmado (UTF-8, sin declaración XML).
     * @throws SifenException {@code JBS-CFG-01} sin configuración; {@code SifenValidationException} si la validación
     *                        previa falla; {@code JBS-INT-01} si SAAJ no puede armar el mensaje o el {@code rDE} no
     *                        quedó en el contenedor; {@code JBS-FIRMA-*} si falla la firma o el QR.
     */
    public static String sign(DocumentoElectronico de, SifenConfig sifenConfig) throws SifenException {
        if (sifenConfig == null) {
            ConfigValidator.standard().require(null);   // JBS-CFG-01
        }
        GenerationCtx ctx = GenerationCtx.getDefaultFromConfig(sifenConfig);
        validate(de, ctx, sifenConfig);
        try {
            SOAPMessage message = SoapHelper.createSoapMessage();
            // contenedor sin espacio de nombres (como el rLoteDE del lote): el rDE declara el suyo
            SOAPElement contenedor = message.getSOAPBody().addChildElement("xDE");
            assemble(de, ctx, contenedor, sifenConfig);
            Element rDE = null;
            for (Node n = contenedor.getFirstChild(); n != null && rDE == null; n = n.getNextSibling()) {
                if (n instanceof Element e && "rDE".equals(e.getLocalName())) {
                    rDE = e;
                }
            }
            if (rDE == null) {
                throw SifenException.of(ErrorCode.JBS_INT_01, "setupDE no dejó el rDE en el contenedor", null);
            }
            String xml = XmlText.serialize(rDE);
            de.internalStore("signedXml", xml);
            return xml;
        } catch (SOAPException e) {
            throw SifenException.of(ErrorCode.JBS_INT_01, "Se produjo un error al armar el rDE: "
                    + e.getClass().getName() + ": " + e.getMessage(), e);
        }
    }

    /**
     * Arma el mensaje SOAP del envío de un documento: el sobre {@code rEnviDe}, con el {@code dId} y el {@code xDE} que
     * recibe el {@code rDE} armado y firmado. No valida.
     *
     * @param de            el documento.
     * @param generationCtx el contexto de generación.
     * @param dId           el identificador del envío.
     * @param sifenConfig   la configuración.
     * @return el mensaje.
     * @throws SOAPException  si SAAJ no puede crear el mensaje o un elemento.
     * @throws SifenException lo que lance el armado.
     */
    public static SOAPMessage envelope(DocumentoElectronico de, GenerationCtx generationCtx, long dId,
                                       SifenConfig sifenConfig) throws SOAPException, SifenException {
        // el sobre rEnviDe se arma en un solo lugar de internal.request (§7.2.7, I7-123)
        ReqRecDe.Envelope envelope = ReqRecDe.envelope(dId);
        assemble(de, generationCtx, envelope.xDE(), sifenConfig);

        return envelope.message();
    }

    /**
     * Calcula el CDC con {@link #computeCdc} y arma el {@code rDE} con ese CDC, en {@code parentNode}. No valida. Si el
     * cálculo falla, el modelo queda como estaba.
     *
     * @param de            el documento.
     * @param generationCtx el contexto de generación.
     * @param parentNode    el elemento que recibe el {@code rDE}.
     * @param sifenConfig   la configuración.
     * @throws SOAPException  si SAAJ no puede crear un elemento.
     * @throws SifenException si falta un dato del CDC, o lo que lance el armado.
     */
    public static void assemble(DocumentoElectronico de, GenerationCtx generationCtx, SOAPElement parentNode,
                                SifenConfig sifenConfig) throws SOAPException, SifenException {
        assemble(de, generationCtx, parentNode, sifenConfig, computeCdc(de));
    }

    /**
     * Arma y firma el {@code rDE} en {@code parentNode}, con el CDC recibido. No valida. En este orden:
     * <ol>
     * <li>borra del modelo el {@code rDE} firmado que se conservaba: una firma nueva lo invalida;</li>
     * <li>abre el {@code rDE} ({@link DEXml#openRDE});</li>
     * <li>asigna el CDC con {@code de.obtenerCDC(receivedCDC)};</li>
     * <li>escribe el {@code DE} y sus grupos ({@link DEXml#write});</li>
     * <li>firma el {@code DE} con {@link XmlSigner#sign}, con el material de la configuración;</li>
     * <li>calcula el enlace del QR desde la firma y lo entrega con {@code setEnlaceQR}; una
     * {@code RuntimeException} en este paso da {@code JBS-FIRMA-04} «QR: &lt;clase&gt;»;</li>
     * <li>escribe {@code gCamFuFD} con ese enlace ({@link DEXml#writeQR}).</li>
     * </ol>
     * Si falla un paso, lo ya escrito queda en {@code parentNode} y lo ya entregado, en el modelo.
     *
     * @param de            el documento.
     * @param generationCtx el contexto de generación.
     * @param parentNode    el elemento que recibe el {@code rDE}.
     * @param sifenConfig   la configuración, con el certificado y el CSC.
     * @param receivedCDC   el CDC que se asigna al documento.
     * @throws SOAPException  si SAAJ no puede crear un elemento.
     * @throws SifenException {@code JBS-FIRMA-*} si falla la firma o el QR, o lo que lance la escritura.
     */
    public static void assemble(DocumentoElectronico de, GenerationCtx generationCtx, SOAPElement parentNode,
                                SifenConfig sifenConfig, String receivedCDC) throws SOAPException, SifenException {
        XmlOut out = new XmlOut();
        // §4.1: una firma nueva invalida el rDE firmado que se conservaba
        de.internalStore("signedXml", null);

        SOAPElement rDE = DEXml.openRDE(parentNode, out);

        de.obtenerCDC(receivedCDC);

        DEXml.write(de, rDE, out);

        // Firma Digital del XML
        SignedInfo signedInfo = XmlSigner.sign(rDE, de.getId(), materialSource(sifenConfig));

        // Preparación de la URL del QR (§3.8: una falla es JBS-FIRMA-04, no una excepción cruda)
        String enlaceQR;
        try {
            enlaceQR = qrLink(de, signedInfo, sifenConfig);
            de.setEnlaceQR(enlaceQR);
        } catch (RuntimeException e) {
            throw SifenException.of(ErrorCode.JBS_FIRMA_04, "QR: " + e.getClass().getName(), e);
        }
        DEXml.writeQR(rDE, enlaceQR, out);
    }

    /**
     * Calcula el CDC del documento con {@link CdcCalculator#compute}, guarda el dígito verificador ({@code dDVId}) en la
     * base y después el {@code Id} con {@code setId}.
     *
     * @param de el documento.
     * @return el CDC calculado.
     * @throws SifenException si falta alguno de los datos del CDC.
     */
    public static String computeCdc(DocumentoElectronico de) throws SifenException {
        CdcCalculator.Cdc cdc = CdcCalculator.compute(de);

        // Se setean los valores generados en sus lugares correspondientes dentro del documento
        de.internalStore("dDVId", cdc.dv());
        de.setId(cdc.id());

        return cdc.id();
    }

    /**
     * Lee un XML en el documento, con {@link DEXml#read(String, DocumentoElectronico)}. No calcula el CDC.
     *
     * @param xml el XML.
     * @param de  el documento que se carga.
     * @throws SifenException {@code JBS-XML-01}, {@code JBS-XML-02} o {@code JBS-XML-03}, o lo que lance la lectura de
     *                        un hijo.
     */
    public static void read(String xml, DocumentoElectronico de) throws SifenException {
        DEXml.read(xml, de);
    }

    /**
     * La fuente del material de la firma, la misma para el DE y para los eventos (I7-98). En cada firma hace las dos
     * búsquedas de siempre, en el mismo orden: primero comprueba la configuración del certificado, con sus códigos, y
     * busca el material ({@code keyStore()}); después lo vuelve a buscar y lo entrega. Desde §7.2.7 está acá, en el
     * motor (antes, en {@code SSLContextHelper}, que se retiró). El almacén es el de la configuración
     * ({@link CertificateStore#of(SifenConfig)}, §7.2.7, Q63 (a)): los pipelines lo encuentran por la que reciben.
     *
     * @param sifenConfig la configuración.
     * @return la fuente; {@link XmlSigner#sign} la llama una vez por firma.
     */
    static XmlSigner.MaterialSource materialSource(SifenConfig sifenConfig) {
        return () -> {
            requireCertificateConfiguration(sifenConfig);
            TlsContext.requireMaterial(CertificateStore.of(sifenConfig), sifenConfig).keyStore();
            return TlsContext.requireMaterial(CertificateStore.of(sifenConfig), sifenConfig);
        };
    }

    /**
     * Sin certificado de cliente configurado no hay clave para firmar: lanza la lista completa de la configuración
     * ({@code JBS-CFG-*}, {@code JBS-CERT-*}) o, si las reglas pertinentes están desactivadas, la que explica por qué
     * no hay clave ({@code JBS-CFG-12}, {@code JBS-CERT-13}, {@code JBS-CERT-01} o {@code JBS-CERT-04}).
     */
    private static void requireCertificateConfiguration(SifenConfig sifenConfig) throws SifenException {
        if (!TlsContext.isClientCertificateConfigured(sifenConfig)) {
            // §3.8: la lista completa de la configuración (i101) con el código de cada regla; si las
            // reglas pertinentes están desactivadas, la que explica por qué no hay clave para firmar.
            ConfigValidator.standard().require(sifenConfig);
            String codigo = !sifenConfig.isUseClientCertificate() ? "JBS-CFG-12"
                    : sifenConfig.getClientCertificateType() != SifenConfig.ClientCertificateType.PFX ? "JBS-CERT-13"
                    : sifenConfig.getClientCertificate() == null ? "JBS-CERT-01" : "JBS-CERT-04";
            throw SifenException.ofRule(codigo, ValidationMessages.message(codigo, "—"),
                    "Configuración del certificado no establecida. No se puede obtener la clave para la firma.", null);
        }
    }

    /**
     * Configuración presente y validación previa (plan JBSSIF, §3.5, D20; §3.7, D33 Parte B): sin configuración,
     * {@code JBS-CFG-01}; con la validación previa activa, tres etapas sin mezclar resultados, que lanzan la primera
     * con errores: configuración y certificado, contenido del DE y coherencia del DE con el certificado
     * ({@code JBS-CERT-11}). Con la validación previa apagada no valida.
     */
    private static void validate(DocumentoElectronico de, GenerationCtx generationCtx, SifenConfig sifenConfig)
            throws SifenException {
        if (sifenConfig == null) {
            // §3.8: JBS-CFG-01 (antes i101 con texto libre)
            ConfigValidator.standard().require(null);
        }
        if (sifenConfig.isPreValidationEnabled()) {
            ConfigValidator.standard().require(sifenConfig);
            DEValidator.standard().validate(de, generationCtx).throwIfInvalid();
            ConfigValidator.standard().requireConsistency(de, sifenConfig);
        }
    }

    /**
     * Enlace del QR desde la firma: el {@code DigestValue} de la primera {@code Reference} y, de la configuración, el
     * identificador del CSC, el CSC y la URL de consulta, en ese orden, con {@link QrLinkCalculator#link}.
     */
    private static String qrLink(DocumentoElectronico de, SignedInfo signedInfo, SifenConfig sifenConfig) {
        byte[] digestValue = ((Reference) signedInfo.getReferences().get(0)).getDigestValue();
        return QrLinkCalculator.link(de, digestValue, sifenConfig.getCscId(), sifenConfig.getCsc(),
                sifenConfig.getQRQueryUrl());
    }
}
