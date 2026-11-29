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
import org.javabeanstack.sifen.internal.cert.CertificateStore;

import javax.xml.crypto.*;
import javax.xml.crypto.dsig.*;
import javax.xml.crypto.dsig.dom.DOMSignContext;
import javax.xml.crypto.dsig.keyinfo.KeyInfo;
import javax.xml.crypto.dsig.keyinfo.KeyInfoFactory;
import javax.xml.crypto.dsig.keyinfo.X509Data;
import javax.xml.crypto.dsig.spec.C14NMethodParameterSpec;
import javax.xml.crypto.dsig.spec.TransformParameterSpec;
import jakarta.xml.soap.SOAPElement;
import java.security.*;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Firma XML de un {@code rDE} o de un evento (plan JBSSIF, §7.2.5; I7-98).
 *
 * <p>Es la copia de {@code SignatureHelper.signDocument}, sin la búsqueda del material: firma el elemento con el
 * {@code Id} indicado, con RSA-SHA256, digest SHA-256, las transformaciones {@code ENVELOPED} y C14N exclusiva, y un
 * {@code KeyInfo} con un {@code X509Data} que lleva solo el certificado. La firma queda como hijo de
 * {@code signatureParentNode} y devuelve el {@code SignedInfo}, del que el QR lee el digest de la primera
 * {@code Reference}.</p>
 *
 * <p>No recibe la configuración ni busca el material en un estático: lo pide a una {@link MaterialSource}. La llama
 * <b>una sola vez</b> y en el mismo punto que hoy {@code SignatureHelper}: después de armar las transformaciones, la
 * {@code Reference} y el {@code SignedInfo}, y antes del {@code KeyInfo}, dentro del mismo {@code try}. Así el orden de
 * los errores no cambia: primero {@code JBS-FIRMA-02} de las transformaciones y después los del certificado. Una
 * {@link SifenException} de la fuente sale tal cual: ninguno de los dos {@code catch} la atrapa.</p>
 *
 * <p>La fábrica de firma y las transformaciones se crean en cada firma, sin estáticos (I10-14): los métodos de
 * instancia de {@code XMLSignatureFactory} no garantizan ser seguros entre hilos. Una falla al crear las
 * transformaciones es {@code JBS-FIRMA-02} y no se firma con transformaciones incompletas (E3-17). Su registro de
 * error sale con la categoría de esta clase (sexta excepción a la regla 1, I7-98).</p>
 */
public final class XmlSigner {
    private static final Logger LOGGER = LogManager.getLogger(XmlSigner.class);

    /**
     * Fuente del material de la clave con que se firma. {@link XmlSigner#sign} la llama una vez por firma.
     */
    @FunctionalInterface
    public interface MaterialSource {
        /**
         * Entrega el material.
         *
         * @return el material: el certificado y su clave privada.
         * @throws SifenException con el código de la configuración o del certificado si no se puede entregar.
         */
        CertificateStore.Material get() throws SifenException;
    }

    private XmlSigner() {
    }

    /** Fábrica de firma XML del proveedor DOM, nueva en cada llamada. */
    private static XMLSignatureFactory factory() {
        return XMLSignatureFactory.getInstance();
    }

    /** Transformaciones de la firma de SIFEN ({@code ENVELOPED} y C14N exclusiva). */
    private static List<Transform> transforms(XMLSignatureFactory f)
            throws NoSuchAlgorithmException, InvalidAlgorithmParameterException {
        List<Transform> t = new ArrayList<>(2);
        t.add(f.newTransform(Transform.ENVELOPED, (TransformParameterSpec) null));
        t.add(f.newTransform(CanonicalizationMethod.EXCLUSIVE, (TransformParameterSpec) null));
        return Collections.unmodifiableList(t);
    }

    /**
     * Firma el elemento con el {@code Id} indicado.
     *
     * @param signatureParentNode el elemento que recibe la firma como hijo.
     * @param signedNodeId        el {@code Id} del elemento firmado, sin {@code #}.
     * @param materialSource      la fuente del material; se llama una vez, después de armar el {@code SignedInfo}.
     * @return el {@code SignedInfo} de la firma.
     * @throws SifenException {@code JBS-FIRMA-02} si no se pueden crear las transformaciones o los métodos de la firma,
     *                        {@code JBS-FIRMA-03} si la firma falla, o la que lance la fuente del material.
     */
    public static SignedInfo sign(SOAPElement signatureParentNode, String signedNodeId, MaterialSource materialSource)
            throws SifenException {
        XMLSignatureFactory _xmlSignatureFactory = factory();
        List<Transform> transforms;
        try {
            transforms = transforms(_xmlSignatureFactory);
        } catch (NoSuchAlgorithmException | InvalidAlgorithmParameterException e) {
            // E3-17: no se imprime a stderr ni se firma con transformaciones incompletas.
            LOGGER.error("{} No se pueden crear las transformaciones de la firma: {}", ErrorCode.JBS_FIRMA_02.getCode(),
                    e.getClass().getName());
            throw SifenException.of(ErrorCode.JBS_FIRMA_02, "transformaciones de la firma: " + e.getClass().getName(), e);
        }
        try {
            Reference ref = _xmlSignatureFactory.newReference("#" + signedNodeId,
                    _xmlSignatureFactory.newDigestMethod(DigestMethod.SHA256, null),
                    transforms, null, null);

            SignedInfo signedInfo = _xmlSignatureFactory.newSignedInfo(
                    _xmlSignatureFactory.newCanonicalizationMethod(CanonicalizationMethod.EXCLUSIVE, (C14NMethodParameterSpec) null),
                    _xmlSignatureFactory.newSignatureMethod(Constants.RSA_SHA256, null),
                    Collections.singletonList(ref)
            );

            // I7-98: el material se pide acá, una vez, en el punto donde SignatureHelper hacía sus dos búsquedas.
            CertificateStore.Material material = materialSource.get();
            X509Certificate certificate = material.certificate();

            KeyInfoFactory keyInfoFactory = _xmlSignatureFactory.getKeyInfoFactory();
            X509Data x509Data = keyInfoFactory.newX509Data(Collections.singletonList(certificate));
            KeyInfo keyInfo = keyInfoFactory.newKeyInfo(Collections.singletonList(x509Data));

            XMLSignature signature = _xmlSignatureFactory.newXMLSignature(signedInfo, keyInfo);
            PrivateKey privateKey = material.privateKey();

            DOMSignContext signatureContext = new DOMSignContext(privateKey, signatureParentNode);
            signature.sign(signatureContext);

            return signedInfo;
        } catch (NoSuchAlgorithmException | InvalidAlgorithmParameterException e) {
            throw SifenException.of(ErrorCode.JBS_FIRMA_02, e.getClass().getName() + ": " + e.getMessage(), e);
        } catch (XMLSignatureException | MarshalException e) {
            throw SifenException.of(ErrorCode.JBS_FIRMA_03, e.getClass().getName() + ": " + e.getMessage(), e);
        }
    }
}
