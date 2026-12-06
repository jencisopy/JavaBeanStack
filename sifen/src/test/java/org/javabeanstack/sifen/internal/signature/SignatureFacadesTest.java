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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import javax.xml.crypto.dsig.SignatureMethod;
import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.Sifen;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.SignatureVerification;
import org.javabeanstack.sifen.core.exceptions.ErrorCategory;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Las tres entradas públicas de la verificación dan el mismo veredicto (plan JBSSIF, §7.3.2 recortado; E7-05):
 * {@link Sifen#validarFirmaDEDesdeXml(String)}, {@link Sifen#validarFirmaDE(java.io.File)} y
 * {@link ISifenClient#verifySignature(String)}, con un caso de cada clase de §7.3.2 que tiene XML. La tupla (válido,
 * código, motivo, cantidad de sujetos) se compara entera, con el código nulo como vacío. Un veredicto con código
 * ({@code JBS-FIRMA-06}) no es una falla.
 *
 * <p>El caso sin {@code KeyInfo} usa el {@code rDE} de {@link FirmaEnMemoria} solo como un {@code DE} bien formado;
 * los demás se arman con {@link FirmaArmada}. El archivo de {@code validarFirmaDE(File)} se escribe en un
 * {@code @TempDir}. No imprime nada.</p>
 */
public class SignatureFacadesTest {

    private static ISifenClient cliente;

    @TempDir
    Path temporal;

    /** Arma el XML de un caso. */
    @FunctionalInterface
    interface Armado {
        String xml() throws Exception;
    }

    @BeforeAll
    public static void crearCliente() throws Exception {
        cliente = SifenClient.create(FixturesSifen.configuracion());
    }

    @AfterAll
    public static void cerrarCliente() {
        if (cliente != null) {
            cliente.close();
        }
    }

    private static String sinKeyInfo() throws Exception {
        return FirmaEnMemoria.texto(FirmaEnMemoria.sinKeyInfo(FirmaEnMemoria.firmado()));
    }

    static Stream<Arguments> casos() {
        return Stream.of(
                Arguments.of("sin KeyInfo", (Armado) SignatureFacadesTest::sinKeyInfo),
                Arguments.of("dos X509Data", (Armado) () -> FirmaArmada.texto(FirmaArmada.firmado(
                        FirmaArmada.Opciones.normal().ki(FirmaArmada.Ki.DOS_X509DATA)))),
                Arguments.of("dos Reference", (Armado) () -> FirmaArmada.texto(FirmaArmada.firmado(
                        FirmaArmada.Opciones.normal().uris(List.of("#" + FirmaArmada.ID, "#" + FirmaArmada.ID))))),
                Arguments.of("prefijo ds", (Armado) () -> FirmaArmada.texto(FirmaArmada.firmado(
                        FirmaArmada.Opciones.normal().prefijo("ds")))),
                Arguments.of("RSA-SHA384", (Armado) () -> FirmaArmada.texto(FirmaArmada.firmado(
                        FirmaArmada.Opciones.normal().metodo(SignatureMethod.RSA_SHA384)))),
                Arguments.of("emisor inverso", (Armado) () -> FirmaArmada.texto(FirmaArmada.conEmisorSuelto(
                        FirmaArmada.RUC_AJENO, FirmaArmada.DV_AJENO, FirmaArmada.RUC, FirmaArmada.DV, true))),
                Arguments.of("original", (Armado) () -> FirmaArmada.texto(FirmaArmada.firmado(
                        FirmaArmada.Opciones.normal()))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("casos")
    public void bothFacadesGiveTheSameVerdict(String caso, Armado armado) throws Exception {
        // Given
        String xml = armado.xml();
        Path archivo = temporal.resolve("caso.xml");
        Files.writeString(archivo, xml, StandardCharsets.UTF_8);

        // When
        String desdeXml = FirmaArmada.tupla(Sifen.validarFirmaDEDesdeXml(xml));
        String desdeArchivo = FirmaArmada.tupla(Sifen.validarFirmaDE(archivo.toFile()));
        String delCliente = FirmaArmada.tupla(cliente.verifySignature(xml));

        // Then
        Assertions.assertEquals(desdeXml, desdeArchivo, caso + ": validarFirmaDE(File)");
        Assertions.assertEquals(desdeXml, delCliente, caso + ": verifySignature");
    }

    @Test
    public void verdictWithCodeIsNotAFailure() throws Exception {
        // Given
        String xml = sinKeyInfo();

        // When
        SignatureVerification v = cliente.verifySignature(xml);

        // Then
        Assertions.assertFalse(v.isFailure(), "un veredicto con código no es una falla");
        Assertions.assertFalse(v.isValid());
        Assertions.assertEquals(FirmaArmada.FIRMA_06, v.getCode());
        Assertions.assertEquals(ErrorCategory.CERTIFICATE, v.getCategory());
    }
}
