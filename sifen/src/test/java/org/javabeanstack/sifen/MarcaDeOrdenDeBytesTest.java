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
package org.javabeanstack.sifen;

import java.util.stream.Stream;
import org.javabeanstack.sifen.api.SignatureVerification;
import org.javabeanstack.sifen.api.SignedDocument;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.beans.ValidezFirmaDigital;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Un XML en texto con la marca de orden de bytes (U+FEFF) al principio se lee como el mismo XML sin ella (plan JBSSIF,
 * Fase 7, §7.3.3, M7-43). Hasta 2.2 daba {@code JBS-XML-03} en las cuatro entradas públicas que leen un XML desde
 * texto: {@code new DocumentoElectronico(xml)}, {@link ISifenClient#readSigned}, {@link ISifenClient#verifySignature}
 * y {@link Sifen#validarFirmaDEDesdeXml}.
 *
 * <p>«Lo mismo» se fija por entrada: el documento, el mismo CDC y el mismo XML regenerado; {@code readSigned}, el mismo
 * CDC y el mismo XML guardado, que por eso queda sin la marca; las dos de firma, el mismo veredicto (válido, código,
 * motivo y cantidad de sujetos). Una U+FEFF que no está al principio sigue siendo un XML mal formado. El XML es
 * {@code golden/DE-01.xml}, que es ficticio.</p>
 */
class MarcaDeOrdenDeBytesTest {

    private static final String BOM = "﻿";
    private static final String DECLARACION = "<?xml version=\"1.0\" encoding=\"UTF-8\"?>";

    private static String xml;
    private static SifenConfig cfg;
    private static ISifenClient client;

    /** Una lectura desde texto, resumida en un texto que se puede comparar. */
    interface Lectura {
        String leer(String xml) throws Exception;
    }

    @BeforeAll
    static void cargar() throws Exception {
        xml = FixturesSifen.recurso("golden/DE-01.xml");
        Assertions.assertFalse(xml.startsWith(BOM), "el golden ya trae la marca");
        cfg = FixturesSifen.configuracion();
        client = SifenClient.create(cfg);
    }

    static Stream<Arguments> entradas() {
        return Stream.of(
                Arguments.of("new DocumentoElectronico(xml)", (Lectura) t -> {
                    DocumentoElectronico de = new DocumentoElectronico(t);
                    return de.getId() + "\n" + de.generarXml(FixturesSifen.contexto(cfg));
                }),
                Arguments.of("SifenClient.readSigned", (Lectura) t -> {
                    SignedDocument d = client.readSigned(t);
                    return d.getCdc() + "\n" + d.getXml();
                }),
                Arguments.of("SifenClient.verifySignature", (Lectura) t -> {
                    SignatureVerification v = client.verifySignature(t);
                    return v.isValid() + " " + v.getCode() + " " + v.getReason() + " " + v.getSubjects().size();
                }),
                Arguments.of("Sifen.validarFirmaDEDesdeXml", (Lectura) t -> {
                    ValidezFirmaDigital v = Sifen.validarFirmaDEDesdeXml(t);
                    return v.isValido() + " " + v.getCode() + " " + v.getMotivoInvalidez() + " "
                            + v.getSujetosCertificado().size();
                }));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("entradas")
    void byteOrderMarkAtTheStartIsRead(String entrada, Lectura lectura) throws Exception {
        // Given: lo que da la entrada sin la marca
        String sinMarca = lectura.leer(xml);

        // When: el mismo XML con la marca al principio
        String conMarca = lectura.leer(BOM + xml);

        // Then: da lo mismo que sin ella (y nada de lo que se guarda la lleva)
        Assertions.assertEquals(sinMarca, conMarca, entrada);
        Assertions.assertFalse(conMarca.contains(BOM), entrada + ": el resultado lleva la marca");
    }

    @Test
    void byteOrderMarkAfterTheDeclarationIsStillMalformed() {
        // Given: la marca después de la declaración XML, no al principio
        String texto = DECLARACION + BOM + xml;

        // When / Then: sigue siendo un XML mal formado
        SifenException e = Assertions.assertThrows(SifenException.class, () -> new DocumentoElectronico(texto));
        Assertions.assertEquals("JBS-XML-03", e.getCode());
    }
}
