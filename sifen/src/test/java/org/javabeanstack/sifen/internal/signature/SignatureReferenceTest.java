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

import java.util.List;
import java.util.stream.Stream;
import javax.xml.crypto.dsig.CanonicalizationMethod;
import javax.xml.crypto.dsig.DigestMethod;
import javax.xml.crypto.dsig.Transform;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.w3c.dom.Document;
import org.w3c.dom.Node;

/**
 * La {@code Reference} de la firma (plan JBSSIF, §7.3.2 recortado, control 6; E3-08 en su parte de integridad): una
 * sola, a {@code #} más el {@code Id} del {@code DE}; al menos una transformación, con <i>enveloped</i> a lo sumo
 * una vez y a lo sumo una C14N, exclusiva o 1.0, sin comentarios (MKSIF, D158, E8-115); digest SHA-256, SHA-384 o
 * SHA-512. Lo que no cumple da {@code JBS-FIRMA-07} con los sujetos; lo que el JDK corta al leer la firma (sin
 * {@code Reference}, SHA-1) da «Ocurrió un error…» sin código.
 *
 * <p>Cada caso compara la tupla (válido, código, motivo, cantidad de sujetos) de {@link SignatureVerifier} con la
 * esperada después de §7.3.2; el código se compara como texto. Los documentos se arman con {@link FirmaArmada}.</p>
 */
public class SignatureReferenceTest {

    private static String firma07() {
        return FirmaArmada.tupla(false, FirmaArmada.FIRMA_07, FirmaArmada.mensaje(FirmaArmada.FIRMA_07), 2);
    }

    private static String valido() {
        return FirmaArmada.tupla(true, null, null, 2);
    }

    private static String invalida() {
        return FirmaArmada.tupla(false, null, FirmaArmada.INV, 2);
    }

    private static String ilegible() {
        return FirmaArmada.tupla(false, null, FirmaArmada.ERR, 0);
    }

    @Test
    public void twoReferencesAreInvalidWithFirma07() throws Exception {
        // Given: dos Reference, las dos al Id del DE
        Document d = FirmaArmada.firmado(FirmaArmada.Opciones.normal()
                .uris(List.of("#" + FirmaArmada.ID, "#" + FirmaArmada.ID)));

        // When / Then
        Assertions.assertEquals(firma07(), FirmaArmada.verificar(d));
    }

    @Test
    public void twoReferencesWithoutEnvelopedAreInvalidWithFirma07() throws Exception {
        // Given: dos Reference al Id del DE, las dos solo con C14N exclusiva (MKSIF, CA8-17c)
        Document d = FirmaArmada.firmado(FirmaArmada.Opciones.normal()
                .transformaciones(List.of(CanonicalizationMethod.EXCLUSIVE))
                .uris(List.of("#" + FirmaArmada.ID, "#" + FirmaArmada.ID)));

        // When / Then
        Assertions.assertEquals(firma07(), FirmaArmada.verificar(d));
    }

    @Test
    public void emptyUriIsInvalidWithFirma07() throws Exception {
        // Given: URI vacía, firmada sobre el DOM releído (I7-237)
        Document d = FirmaArmada.firmadoReleido(FirmaArmada.Opciones.normal().uris(List.of("")));

        // When / Then
        Assertions.assertEquals(firma07(), FirmaArmada.verificar(d));
    }

    @Test
    public void uriToAnotherIdIsInvalidWithFirma07() throws Exception {
        // Given: la Reference apunta a un gOtro hermano del DE
        Document d = FirmaArmada.firmadoConOtroId();

        // When / Then
        Assertions.assertEquals(firma07(), FirmaArmada.verificar(d));
    }

    @Test
    public void withoutReferenceIsInvalid() throws Exception {
        // Given: la Reference se quita después de firmar; el JDK no lee esa firma
        Document d = FirmaArmada.sinReference(FirmaArmada.firmado(FirmaArmada.Opciones.normal()));

        // When / Then
        Assertions.assertEquals(ilegible(), FirmaArmada.verificar(d));
    }

    static Stream<Arguments> transformaciones() {
        return Stream.of(
                Arguments.of("enveloped + C14N exclusiva", List.of(Transform.ENVELOPED, CanonicalizationMethod.EXCLUSIVE),
                        "80123456", "5", true),
                Arguments.of("enveloped + C14N 1.0", List.of(Transform.ENVELOPED, CanonicalizationMethod.INCLUSIVE),
                        "80123456", "5", true),
                Arguments.of("enveloped sola", List.of(Transform.ENVELOPED), "80123456", "5", true),
                // MKSIF, D158 (E8-115): la firma está al lado del DE, así que enveloped no cambia lo que se verifica
                Arguments.of("C14N exclusiva sola", List.of(CanonicalizationMethod.EXCLUSIVE), "80123456", "5", true),
                Arguments.of("C14N 1.0 sola", List.of(CanonicalizationMethod.INCLUSIVE), "80123456", "5", true),
                Arguments.of("ninguna", List.of(), "80123456", "5", false),
                Arguments.of("dos C14N sin enveloped",
                        List.of(CanonicalizationMethod.EXCLUSIVE, CanonicalizationMethod.INCLUSIVE),
                        "80123456", "5", false),
                Arguments.of("XPath sola", List.of(Transform.XPATH), "80123456", "5", false),
                Arguments.of("XPath + C14N exclusiva", List.of(Transform.XPATH, CanonicalizationMethod.EXCLUSIVE),
                        "80123456", "5", false),
                Arguments.of("XSLT sola", List.of(Transform.XSLT), "80123456", "5", false),
                Arguments.of("enveloped dos veces",
                        List.of(Transform.ENVELOPED, Transform.ENVELOPED, CanonicalizationMethod.EXCLUSIVE),
                        "80123456", "5", false),
                Arguments.of("C14N exclusiva con comentarios",
                        List.of(Transform.ENVELOPED, CanonicalizationMethod.EXCLUSIVE_WITH_COMMENTS), "80123456", "5", false),
                Arguments.of("C14N 1.0 con comentarios",
                        List.of(Transform.ENVELOPED, CanonicalizationMethod.INCLUSIVE_WITH_COMMENTS), "80123456", "5", false),
                Arguments.of("XPath", List.of(Transform.ENVELOPED, Transform.XPATH, CanonicalizationMethod.EXCLUSIVE),
                        "80123456", "5", false),
                Arguments.of("XSLT", List.of(Transform.ENVELOPED, Transform.XSLT), "80123456", "5", false),
                // I7-238: con Base64 el texto del DE tiene que ser base64 válido para poder firmar («80123456»)
                Arguments.of("Base64", List.of(Transform.ENVELOPED, Transform.BASE64), "8012345", "6", false));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("transformaciones")
    public void transforms(String caso, List<String> transformaciones, String ruc, String dv, boolean admitida)
            throws Exception {
        // Given
        Document d = FirmaArmada.firmado(FirmaArmada.Emisor.CAMINO, ruc, dv,
                FirmaArmada.Opciones.normal().transformaciones(transformaciones));

        // When
        String tupla = FirmaArmada.verificar(d);

        // Then
        Assertions.assertEquals(admitida ? valido() : firma07(), tupla, caso);
    }

    static Stream<Arguments> transformacionesAdmitidas() {
        return Stream.of(
                Arguments.of("enveloped + C14N exclusiva",
                        List.of(Transform.ENVELOPED, CanonicalizationMethod.EXCLUSIVE)),
                Arguments.of("enveloped sola", List.of(Transform.ENVELOPED)),
                Arguments.of("C14N exclusiva sola", List.of(CanonicalizationMethod.EXCLUSIVE)),
                Arguments.of("C14N 1.0 sola", List.of(CanonicalizationMethod.INCLUSIVE)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("transformacionesAdmitidas")
    public void alteredDocumentIsInvalid(String caso, List<String> transformaciones) throws Exception {
        // Given: un dato del DE cambiado después de firmar
        Document d = FirmaArmada.firmado(FirmaArmada.Opciones.normal().transformaciones(transformaciones));
        d.getElementsByTagNameNS(FirmaArmada.SIFEN, "dDVEmi").item(0).setTextContent("4");

        // When / Then: llega a validar y la firma no da
        Assertions.assertEquals(invalida(), FirmaArmada.verificar(d), caso);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("transformacionesAdmitidas")
    public void signatureAddedInsideDeIsInvalid(String caso, List<String> transformaciones) throws Exception {
        // Given: una copia de la firma agregada dentro del DE después de firmar; enveloped quita solo la firma que se
        // verifica, así que la copia entra en el digest con y sin enveloped
        Document d = FirmaArmada.firmado(FirmaArmada.Opciones.normal().transformaciones(transformaciones));
        Node firma = d.getElementsByTagNameNS(FirmaArmada.DSIG, "Signature").item(0);
        d.getElementsByTagNameNS(FirmaArmada.SIFEN, "DE").item(0).appendChild(firma.cloneNode(true));

        // When / Then
        Assertions.assertEquals(invalida(), FirmaArmada.verificar(d), caso);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("transformacionesAdmitidas")
    public void fakeDeWithTheSameIdIsInvalid(String caso, List<String> transformaciones) throws Exception {
        // Given: un DE falso, con otro emisor y el mismo Id, delante del firmado
        Document d = FirmaArmada.conDeFalsoDelante(
                FirmaArmada.Opciones.normal().transformaciones(transformaciones), FirmaArmada.ID);

        // When / Then: la Reference resuelve al DE que se lee, el falso, y el digest no da
        Assertions.assertEquals(invalida(), FirmaArmada.verificar(d), caso);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("transformacionesAdmitidas")
    public void fakeDeWithAnotherIdIsInvalidWithFirma07(String caso, List<String> transformaciones) throws Exception {
        // Given: un DE falso, con otro emisor y otro Id, delante del firmado
        Document d = FirmaArmada.conDeFalsoDelante(
                FirmaArmada.Opciones.normal().transformaciones(transformaciones), "de-falso");

        // When / Then: la Reference no es al Id del DE que se lee
        Assertions.assertEquals(firma07(), FirmaArmada.verificar(d), caso);
    }

    static Stream<Arguments> digestsDeLaReference() {
        return Stream.of(
                Arguments.of("SHA-256", DigestMethod.SHA256, valido()),
                Arguments.of("SHA-384", DigestMethod.SHA384, valido()),
                Arguments.of("SHA-512", DigestMethod.SHA512, valido()),
                Arguments.of("SHA-224", DigestMethod.SHA224, firma07()),
                // el JDK no lee una firma con digest SHA-1 (validación segura)
                Arguments.of("SHA-1", DigestMethod.SHA1, ilegible()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("digestsDeLaReference")
    public void digests(String caso, String digest, String esperada) throws Exception {
        // Given
        Document d = FirmaArmada.firmado(FirmaArmada.Opciones.normal().digest(digest));

        // When / Then
        Assertions.assertEquals(esperada, FirmaArmada.verificar(d), caso);
    }
}
