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
 * De dónde sale el emisor (plan JBSSIF, §7.3.2 recortado, control 9; E7-07, Q62 (a)): solo del {@code DE} firmado,
 * por camino ({@code gDatGralOpe} → {@code gEmis} → {@code dRucEm} y {@code dDVEmi}). Un emisor fuera de ese camino
 * no cuenta, en ninguno de los dos sentidos; sin {@code dRucEm} o sin {@code dDVEmi} se conservan los motivos de hoy
 * (E0-07).
 *
 * <p>Cada caso compara la tupla (válido, código, motivo, cantidad de sujetos) de {@link SignatureVerifier} con la
 * esperada después de §7.3.2. Todos los documentos, también el de la forma de {@code FirmaEnMemoria}, se arman con
 * {@link FirmaArmada}: no dependen del {@code DE} de {@code FirmaEnMemoria}.</p>
 */
public class SignatureIssuerTest {

    @Test
    public void originalIsValid() throws Exception {
        // Given
        Document d = FirmaArmada.firmado(FirmaArmada.Opciones.normal());

        // When / Then
        Assertions.assertEquals(FirmaArmada.tupla(true, null, null, 2), FirmaArmada.verificar(d));
    }

    @Test
    public void foreignIssuerBeforeTheDeDoesNotCount() throws Exception {
        // Given: un gEmis ajeno suelto antes del DE firmado
        Document d = FirmaArmada.conEmisorSuelto(FirmaArmada.RUC, FirmaArmada.DV,
                FirmaArmada.RUC_AJENO, FirmaArmada.DV_AJENO, true);

        // When / Then
        Assertions.assertEquals(FirmaArmada.tupla(true, null, null, 2), FirmaArmada.verificar(d));
    }

    @Test
    public void foreignIssuerAfterTheSignatureDoesNotCount() throws Exception {
        // Given: un gEmis ajeno suelto después de la firma
        Document d = FirmaArmada.conEmisorSuelto(FirmaArmada.RUC, FirmaArmada.DV,
                FirmaArmada.RUC_AJENO, FirmaArmada.DV_AJENO, false);

        // When / Then
        Assertions.assertEquals(FirmaArmada.tupla(true, null, null, 2), FirmaArmada.verificar(d));
    }

    @Test
    public void issuerOfTheCertificateOutsideTheDeDoesNotValidateAnotherIssuerInside() throws Exception {
        // Given: el DE firmado es de un emisor ajeno, y el del certificado va suelto antes del DE
        Document d = FirmaArmada.conEmisorSuelto(FirmaArmada.RUC_AJENO, FirmaArmada.DV_AJENO,
                FirmaArmada.RUC, FirmaArmada.DV, true);

        // When / Then
        Assertions.assertEquals(FirmaArmada.tupla(false, null, FirmaArmada.NOCO, 2), FirmaArmada.verificar(d));
    }

    @Test
    public void anotherIssuerWithoutEnvelopedDoesNotMatch() throws Exception {
        // Given: un DE íntegro de un emisor ajeno al certificado, firmado solo con C14N exclusiva (MKSIF, CA8-17c)
        Document d = FirmaArmada.firmado(FirmaArmada.Emisor.CAMINO, FirmaArmada.RUC_AJENO, FirmaArmada.DV_AJENO,
                FirmaArmada.Opciones.normal().transformaciones(List.of(CanonicalizationMethod.EXCLUSIVE)));

        // When / Then
        Assertions.assertEquals(FirmaArmada.tupla(false, null, FirmaArmada.NOCO, 2), FirmaArmada.verificar(d));
    }

    @Test
    public void issuerOutsideItsPathIsNotFound() throws Exception {
        // Given: gEmis hijo directo del DE, sin gDatGralOpe (DOM propio, no FirmaEnMemoria)
        Document d = FirmaArmada.firmado(FirmaArmada.Emisor.DIRECTO, FirmaArmada.RUC, FirmaArmada.DV,
                FirmaArmada.Opciones.normal());

        // When / Then
        Assertions.assertEquals(FirmaArmada.tupla(false, null, FirmaArmada.NORUC, 2), FirmaArmada.verificar(d));
    }

    @Test
    public void signedDeWithoutDRucEmKeepsTheKnownReason() throws Exception {
        // Given
        Document d = FirmaArmada.firmado(FirmaArmada.Emisor.SIN_RUC, FirmaArmada.RUC, FirmaArmada.DV,
                FirmaArmada.Opciones.normal());

        // When / Then
        Assertions.assertEquals(FirmaArmada.tupla(false, null, FirmaArmada.NORUC, 2), FirmaArmada.verificar(d));
    }

    @Test
    public void signedDeWithoutDDVEmiKeepsTheKnownReason() throws Exception {
        // Given (E0-07)
        Document d = FirmaArmada.firmado(FirmaArmada.Emisor.SIN_DV, FirmaArmada.RUC, FirmaArmada.DV,
                FirmaArmada.Opciones.normal());

        // When / Then
        Assertions.assertEquals(FirmaArmada.tupla(false, null, FirmaArmada.NODV, 2), FirmaArmada.verificar(d));
    }
}
