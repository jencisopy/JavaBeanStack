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

import java.util.stream.Stream;
import org.javabeanstack.sifen.internal.cert.CertificateSubjects;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.w3c.dom.Document;

/**
 * Los sujetos del certificado de la firma (plan JBSSIF, §7.3.2 recortado; E0-08, fila 9 de «Qué cambia»): el sujeto
 * principal se lee completo, como lo lee {@link CertificateSubjects#of}, también con punto, coma o acento; la cantidad
 * de sujetos no cambia.
 *
 * <p>El punto se prueba de punta a punta con el autofirmado del módulo; la coma y el acento, sobre
 * {@link CertificateSubjects#attribute(String, String)} con un DN en memoria (un certificado con esos caracteres va a
 * §7.8). Los nombres son ficticios.</p>
 */
public class SignatureSubjectsTest {

    @Test
    public void mainSubjectNameIsComplete() throws Exception {
        // Given
        Document d = FirmaArmada.firmado(FirmaArmada.Opciones.normal());
        CertificateSubjects.CertificateSubject esperado =
                CertificateSubjects.of(FirmaArmada.propio().certificate()).get(0);

        // When
        SignatureResult r = SignatureVerifier.verify(FirmaArmada.texto(d), "XML");

        // Then: el nombre del autofirmado termina en «S.A.» y sale entero
        Assertions.assertTrue(esperado.name().endsWith("S.A."), "nombre del autofirmado según CertificateSubjects");
        Assertions.assertEquals(esperado, r.subjects().get(0));
    }

    static Stream<Arguments> nombres() {
        return Stream.of(
                Arguments.of("coma", "CN=EMPRESA\\, FICTICIA S.A.,SERIALNUMBER=RUC80123456-5", "EMPRESA, FICTICIA S.A."),
                Arguments.of("punto", "CN=EMPRESA FICTICIA DE PRUEBA S.A.,SERIALNUMBER=RUC80123456-5",
                        "EMPRESA FICTICIA DE PRUEBA S.A."),
                Arguments.of("acento", "CN=ÑANDUTÍ FICTICIA S.A.,SERIALNUMBER=RUC80123456-5", "ÑANDUTÍ FICTICIA S.A."));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("nombres")
    public void attributeWithCommaDotOrAccentIsComplete(String caso, String dn, String esperado) {
        // When
        String cn = CertificateSubjects.attribute(dn, "CN");

        // Then
        Assertions.assertEquals(esperado, cn, caso);
        Assertions.assertEquals("RUC80123456-5", CertificateSubjects.attribute(dn, "SERIALNUMBER"), caso);
    }

    @Test
    public void subjectCountIsTheSameAsBefore() throws Exception {
        // Given
        Document d = FirmaArmada.firmado(FirmaArmada.Opciones.normal());

        // When
        SignatureResult r = SignatureVerifier.verify(FirmaArmada.texto(d), "XML");

        // Then: el principal y el del SAN
        Assertions.assertEquals(2, r.subjects().size());
    }
}
