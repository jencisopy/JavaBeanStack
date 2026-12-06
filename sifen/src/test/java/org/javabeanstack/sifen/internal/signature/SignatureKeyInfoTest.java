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

import org.javabeanstack.sifen.internal.cert.CertificateSubjects;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Document;

/**
 * El {@code KeyInfo} de la firma (plan JBSSIF, §7.3.2 recortado, control 5; E7-05 y E7-09): sin certificado, el
 * veredicto es inválido con {@code JBS-FIRMA-06}; con más de uno, la clave y los sujetos salen del mismo certificado,
 * el primero del {@code KeyInfo}.
 *
 * <p>Cada caso compara la tupla (válido, código, motivo, cantidad de sujetos) de {@link SignatureVerifier} con la
 * esperada después de §7.3.2; el código se compara como texto. Los documentos se arman con {@link FirmaArmada}.</p>
 */
public class SignatureKeyInfoTest {

    @Test
    public void emptyKeyInfoIsInvalidWithFirma06() throws Exception {
        // Given: el KeyInfo queda sin hijos después de firmar (I7-235: rige la fila 2, no el corte del JDK al leer)
        Document d = FirmaArmada.sinHijosEnKeyInfo(FirmaArmada.firmado(FirmaArmada.Opciones.normal()));

        // When
        String tupla = FirmaArmada.verificar(d);

        // Then
        Assertions.assertEquals(FirmaArmada.tupla(false, FirmaArmada.FIRMA_06,
                FirmaArmada.mensaje(FirmaArmada.FIRMA_06), 0), tupla);
    }

    @Test
    public void keyInfoWithoutX509CertificateIsInvalidWithFirma06() throws Exception {
        // Given: un X509Data con solo el X509SubjectName
        Document d = FirmaArmada.firmado(FirmaArmada.Opciones.normal().ki(FirmaArmada.Ki.SIN_CERT_SUBJECTNAME));

        // When
        String tupla = FirmaArmada.verificar(d);

        // Then
        Assertions.assertEquals(FirmaArmada.tupla(false, FirmaArmada.FIRMA_06,
                FirmaArmada.mensaje(FirmaArmada.FIRMA_06), 0), tupla);
    }

    @Test
    public void twoCertificatesInOneX509DataUseTheFirst() throws Exception {
        // Given: un X509Data con el propio y el de la empresa B
        Document d = FirmaArmada.firmado(FirmaArmada.Opciones.normal().ki(FirmaArmada.Ki.DOS_EN_UNO));

        // When
        SignatureResult r = SignatureVerifier.verify(FirmaArmada.texto(d), "XML");

        // Then
        Assertions.assertEquals(FirmaArmada.tupla(true, null, null, 2), FirmaArmada.tupla(r));
        Assertions.assertEquals(numeroDelPropio(), r.subjects().get(0).documentNumber());
    }

    @Test
    public void twoX509DataReadSubjectsFromTheCertificateThatVerifies() throws Exception {
        // Given: dos X509Data, el primero con el propio (el que firma) y el segundo con el de la empresa B (E7-09)
        Document d = FirmaArmada.firmado(FirmaArmada.Opciones.normal().ki(FirmaArmada.Ki.DOS_X509DATA));

        // When
        SignatureResult r = SignatureVerifier.verify(FirmaArmada.texto(d), "XML");

        // Then: los sujetos son los del certificado que valida la firma, no los del último X509Data
        Assertions.assertEquals(FirmaArmada.tupla(true, null, null, 2), FirmaArmada.tupla(r));
        Assertions.assertEquals(numeroDelPropio(), r.subjects().get(0).documentNumber());
    }

    private static String numeroDelPropio() {
        return CertificateSubjects.of(FirmaArmada.propio().certificate()).get(0).documentNumber();
    }
}
