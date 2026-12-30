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
import javax.xml.crypto.dsig.CanonicalizationMethod;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;

/**
 * Dónde está la firma (plan JBSSIF, §7.3.2 recortado, controles 1 a 3; M7-52): una {@code Signature} de XML-DSig, con
 * o sin prefijo, única hija directa del {@code rDE} del {@code DE}. Fuera de ahí, o repetida, da {@code JBS-FIRMA-07}
 * sin sujetos; sin el espacio de nombres de XML-DSig no es una firma. Un evento (sin {@code DE}) conserva su veredicto
 * de hoy, y en un lote se verifica el primer {@code rDE} (hallazgo (u), M7-99).
 *
 * <p>Cada caso compara la tupla (válido, código, motivo, cantidad de sujetos) de {@link SignatureVerifier} con la
 * esperada después de §7.3.2; el código se compara como texto. Los documentos se arman con {@link FirmaArmada}.</p>
 */
public class SignaturePlacementTest {

    private static String firma07SinSujetos() {
        return FirmaArmada.tupla(false, FirmaArmada.FIRMA_07, FirmaArmada.mensaje(FirmaArmada.FIRMA_07), 0);
    }

    @Test
    public void prefixedSignatureIsVerified() throws Exception {
        // Given: la firma con prefijo ds:
        Document d = FirmaArmada.firmado(FirmaArmada.Opciones.normal().prefijo("ds"));

        // When / Then
        Assertions.assertEquals(FirmaArmada.tupla(true, null, null, 2), FirmaArmada.verificar(d));
    }

    @Test
    public void signatureOutsideRdeIsInvalidWithFirma07() throws Exception {
        // Given: la firma es hermana del rDE, hija de un rLoteDE
        Document d = FirmaArmada.firmaFueraDelRde();

        // When / Then
        Assertions.assertEquals(firma07SinSujetos(), FirmaArmada.verificar(d));
    }

    @Test
    public void signatureOutsideRdeWithoutEnvelopedIsInvalidWithFirma07() throws Exception {
        // Given: la firma fuera del rDE, solo con C14N exclusiva (MKSIF, CA8-17c)
        Document d = FirmaArmada.firmaFueraDelRde(FirmaArmada.Opciones.normal()
                .transformaciones(List.of(CanonicalizationMethod.EXCLUSIVE)));

        // When / Then
        Assertions.assertEquals(firma07SinSujetos(), FirmaArmada.verificar(d));
    }

    @Test
    public void signatureInsideDeIsInvalidWithFirma07() throws Exception {
        // Given: la única firma, movida adentro del DE después de firmar
        Document d = FirmaArmada.firmado(FirmaArmada.Opciones.normal());
        d.getElementsByTagNameNS(FirmaArmada.SIFEN, "DE").item(0)
                .appendChild(d.getElementsByTagNameNS(FirmaArmada.DSIG, "Signature").item(0));

        // When / Then
        Assertions.assertEquals(firma07SinSujetos(), FirmaArmada.verificar(d));
    }

    @Test
    public void twoSignaturesInRdeAreInvalidWithFirma07() throws Exception {
        // Given: dos firmas hijas del rDE
        Document d = FirmaArmada.dosFirmasEnElRde();

        // When / Then
        Assertions.assertEquals(firma07SinSujetos(), FirmaArmada.verificar(d));
    }

    @Test
    public void signatureWithoutDsigNamespaceIsNotFound() throws Exception {
        // Given: la Signature renombrada, después de firmar, a un elemento sin espacio de nombres
        Document d = FirmaArmada.firmaSinEspacio();

        // When / Then
        Assertions.assertEquals(FirmaArmada.tupla(false, null, FirmaArmada.NOFIR, 0), FirmaArmada.verificar(d));
    }

    @Test
    public void documentWithoutDeKeepsTheKnownVerdict() throws Exception {
        // Given: un evento firmado en la prueba (rGesEve/rEve), sin DE (I7-225)
        Document d = FirmaArmada.eventoFirmado();

        // When / Then
        Assertions.assertEquals(FirmaArmada.tupla(false, null, FirmaArmada.NODE, 0), FirmaArmada.verificar(d));
    }

    @Test
    public void batchVerifiesTheFirstRde() throws Exception {
        // Given: un rLoteDE con dos rDE firmados, el segundo alterado después de firmar
        Document d = FirmaArmada.lote();

        // When / Then: se verifica solo el primero, que es válido
        Assertions.assertEquals(FirmaArmada.tupla(true, null, null, 2), FirmaArmada.verificar(d));
    }
}
