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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.config.Property;
import org.javabeanstack.sifen.Sifen;
import org.javabeanstack.sifen.core.beans.ValidezFirmaDigital;
import org.javabeanstack.sifen.core.exceptions.ErrorCategory;
import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.internal.facade.Operations;
import org.javabeanstack.sifen.internal.facade.SignatureVerdicts;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * La verificación de una firma sin {@code KeyInfo} es un veredicto inválido con {@code JBS-FIRMA-06}, sin sujetos, y
 * no una falla (plan JBSSIF, §7.3.2; E7-05):
 * <ul>
 *   <li>por debajo de la fachada ({@link SignatureVerifier#verify(String, String)} y
 *       {@link SignatureVerdicts#verify(String, String)}) se devuelve sin lanzar;</li>
 *   <li>por la fachada ({@link Sifen#validarFirmaDEDesdeXml(String)}) llega {@code JBS-FIRMA-06} con la categoría del
 *       código, {@code CERTIFICATE}, sin ningún registro de error de {@link Operations}.</li>
 * </ul>
 *
 * <p>El XML es un {@code rDE} firmado en memoria con el autofirmado del módulo ({@link FirmaEnMemoria}); el caso sin
 * {@code KeyInfo} es el mismo XML con el {@code ds:KeyInfo} quitado. El control positivo comprueba que con
 * {@code KeyInfo} ese XML verifica, así el veredicto no viene del armado de la prueba. El registro de la fachada se
 * captura en la prueba, sin aditividad, para que no llegue a la salida de la corrida. No imprime nada.</p>
 */
public class SignatureWithoutKeyInfoTest {

    @Test
    public void signatureWithKeyInfoVerifiesWithoutThrowing() throws Exception {
        // Given
        String xml = FirmaEnMemoria.texto(FirmaEnMemoria.firmado());

        // When
        SignatureResult r = SignatureVerifier.verify(xml, "XML");
        ValidezFirmaDigital v = Sifen.validarFirmaDEDesdeXml(xml);

        // Then
        Assertions.assertTrue(r.valid());
        Assertions.assertFalse(r.subjects().isEmpty());
        Assertions.assertTrue(v.isValido());
        Assertions.assertNull(v.getCode());
    }

    /**
     * Sin {@code KeyInfo}, la verificación por debajo de la fachada devuelve un veredicto inválido con
     * {@code JBS-FIRMA-06}, sin sujetos y sin lanzar (E7-05).
     */
    @Test
    public void withoutKeyInfoIsInvalidWithFirma06BelowFacade() throws Exception {
        // Given
        String xml = FirmaEnMemoria.texto(FirmaEnMemoria.sinKeyInfo(FirmaEnMemoria.firmado()));

        // When
        SignatureResult enVerificador = SignatureVerifier.verify(xml, "XML");
        ValidezFirmaDigital enVeredicto = SignatureVerdicts.verify(xml, "XML");

        // Then: inválido, JBS-FIRMA-06 y sin sujetos, en los dos
        Assertions.assertFalse(enVerificador.valid());
        Assertions.assertEquals(ErrorCode.JBS_FIRMA_06, enVerificador.code());
        Assertions.assertEquals(0, enVerificador.subjects().size());
        Assertions.assertFalse(enVeredicto.isValido());
        Assertions.assertEquals("JBS-FIRMA-06", enVeredicto.getCode());
        Assertions.assertEquals(0, enVeredicto.getSujetosCertificado().size());
    }

    /**
     * Sin {@code KeyInfo}, la fachada devuelve el veredicto {@code JBS-FIRMA-06} ({@code CERTIFICATE}) y no registra
     * ningún error (E7-05).
     */
    @Test
    public void withoutKeyInfoIsAVerdictThroughFacadeWithoutErrorLog() throws Exception {
        // Given
        String xml = FirmaEnMemoria.texto(FirmaEnMemoria.sinKeyInfo(FirmaEnMemoria.firmado()));
        List<String> errores = Collections.synchronizedList(new ArrayList<>());
        String nombre = Operations.class.getName();
        LoggerContext contexto = (LoggerContext) LogManager.getContext(false);
        AbstractAppender captura = new AbstractAppender("captura-e7-05", null, null, true, Property.EMPTY_ARRAY) {
            @Override
            public void append(LogEvent event) {
                if (event.getLevel() == Level.ERROR) {
                    errores.add(event.getMessage().getFormattedMessage());
                }
            }
        };
        captura.start();
        LoggerConfig propio = LoggerConfig.newBuilder().withLoggerName(nombre).withLevel(Level.ALL)
                .withAdditivity(false).withConfig(contexto.getConfiguration()).build();
        propio.addAppender(captura, Level.ALL, null);
        contexto.getConfiguration().addLogger(nombre, propio);
        contexto.updateLoggers();

        ValidezFirmaDigital v;
        try {
            // When
            v = Sifen.validarFirmaDEDesdeXml(xml);
        } finally {
            contexto.getConfiguration().removeLogger(nombre);
            contexto.updateLoggers();
            captura.stop();
        }

        // Then
        Assertions.assertFalse(v.isValido());
        Assertions.assertEquals("JBS-FIRMA-06", v.getCode());
        Assertions.assertEquals(ErrorCategory.CERTIFICATE, v.getCategory());
        Assertions.assertEquals(0, errores.size(), "registros de error de la fachada");
    }
}
