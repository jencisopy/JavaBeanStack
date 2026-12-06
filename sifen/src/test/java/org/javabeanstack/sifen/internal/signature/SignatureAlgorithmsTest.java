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

import javax.xml.crypto.dsig.SignatureMethod;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.w3c.dom.Document;

/**
 * El método de firma (plan JBSSIF, §7.3.2 recortado, control 7; I7-10 y M7-52): RSA-SHA256, RSA-SHA384 y RSA-SHA512
 * verifican; RSA-SHA1 lo corta el JDK al leer la firma; una firma que no se puede interpretar con el certificado ya
 * leído (RSA-SHA224, I7-241) da «Ocurrió un error…» sin código y conserva los sujetos.
 *
 * <p>Cada caso compara la tupla (válido, código, motivo, cantidad de sujetos) de {@link SignatureVerifier} con la
 * esperada después de §7.3.2. Los documentos se arman con {@link FirmaArmada}.</p>
 */
public class SignatureAlgorithmsTest {

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "RSA-SHA256, " + SignatureMethod.RSA_SHA256,
        "RSA-SHA384, " + SignatureMethod.RSA_SHA384,
        "RSA-SHA512, " + SignatureMethod.RSA_SHA512})
    public void rsaSha256Sha384AndSha512AreValid(String caso, String metodo) throws Exception {
        // Given
        Document d = FirmaArmada.firmado(FirmaArmada.Opciones.normal().metodo(metodo));

        // When / Then
        Assertions.assertEquals(FirmaArmada.tupla(true, null, null, 2), FirmaArmada.verificar(d), caso);
    }

    @Test
    public void rsaSha1IsInvalid() throws Exception {
        // Given: el JDK no lee una firma RSA-SHA1 (validación segura), antes de que haya certificado
        Document d = FirmaArmada.firmado(FirmaArmada.Opciones.normal().metodo(SignatureMethod.RSA_SHA1));

        // When / Then
        Assertions.assertEquals(FirmaArmada.tupla(false, null, FirmaArmada.ERR, 0), FirmaArmada.verificar(d));
    }

    @Test
    public void unreadableSignatureKeepsTheSubjects() throws Exception {
        // Given: RSA-SHA224, que el JDK lee y la verificación no admite
        Document d = FirmaArmada.firmado(FirmaArmada.Opciones.normal().metodo(SignatureMethod.RSA_SHA224));

        // When / Then: el motivo de hoy, ahora con los sujetos del certificado
        Assertions.assertEquals(FirmaArmada.tupla(false, null, FirmaArmada.ERR, 2), FirmaArmada.verificar(d));
    }
}
