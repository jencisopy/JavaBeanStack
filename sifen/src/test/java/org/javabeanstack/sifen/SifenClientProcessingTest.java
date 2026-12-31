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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.config.Property;
import org.javabeanstack.sifen.api.ConnectionDiagnosis;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.internal.facade.Inputs;
import org.javabeanstack.sifen.simulator.RecordedRequest;
import org.javabeanstack.sifen.simulator.Scenario;
import org.javabeanstack.sifen.simulator.SifenSimulator;
import org.javabeanstack.sifen.simulator.SimulatedService;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * La consulta real con que termina {@code checkConnection} (plan MKSIF, §8.21, D162; CA8-21a a CA8-21d), por el cliente
 * y contra {@link SifenSimulator}: SIFEN puede publicar la descripción de sus servicios y no estar procesando nada.
 */
public class SifenClientProcessingTest {
    private static final String ETAPA = "PROCESSING";
    private static final String NO_PROCESA = "JBS-CONEX-12";
    private static final String INESPERADA = "JBS-CONEX-13";

    private static SifenSimulator sim;

    @BeforeAll
    public static void levantar() throws Exception {
        sim = SifenSimulator.start();
    }

    @AfterAll
    public static void bajar() {
        sim.close();
    }

    @BeforeEach
    public void limpiar() {
        sim.reset();
    }

    private static ConnectionDiagnosis probar() throws Exception {
        return probar(sim.config());
    }

    private static ConnectionDiagnosis probar(SifenConfig config) throws Exception {
        try (ISifenClient c = SifenClient.create(config)) {
            return c.checkConnection();
        }
    }

    /** Lo que contesta la consulta de documentos a su WSDL (bien) y después a cada consulta real. */
    private static void consultas(Scenario... respuestas) {
        sim.once(SimulatedService.QUERY_DE, Scenario.deNotFound());
        for (Scenario s : respuestas) {
            sim.once(SimulatedService.QUERY_DE, s);
        }
    }

    private static ConnectionDiagnosis.Step ultima(ConnectionDiagnosis d) {
        ConnectionDiagnosis.Step s = d.getSteps().get(d.getSteps().size() - 1);
        Assertions.assertEquals(ETAPA, s.getName(), d.toString());
        return s;
    }

    /** Los pedidos que no son la descripción de un servicio. */
    private static List<RecordedRequest> reales() {
        return sim.requests().stream().filter(r -> !"GET".equals(r.getMethod())).toList();
    }

    private static Scenario respuesta(String codigo) {
        return sobre("<ns2:rEnviConsDeResponse xmlns:ns2=\"http://ekuatia.set.gov.py/sifen/xsd\">"
                + "<ns2:dFecProc>2026-12-31T10:06:00-03:00</ns2:dFecProc><ns2:dCodRes>" + codigo + "</ns2:dCodRes>"
                + "<ns2:dMsgRes>x</ns2:dMsgRes></ns2:rEnviConsDeResponse>");
    }

    private static Scenario sobre(String cuerpo) {
        return Scenario.body(200, "application/soap+xml; charset=utf-8", "<env:Envelope "
                + "xmlns:env=\"http://www.w3.org/2003/05/soap-envelope\"><env:Header/><env:Body>" + cuerpo
                + "</env:Body></env:Envelope>");
    }

    /** CA8-21a, CA8-21c y CA8-21d: una sola consulta, al servicio de consulta, con un CDC bien formado; lo demás no cambia. */
    @Test
    public void terminaConUnaSolaConsultaYNoEnviaNada() throws Exception {
        sim.on(SimulatedService.QUERY_DE, Scenario.deNotFound());
        ConnectionDiagnosis d = probar();
        Assertions.assertTrue(d.isOk() && !d.hasWarnings(), d.toString());
        Assertions.assertTrue(ultima(d).isOk(), d.toString());
        Assertions.assertEquals(List.of("CONFIG", "DNS", "TCP", "TLS", "QUERY_DE", "SEND", "SEND_BATCH", "EVENT", "QUERY_BATCH",
                "QUERY_RUC", ETAPA), d.getSteps().stream().map(ConnectionDiagnosis.Step::getName).toList());
        Assertions.assertEquals(7, sim.requests().size(), "un WSDL por servicio y la consulta");
        Assertions.assertEquals(1, reales().size());
        RecordedRequest r = reales().get(0);
        Assertions.assertEquals(SimulatedService.QUERY_DE, r.getService());
        Assertions.assertTrue(r.getBody().contains("rEnviConsDeRequest"), r.getBody());
        Inputs.requireCdc(r.text("dCDC"));
        Assertions.assertFalse(r.getBody().contains("rDE") || r.getBody().contains("Signature"), "ningún documento");
    }

    /**
     * CA8-21a: los tres resultados de la consulta (MT v150, Tabla G y §12.3.4.3): no existe, sin permiso para verlo y
     * encontrado. SIFEN da cualquiera de ellos solo después de leer el pedido y buscar el CDC.
     */
    @ParameterizedTest
    @ValueSource(strings = {"0420", "0421", "0422"})
    public void cualquierResultadoDeLaConsultaEsCorrecto(String codigo) throws Exception {
        sim.on(SimulatedService.QUERY_DE, "0422".equals(codigo) ? Scenario.deFound() : respuesta(codigo));
        ConnectionDiagnosis d = probar();
        Assertions.assertTrue(d.isOk() && ultima(d).isOk(), d.toString());
        Assertions.assertEquals(1, reales().size());
    }

    private static final String NO_PROCESA_TEXTO = "SIFEN responde, pero no está procesando los pedidos (respuesta: ";
    private static final String INESPERADA_TEXTO = "SIFEN contestó algo que no es el resultado de la consulta (respuesta: ";

    static Stream<Arguments> respuestasQueNoCorresponden() {
        return Stream.of(
                Arguments.of("0160 con el elemento de otro servicio (SIFEN-test, 2026-12-31)",
                        Scenario.rejected("0160", "XML Mal Formado."), NO_PROCESA, NO_PROCESA_TEXTO + "0160)."),
                Arguments.of("0160 con el elemento de la consulta", respuesta("0160"), NO_PROCESA, NO_PROCESA_TEXTO + "0160)."),
                Arguments.of("respuesta de otro servicio", Scenario.rucFound(), NO_PROCESA,
                        NO_PROCESA_TEXTO + "de otro servicio)."),
                // I8-146: con lo demás no se sabe la causa, que puede ser del emisor
                Arguments.of("código no previsto", respuesta("0100"), INESPERADA, INESPERADA_TEXTO + "0100)."),
                Arguments.of("código no previsto en el rechazo genérico de SIFEN", Scenario.rejected("0141", "No habilitado"),
                        INESPERADA, INESPERADA_TEXTO + "0141)."),
                Arguments.of("el elemento de la consulta, sin código", sobre("<ns2:rEnviConsDeResponse "
                        + "xmlns:ns2=\"http://ekuatia.set.gov.py/sifen/xsd\"/>"), INESPERADA, INESPERADA_TEXTO + "sin código)."),
                Arguments.of("SOAP Fault", Scenario.soapFault(), INESPERADA, INESPERADA_TEXTO + "SOAP Fault)."),
                // sin contenido: lo mismo que la etapa de un servicio (I5-107)
                Arguments.of("2xx vacío", Scenario.emptyBody(), "JBS-CONEX-10",
                        "El servicio de SIFEN no contestó como se esperaba (HTTP 2xx, sin contenido)."),
                Arguments.of("sobre vacío", sobre(""), "JBS-CONEX-10",
                        "El servicio de SIFEN no contestó como se esperaba (HTTP 2xx, sin contenido)."));
    }

    /** CA8-21b e I8-146: solo con el 0160 o la respuesta de otro servicio se afirma que SIFEN no procesa. */
    @ParameterizedTest(name = "{0}")
    @MethodSource("respuestasQueNoCorresponden")
    public void contestaPeroNoElResultado(String caso, Scenario respuesta, String codigo, String mensaje) throws Exception {
        consultas(respuesta, respuesta);
        ConnectionDiagnosis d = probar();
        Assertions.assertFalse(d.isOk(), d.toString());
        ConnectionDiagnosis.Step s = ultima(d);
        Assertions.assertEquals(codigo, s.getCode(), d.toString());
        Assertions.assertEquals(mensaje, s.getMessage());
        Assertions.assertTrue(d.getSteps().stream().filter(e -> e != s).allMatch(ConnectionDiagnosis.Step::isOk), d.toString());
        Assertions.assertEquals(2, reales().size(), "dos intentos y no más");
        Assertions.assertTrue(reales().stream().allMatch(r -> r.getService() == SimulatedService.QUERY_DE));
    }

    /** M8-148: lo que contestó SIFEN queda en el registro, con el id de la operación, sin encender la traza. */
    @Test
    public void loQueContestoSifenQuedaEnElRegistro() throws Exception {
        List<LogEvent> log = Collections.synchronizedList(new ArrayList<>());
        String logger = "org.javabeanstack.sifen.internal.http.ConnectionProbe";
        LoggerContext contexto = (LoggerContext) LogManager.getContext(false);
        AbstractAppender captura = new AbstractAppender("diagnostico-m8148", null, null, true, Property.EMPTY_ARRAY) {
            @Override
            public void append(LogEvent event) {
                log.add(event.toImmutable());
            }
        };
        captura.start();
        LoggerConfig propio = LoggerConfig.newBuilder().withLoggerName(logger).withLevel(Level.INFO).withAdditivity(false)
                .withConfig(contexto.getConfiguration()).build();
        propio.addAppender(captura, Level.INFO, null);
        contexto.getConfiguration().addLogger(logger, propio);
        contexto.updateLoggers();
        try {
            consultas(Scenario.rejected("0160", "XML Mal Formado."), respuesta("0100"));
            ConnectionDiagnosis d = probar();
            List<String> avisos = log.stream().filter(e -> e.getLevel() == Level.WARN)
                    .map(e -> e.getMessage().getFormattedMessage()).toList();
            Assertions.assertEquals(2, avisos.size(), "uno por intento: " + avisos);
            String id = "[" + d.getOperationId() + "] ";
            Assertions.assertTrue(avisos.stream().allMatch(a -> a.startsWith(id)), avisos.toString());
            Assertions.assertTrue(avisos.get(0).contains(NO_PROCESA) && avisos.get(0).contains("rRetEnviDe")
                    && avisos.get(0).contains("0160 «XML Mal Formado.»"), avisos.get(0));
            Assertions.assertTrue(avisos.get(1).contains(INESPERADA) && avisos.get(1).contains("0100 «x»"), avisos.get(1));
        } finally {
            contexto.getConfiguration().removeLogger(logger);
            contexto.updateLoggers();
            captura.stop();
        }
    }

    /** SIFEN-test llegó a contestar 0160 a ratos (JBSSIF, I8-03): uno solo no alcanza para decir que no procesa. */
    @Test
    public void unSoloRechazoTieneSegundoIntento() throws Exception {
        consultas(Scenario.rejected("0160", "XML Mal Formado."), Scenario.deNotFound());
        ConnectionDiagnosis d = probar();
        Assertions.assertTrue(d.isOk() && ultima(d).isOk(), d.toString());
        Assertions.assertEquals(2, reales().size());
    }

    static Stream<Arguments> transporte() {
        return Stream.of(
                Arguments.of(Scenario.connectionCut(), "JBS-CONEX-07", 2),
                Arguments.of(Scenario.badGateway(), "JBS-CONEX-09", 2),
                Arguments.of(Scenario.notSoap(), "JBS-CONEX-10", 2),
                Arguments.of(Scenario.body(403, "text/plain", "no"), "JBS-CONEX-08", 1));
    }

    /**
     * Una falla de transporte de la consulta conserva su código. Los intentos son los de la prueba y no se suman a los
     * reintentos de la configuración.
     */
    @ParameterizedTest
    @MethodSource("transporte")
    public void unaFallaDeTransporteConservaSuCodigo(Scenario falla, String codigo, int intentos) throws Exception {
        consultas(falla, falla, falla, falla);
        SifenConfig config = sim.config();
        config.setMaxRetries(3);
        config.setRetryBackoffMs(1);
        ConnectionDiagnosis d = probar(config);
        Assertions.assertFalse(d.isOk(), d.toString());
        Assertions.assertEquals(codigo, ultima(d).getCode(), d.toString());
        Assertions.assertFalse(ultima(d).getMessage().isBlank());
        Assertions.assertEquals(intentos, reales().size());
    }

    /** Una consulta que no contesta tiene el tope de 5 s por intento, y no los 60 s de la configuración de fábrica. */
    @Test
    public void unaConsultaMudaNoEsperaElTiempoDeLaConfiguracion() throws Exception {
        consultas(Scenario.noResponse(), Scenario.noResponse());
        long t = System.nanoTime();
        ConnectionDiagnosis d = probar();
        long s = (System.nanoTime() - t) / 1_000_000_000L;
        Assertions.assertEquals("JBS-CONEX-05", ultima(d).getCode(), d.toString());
        Assertions.assertTrue(ultima(d).getMessage().contains("en 5 s"), ultima(d).getMessage());
        Assertions.assertTrue(s >= 9 && s < 20, "tardó " + s + " s");
    }

    /** Con el servicio de consulta caído no hay etapa nueva ni consulta: la falla ya está dicha. */
    @Test
    public void conElServicioDeConsultaCaidoNoSeConsulta() throws Exception {
        sim.on(SimulatedService.QUERY_DE, Scenario.badGateway());
        ConnectionDiagnosis d = probar();
        Assertions.assertFalse(d.isOk(), d.toString());
        Assertions.assertTrue(d.getSteps().stream().noneMatch(s -> ETAPA.equals(s.getName())), d.toString());
        Assertions.assertTrue(reales().isEmpty());
    }

    /** Lo que diga otro servicio no la impide; y «Consulta RUC» es solo un aviso si no falla nada más. */
    @Test
    public void consultaRucEsUnAvisoSoloSiSifenProcesa() throws Exception {
        sim.on(SimulatedService.QUERY_RUC, Scenario.emptyBody());
        ConnectionDiagnosis d = probar();
        Assertions.assertTrue(d.isOk() && d.hasWarnings() && ultima(d).isOk(), d.toString());

        sim.on(SimulatedService.QUERY_DE, Scenario.rejected("0160", "XML Mal Formado."));
        d = probar();
        Assertions.assertFalse(d.isOk() || d.hasWarnings(), d.toString());
        Assertions.assertEquals(NO_PROCESA, ultima(d).getCode());
    }
}
