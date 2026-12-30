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

import java.security.KeyPairGenerator;
import java.security.PublicKey;
import java.util.List;
import javax.xml.crypto.dsig.CanonicalizationMethod;
import javax.xml.crypto.dsig.DigestMethod;
import javax.xml.crypto.dsig.SignatureMethod;
import javax.xml.crypto.dsig.Transform;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Lo que admite la verificación de firma (plan JBSSIF, §7.3.2 recortado, controles 6 y 7, fila 6 de «Qué cambia»):
 * {@link SignaturePolicy}, clase del paquete sin estado, con sus cuatro métodos estáticos.
 *
 * <p>Clave RSA de 2048 bits o más (hallazgo (t), I7-233); métodos RSA-SHA256, RSA-SHA384 y RSA-SHA512; digest SHA-256,
 * SHA-384 y SHA-512; transformaciones: al menos una, con <i>enveloped</i> a lo sumo una vez y a lo sumo una C14N,
 * exclusiva o 1.0, sin comentarios (<i>enveloped</i> dejó de ser obligatoria con MKSIF, D158, E8-115). El orden
 * de las transformaciones no lo fija el diseño y no se prueba. Las claves se generan con {@link KeyPairGenerator}, sin
 * certificado.</p>
 */
public class SignaturePolicyTest {

    @ParameterizedTest(name = "{0} {1}")
    @CsvSource({"RSA, 1024, false", "RSA, 2048, true", "RSA, 4096, true", "EC, 256, false"})
    public void admitsKey(String algoritmo, int bits, boolean admitida) throws Exception {
        // Given
        KeyPairGenerator g = KeyPairGenerator.getInstance(algoritmo);
        g.initialize(bits);
        PublicKey clave = g.generateKeyPair().getPublic();

        // When / Then
        Assertions.assertEquals(admitida, SignaturePolicy.admitsKey(clave), algoritmo + " " + bits);
    }

    @Test
    public void admitsSignatureMethod() {
        Assertions.assertTrue(SignaturePolicy.admitsSignatureMethod(SignatureMethod.RSA_SHA256), "RSA-SHA256");
        Assertions.assertTrue(SignaturePolicy.admitsSignatureMethod(SignatureMethod.RSA_SHA384), "RSA-SHA384");
        Assertions.assertTrue(SignaturePolicy.admitsSignatureMethod(SignatureMethod.RSA_SHA512), "RSA-SHA512");
        Assertions.assertFalse(SignaturePolicy.admitsSignatureMethod(SignatureMethod.RSA_SHA1), "RSA-SHA1");
        Assertions.assertFalse(SignaturePolicy.admitsSignatureMethod(SignatureMethod.RSA_SHA224), "RSA-SHA224");
        Assertions.assertFalse(SignaturePolicy.admitsSignatureMethod(SignatureMethod.HMAC_SHA256), "HMAC-SHA256");
    }

    @Test
    public void admitsDigest() {
        Assertions.assertTrue(SignaturePolicy.admitsDigest(DigestMethod.SHA256), "SHA-256");
        Assertions.assertTrue(SignaturePolicy.admitsDigest(DigestMethod.SHA384), "SHA-384");
        Assertions.assertTrue(SignaturePolicy.admitsDigest(DigestMethod.SHA512), "SHA-512");
        Assertions.assertFalse(SignaturePolicy.admitsDigest(DigestMethod.SHA224), "SHA-224");
        Assertions.assertFalse(SignaturePolicy.admitsDigest(DigestMethod.SHA1), "SHA-1");
    }

    @Test
    public void admitsTransforms() {
        String env = Transform.ENVELOPED;
        String exc = CanonicalizationMethod.EXCLUSIVE;
        String inc = CanonicalizationMethod.INCLUSIVE;
        Assertions.assertTrue(SignaturePolicy.admitsTransforms(List.of(env, exc)), "enveloped + C14N exclusiva");
        Assertions.assertTrue(SignaturePolicy.admitsTransforms(List.of(env, inc)), "enveloped + C14N 1.0");
        Assertions.assertTrue(SignaturePolicy.admitsTransforms(List.of(env)), "enveloped sola");
        Assertions.assertTrue(SignaturePolicy.admitsTransforms(List.of(exc)), "C14N exclusiva sola");
        Assertions.assertTrue(SignaturePolicy.admitsTransforms(List.of(inc)), "C14N 1.0 sola");
        Assertions.assertFalse(SignaturePolicy.admitsTransforms(List.of(env, env, exc)), "enveloped dos veces");
        Assertions.assertFalse(SignaturePolicy.admitsTransforms(
                List.of(env, CanonicalizationMethod.EXCLUSIVE_WITH_COMMENTS)), "C14N exclusiva con comentarios");
        Assertions.assertFalse(SignaturePolicy.admitsTransforms(
                List.of(env, CanonicalizationMethod.INCLUSIVE_WITH_COMMENTS)), "C14N 1.0 con comentarios");
        Assertions.assertFalse(SignaturePolicy.admitsTransforms(List.of(env, Transform.XPATH)), "XPath");
        Assertions.assertFalse(SignaturePolicy.admitsTransforms(List.of(env, Transform.XSLT)), "XSLT");
        Assertions.assertFalse(SignaturePolicy.admitsTransforms(List.of(env, Transform.BASE64)), "Base64");
        Assertions.assertFalse(SignaturePolicy.admitsTransforms(List.of(env, exc, inc)), "dos C14N");
        Assertions.assertFalse(SignaturePolicy.admitsTransforms(List.of()), "ninguna");
        Assertions.assertFalse(SignaturePolicy.admitsTransforms(null), "null");
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {Transform.XPATH, Transform.XPATH2, Transform.XSLT, Transform.BASE64,
            CanonicalizationMethod.EXCLUSIVE_WITH_COMMENTS, CanonicalizationMethod.INCLUSIVE_WITH_COMMENTS,
            "urn:prueba:desconocida"})
    public void rejectsNotAdmittedTransformWithoutEnveloped(String noAdmitida) {
        // Given: sin enveloped, que es optativa (MKSIF, D158)
        String exc = CanonicalizationMethod.EXCLUSIVE;

        // When / Then: sola, antes o después de una C14N admitida, no se admite
        Assertions.assertFalse(SignaturePolicy.admitsTransforms(List.of(noAdmitida)), "sola");
        Assertions.assertFalse(SignaturePolicy.admitsTransforms(List.of(noAdmitida, exc)), "antes de la C14N");
        Assertions.assertFalse(SignaturePolicy.admitsTransforms(List.of(exc, noAdmitida)), "después de la C14N");
    }

    @Test
    public void rejectsTwoC14nWithoutEnveloped() {
        String exc = CanonicalizationMethod.EXCLUSIVE;
        String inc = CanonicalizationMethod.INCLUSIVE;
        Assertions.assertFalse(SignaturePolicy.admitsTransforms(List.of(exc, exc)), "la misma dos veces");
        Assertions.assertFalse(SignaturePolicy.admitsTransforms(List.of(exc, inc)), "una de cada una");
    }
}
