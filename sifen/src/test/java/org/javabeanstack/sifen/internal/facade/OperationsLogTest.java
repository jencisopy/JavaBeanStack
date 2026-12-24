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
package org.javabeanstack.sifen.internal.facade;

import java.util.ArrayList;
import java.util.List;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.config.Property;
import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.core.exceptions.Operation;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * La referencia de una operación que falla, en el registro: un CDC va recortado y lo demás, entero. La excepción
 * conserva siempre la referencia completa (plan SIFEVT, E3-83).
 */
public class OperationsLogTest {
    private static final String LOGGER_OPERACIONES = Operations.class.getName();
    /** CDC ficticio, del RUC de prueba 80123456. */
    private static final String CDC = "01801234565001001000000122026112310000000010";

    private final List<LogEvent> log = new ArrayList<>();
    private AbstractAppender captura;

    @BeforeEach
    public void capturar() {
        LoggerContext contexto = (LoggerContext) LogManager.getContext(false);
        captura = new AbstractAppender("operaciones-e383", null, null, true, Property.EMPTY_ARRAY) {
            @Override
            public void append(LogEvent event) {
                log.add(event.toImmutable());
            }
        };
        captura.start();
        LoggerConfig propio = LoggerConfig.newBuilder().withLoggerName(LOGGER_OPERACIONES).withLevel(Level.INFO)
                .withAdditivity(false).withConfig(contexto.getConfiguration()).build();
        propio.addAppender(captura, Level.INFO, null);
        contexto.getConfiguration().addLogger(LOGGER_OPERACIONES, propio);
        contexto.updateLoggers();
    }

    @AfterEach
    public void soltar() {
        LoggerContext contexto = (LoggerContext) LogManager.getContext(false);
        contexto.getConfiguration().removeLogger(LOGGER_OPERACIONES);
        contexto.updateLoggers();
        captura.stop();
    }

    /** Las dos líneas de registro: WARN para una falla con código y ERROR para una imprevista. */
    @Test
    public void elCdcVaRecortado() {
        String avisada = registrado(Operation.QUERY_DE, CDC, false, Level.WARN);
        String imprevista = registrado(Operation.QUERY_DE, CDC, true, Level.ERROR);
        for (String linea : List.of(avisada, imprevista)) {
            Assertions.assertTrue(linea.contains(" ref=01…0010: "), linea);
            Assertions.assertFalse(linea.contains(CDC), linea);
            Assertions.assertFalse(linea.contains("80123456"), "tampoco el RUC del emisor: " + linea);
        }
    }

    /** Un número de lote y un RUC no miden lo que un CDC. */
    @Test
    public void elLoteYElRucVanEnteros() {
        Assertions.assertTrue(registrado(Operation.QUERY_BATCH, "123456789012345678", false, Level.WARN)
                .contains(" ref=123456789012345678: "));
        Assertions.assertTrue(registrado(Operation.QUERY_RUC, "80123456", true, Level.ERROR).contains(" ref=80123456: "));
        Assertions.assertTrue(registrado(Operation.QUERY_RUC, null, false, Level.WARN).contains(" ref=null: "));
    }

    /** Hace fallar la operación, comprueba la excepción y devuelve la única línea que dejó. */
    private String registrado(Operation op, String referencia, boolean imprevista, Level nivel) {
        log.clear();
        SifenException e = Assertions.assertThrows(SifenException.class, () -> Operations.execute(op, () -> referencia, () -> {
            if (imprevista) {
                throw new IllegalStateException("prueba");
            }
            throw SifenException.of(ErrorCode.JBS_CONEX_05, "prueba", null);
        }));
        Assertions.assertEquals(referencia, e.getReference(), "la excepción conserva la referencia completa");
        Assertions.assertEquals(1, log.size(), log.toString());
        Assertions.assertEquals(nivel, log.get(0).getLevel());
        return log.get(0).getMessage().getFormattedMessage();
    }
}
