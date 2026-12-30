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

import java.security.PublicKey;
import java.security.interfaces.RSAPublicKey;
import java.util.List;
import javax.xml.crypto.dsig.CanonicalizationMethod;
import javax.xml.crypto.dsig.DigestMethod;
import javax.xml.crypto.dsig.SignatureMethod;
import javax.xml.crypto.dsig.Transform;

/**
 * Lo que admite la verificación de firma (plan JBSSIF, §7.3.2, controles 6 y 7; E3-08 en su parte de integridad,
 * I7-10). Sin estado: cuatro preguntas sobre algoritmos y claves que {@link SignatureVerifier} hace sobre la firma
 * ya leída.
 *
 * <ul>
 *   <li>clave RSA de 2048 bits o más;</li>
 *   <li>método de firma RSA-SHA256, RSA-SHA384 o RSA-SHA512;</li>
 *   <li>digest de la {@code Reference} SHA-256, SHA-384 o SHA-512;</li>
 *   <li>transformaciones de la {@code Reference}: al menos una, con <i>enveloped</i> a lo sumo una vez y a lo sumo
 *       una C14N, exclusiva o 1.0, sin comentarios; ninguna otra. La C14N es optativa: sin ella, al validar el JDK
 *       canoniza el conjunto de nodos con C14N 1.0 sin comentarios. El orden no se controla.</li>
 * </ul>
 *
 * <p><i>Enveloped</i> también es optativa (plan MKSIF, D158, E8-115; antes era obligatoria): hay emisores que firman solo
 * con la C14N. Esa transformación quita del contenido firmado la propia firma que se verifica, y
 * {@link SignatureVerifier} ya exige que esa firma sea hija directa del {@code rDE} (control 3) y que la
 * {@code Reference} apunte al {@code DE} (control 6): la firma nunca está dentro de lo firmado, así que con o sin
 * <i>enveloped</i> se verifican los mismos bytes. Otra {@code Signature} que estuviera dentro del {@code DE} entra en el
 * digest en los dos casos.</p>
 *
 * <p>Es la única defensa contra XPath y Base64, que el JDK no corta; contra XSLT es la segunda, detrás de la validación
 * segura del JDK. SHA-1 y RSA-SHA1 los corta antes el JDK, al leer la firma (I7-236).</p>
 */
final class SignaturePolicy {

    private SignaturePolicy() {
    }

    /**
     * Si la clave sirve para verificar: RSA de 2048 bits o más.
     *
     * @param key la clave pública del certificado de la firma; {@code null} no se admite.
     * @return {@code true} si se admite.
     */
    static boolean admitsKey(PublicKey key) {
        return key instanceof RSAPublicKey rsa && rsa.getModulus().bitLength() >= 2048;
    }

    /**
     * Si el método de firma se admite: RSA-SHA256, RSA-SHA384 o RSA-SHA512.
     *
     * @param algorithm el URI del método de firma del {@code SignedInfo}.
     * @return {@code true} si se admite.
     */
    static boolean admitsSignatureMethod(String algorithm) {
        return SignatureMethod.RSA_SHA256.equals(algorithm) || SignatureMethod.RSA_SHA384.equals(algorithm)
                || SignatureMethod.RSA_SHA512.equals(algorithm);
    }

    /**
     * Si el digest de la {@code Reference} se admite: SHA-256, SHA-384 o SHA-512.
     *
     * @param algorithm el URI del método de digest.
     * @return {@code true} si se admite.
     */
    static boolean admitsDigest(String algorithm) {
        return DigestMethod.SHA256.equals(algorithm) || DigestMethod.SHA384.equals(algorithm)
                || DigestMethod.SHA512.equals(algorithm);
    }

    /**
     * Si las transformaciones de la {@code Reference} se admiten: al menos una, con <i>enveloped</i> a lo sumo una vez y
     * a lo sumo una C14N, exclusiva o 1.0, sin comentarios; ninguna otra.
     *
     * @param algorithms los URI de las transformaciones, en el orden de la {@code Reference}; {@code null} o
     *                   vacía no se admite.
     * @return {@code true} si se admiten.
     */
    static boolean admitsTransforms(List<String> algorithms) {
        if (algorithms == null) {
            return false;
        }
        int enveloped = 0;
        int c14n = 0;
        for (String algorithm : algorithms) {
            if (Transform.ENVELOPED.equals(algorithm)) {
                enveloped++;
            } else if (CanonicalizationMethod.EXCLUSIVE.equals(algorithm)
                    || CanonicalizationMethod.INCLUSIVE.equals(algorithm)) {
                c14n++;
            } else {
                return false;
            }
        }
        return enveloped <= 1 && c14n <= 1 && enveloped + c14n > 0;
    }
}
