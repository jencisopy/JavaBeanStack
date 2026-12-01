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

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpsServer;
import jakarta.xml.soap.SOAPMessage;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.StringReader;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.xml.namespace.QName;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.config.Property;
import org.javabeanstack.sifen.api.DEQueryResult;
import org.javabeanstack.sifen.api.ResultStatus;
import org.javabeanstack.sifen.api.SendResult;
import org.javabeanstack.sifen.api.SignedDocument;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.beans.response.RespuestaConsultaDE;
import org.javabeanstack.sifen.core.beans.response.RespuestaConsultaLoteDE;
import org.javabeanstack.sifen.core.beans.response.RespuestaRecepcionDE;
import org.javabeanstack.sifen.core.beans.response.RespuestaRecepcionEvento;
import org.javabeanstack.sifen.core.exceptions.ErrorCategory;
import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.Constants;
import org.javabeanstack.sifen.internal.http.ExchangeEvent;
import org.javabeanstack.sifen.internal.http.ExchangeListener;
import org.javabeanstack.sifen.internal.http.ExchangeTrace;
import org.javabeanstack.sifen.internal.http.ResponseEnvelope;
import org.javabeanstack.sifen.internal.http.ServidoresFase5;
import org.javabeanstack.sifen.internal.http.SifenConnection;
import org.javabeanstack.sifen.internal.request.SoapHelper;
import org.javabeanstack.sifen.internal.xml.XmlSecurity;
import org.javabeanstack.sifen.internal.xml.response.EmbeddedContentXml;
import org.javabeanstack.sifen.internal.xml.response.RespuestaConsultaLoteDEXml;
import org.javabeanstack.sifen.internal.xml.response.RespuestaRecepcionDEXml;
import org.javabeanstack.sifen.internal.xml.response.RespuestaRecepcionEventoXml;
import org.javabeanstack.sifen.simulator.Scenario;
import org.javabeanstack.sifen.simulator.SifenSimulator;
import org.javabeanstack.sifen.simulator.SimulatedService;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

/**
 * Lectura de las respuestas de SIFEN desde §7.2.8 (plan JBSSIF, Fase 7; ADR {@code Jbs_sifen_arquitectura.md}, «Lectura de
 * respuestas: lo que se fija para §7.2.8»; secciones 65, 68, 69 y 70 del informe de aprobaciones): el sobre con el parser de
 * la librería y un tope de 64 MiB, el {@code xContenDE} leído aparte sin desescapar el resto, {@code JBS-RESP-09}, la
 * respuesta cruda de la consulta de DE y los eventos de transporte (D66).
 *
 * <p>Cubre las seis filas de «Lo que cambia a la vista» (la 1 ampliada por I7-202), los casos de la nota (I7-204: los que
 * cambian y los que no) y el control positivo de la categoría del aviso {@code JBS-RESP-03} (65.2, condición 5). Los
 * valores de {@code getXml()}, {@code getDigestValue()} y {@code getEvents()} contra los que se compara son los de
 * {@link QueryDeReferenciaTest}, tomados antes de editar {@code src/main}.</p>
 */
public class LecturaRespuestasTest {
    private static final String SOAP = "application/soap+xml; charset=utf-8";
    private static final String RESPUESTAS = "org/javabeanstack/sifen/simulator/responses/";
    private static final String CDC = CasosDePrueba.CDC_FACTURA_SIMPLE;
    /** Huellas de {@code deFoundEscaped} (iguales a las de {@code deFound}) en {@link QueryDeReferenciaTest#ESPERADO}. */
    private static final String XML_REF = "cc58544c14bf751384864455080aceed 7424";
    private static final String DIGEST_REF = "0a29b5d858afed0bbc50e3e04e428e05 44";
    private static final String EVENTOS_REF = "1 f6d6d48283eb331477d3ca093ae7498b 3368";
    /** La acción de {@code JBS-RESP-09}, copiada del contrato de API ({@code Jbs_sifen_api_contrato_maker.md}, «Errores»). */
    private static final String ACCION_RESP_09 = "Si fue una consulta, repítala más tarde; si se repite, avise a soporte con el id"
            + " de operación. Si fue un envío, no reenvíe ni vuelva a firmar el documento: déjelo como resultado desconocido y"
            + " resuélvalo con resolve.";

    private static SifenSimulator sim;
    private static String enLinea;
    private static String escapada;

    @TempDir
    static Path tmp;

    @BeforeAll
    public static void levantar() throws Exception {
        sim = SifenSimulator.start();
        enLinea = recurso("query-de-found.xml");
        escapada = recurso("query-de-found-escaped.xml");
    }

    @AfterAll
    public static void bajar() {
        if (sim != null) {
            sim.close();
        }
    }

    @BeforeEach
    public void limpiar() {
        sim.reset();
    }

    // ------------------------------------------------------------------ fila 1 (I8-07, M5-07, I7-202)

    /** Fila 1: una 0422 escapada con más de 100 000 referencias de entidad, dentro del {@code rDE}, se lee. */
    @Test
    public void una0422EscapadaConMasDeCienMilReferenciasSeLee() throws Exception {
        String item = bloque(escapada, "&lt;gCamItem&gt;", "&lt;/gCamItem&gt;");
        String cuerpo = escapada.replace(item, item.repeat(1201));
        Assertions.assertTrue(referencias(cuerpo) > 100_000, "referencias: " + referencias(cuerpo));
        sim.on(SimulatedService.QUERY_DE, Scenario.body(200, SOAP, cuerpo));
        DEQueryResult r = cliente().queryDE(CDC);
        Assertions.assertEquals(ResultStatus.APPROVED, r.getStatus(), r.toString());
        Assertions.assertEquals(1202, contar(r.getXml(), "<gCamItem>"), "ítems leídos");
        Assertions.assertEquals(1202, consultaHeredada(cuerpo).getxContenDE().getDE().getgDtipDE().getgCamItemList().size());
    }

    /** Fila 1 ampliada (I7-202): una 0422 en línea con más de 100 000 referencias, por {@code &} en los textos, se lee. */
    @Test
    public void una0422EnLineaConMasDeCienMilReferenciasSeLee() throws Exception {
        String item = bloque(enLinea, "<gCamItem>", "</gCamItem>");
        String conAmp = item.replace("<dDesProSer>", "<dDesProSer>" + "&amp;".repeat(120));
        String cuerpo = enLinea.replace(item, item + conAmp.repeat(900));
        Assertions.assertTrue(referencias(cuerpo) > 100_000, "referencias: " + referencias(cuerpo));
        sim.on(SimulatedService.QUERY_DE, Scenario.body(200, SOAP, cuerpo));
        DEQueryResult r = cliente().queryDE(CDC);
        Assertions.assertEquals(ResultStatus.APPROVED, r.getStatus(), r.toString());
        Assertions.assertEquals(902, contar(r.getXml(), "<gCamItem>"), "ítems leídos");
        Assertions.assertEquals(902, consultaHeredada(cuerpo).getxContenDE().getDE().getgDtipDE().getgCamItemList().size());
    }

    // ------------------------------------------------------------------ fila 2 (JBS-RESP-09)

    /** Fila 2: una recepción cuya respuesta pasa el tope da {@code JBS-RESP-09}, marcada como enviada; también en resolve. */
    @Test
    public void unaRecepcionQuePasaElTopeDaJbsResp09MarcadaComoEnviada() throws Exception {
        Assertions.assertEquals(67_108_864, ResponseEnvelope.MAX_BYTES);
        Assertions.assertEquals(XmlSecurity.MAX_RESPONSE_BYTES, ResponseEnvelope.MAX_BYTES, "un solo literal del tope");
        String enorme = "x".repeat(ResponseEnvelope.MAX_BYTES + 1);
        ISifenClient c = cliente();
        SignedDocument doc = c.sign(documento());
        sim.on(SimulatedService.RECEIVE_DE, Scenario.body(200, SOAP, enorme));
        SifenException e = Assertions.assertThrows(SifenException.class, () -> c.send(doc));
        resp09(e);
        Assertions.assertTrue(e.isOutcomeUnknown(), "una recepción queda en duda");

        sim.reset();
        sim.on(SimulatedService.QUERY_DE, Scenario.body(200, SOAP, enorme));
        SifenException r = Assertions.assertThrows(SifenException.class, () -> c.resolve(doc));
        resp09(r);
        Assertions.assertTrue(r.isOutcomeUnknown(), "resolve deja el documento en duda");
    }

    /**
     * Fila 2: en una consulta, {@code JBS-RESP-09} no deja nada en duda. Y el tope corta también una respuesta sin largo
     * declarado (por partes), leyendo hasta pasarlo.
     */
    @Test
    public void unaConsultaQuePasaElTopeDaJbsResp09SinResultadoDesconocido() throws Exception {
        sim.on(SimulatedService.QUERY_DE, Scenario.body(200, SOAP, "x".repeat(ResponseEnvelope.MAX_BYTES + 1)));
        SifenException e = Assertions.assertThrows(SifenException.class, () -> cliente().queryDE(CDC));
        resp09(e);
        Assertions.assertFalse(e.isOutcomeUnknown(), "una consulta no deja nada en duda");

        try (Plano s = new Plano()) {
            s.porPartes(ResponseEnvelope.MAX_BYTES + 1);
            SifenException p = Assertions.assertThrows(SifenException.class,
                    () -> SifenConnection.create().exchange(FixturesSifen.configuracion(), s.url(), mensaje()));
            Assertions.assertEquals("JBS-RESP-09", p.getCode(), p.getTechnicalDetail());
        }
    }

    // ------------------------------------------------------------------ fila 4 (E3-13) y casos de la nota

    /** Fila 4 (caso 1 de la nota): {@code &lt;}, {@code &amp;}, {@code &#38;} y {@code &#60;} en {@code dMsgRes}, con el contenido escapado. */
    @Test
    public void unMenorEscapadoEnDMsgResConElXContenDEEscapadoSeLeenLosDos() throws Exception {
        String[][] casos = {{"A &lt; B", "A < B"}, {"A &amp; B", "A & B"}, {"A &#38; B", "A & B"}, {"A &#60; B", "A < B"}};
        for (String[] c : casos) {
            DEQueryResult r = consultar(conMensaje(escapada, c[0]));
            Assertions.assertEquals(c[1], r.getMessages().get(0).getText(), c[0]);
            Assertions.assertEquals(XML_REF, huella(r.getXml()), c[0] + ": el DE se lee");
        }
    }

    /** Caso 2 de la nota: un campo de afuera con solo espacios, con el contenido escapado, conserva los espacios. */
    @Test
    public void unCampoDeAfueraConSoloEspaciosConservaLosEspacios() throws Exception {
        RespuestaConsultaDE r = consultaHeredada(conMensaje(escapada, "   "));
        Assertions.assertEquals("0422", r.getdCodRes());
        Assertions.assertEquals("   ", r.getdMsgRes());
    }

    /**
     * Caso 3 de la nota, no cambia (68.2): una respuesta en ISO-8859-1 con caracteres no ASCII. La respuesta cruda se decodifica
     * con la codificación que leyó el parser, y {@code getXml()} y {@code getEvents()} dan lo mismo que con UTF-8.
     */
    @Test
    public void unaRespuestaQueNoVieneEnUtf8ConservaSusCaracteres() throws Exception {
        String latin = enLinea.replace("encoding=\"UTF-8\"", "encoding=\"ISO-8859-1\"");
        Assertions.assertNotEquals(enLinea, latin);
        Assertions.assertTrue(latin.chars().anyMatch(ch -> ch > 127), "la respuesta tiene caracteres no ASCII");
        byte[] bytes = latin.getBytes(StandardCharsets.ISO_8859_1);
        ServidoresFase5.confiarEnElAutofirmado();
        HttpsServer s = ServidoresFase5.https(0, x -> {
            try (InputStream in = x.getRequestBody()) {
                in.readAllBytes();
            }
            x.getResponseHeaders().add("Content-Type", "application/soap+xml");
            x.sendResponseHeaders(200, bytes.length);
            try (OutputStream out = x.getResponseBody()) {
                out.write(bytes);
            }
        });
        try {
            SifenConfig cfg = FixturesSifen.configuracion();
            cfg.setBaseUrl("https://127.0.0.1:" + s.getAddress().getPort());
            DEQueryResult r = SifenClient.create(cfg).queryDE(CDC);
            Assertions.assertEquals(XML_REF, huella(r.getXml()));
            Assertions.assertEquals(DIGEST_REF, huella(r.getDigestValue()));
            Assertions.assertEquals(EVENTOS_REF, r.getEvents().size() + " " + huella(String.join("\n", r.getEvents())));
            Assertions.assertEquals(latin, r.getRawResponse(), "la respuesta cruda conserva sus caracteres");
            Assertions.assertEquals(latin, Sifen.consultaDE(CDC, cfg).getRespuestaBruta());
        } finally {
            s.stop(0);
            ServidoresFase5.restaurar();
        }
    }

    /**
     * Caso 5 de la nota, no cambia (sección 70): una declaración XML distinta de la estándar al comienzo del texto escapado
     * falla como hoy (aviso {@code JBS-RESP-03}, la respuesta sin el contenido y {@code getXml()} vacío, con el
     * {@code dCodRes}); la estándar se quita y se lee igual.
     */
    @Test
    public void unaDeclaracionDistintaDeLaEstandarEnElXContenDEFallaComoHoy() throws Exception {
        DEQueryResult estandar = consultar(conPrefijo("&lt;?xml version=\"1.0\" encoding=\"UTF-8\"?&gt;"));
        Assertions.assertEquals(XML_REF, huella(estandar.getXml()), "5a: la declaración estándar se quita, como hoy");
        for (String declaracion : List.of("&lt;?xml version='1.0' encoding='UTF-8'?&gt;", "&lt;?xml version=\"1.0\"?&gt;")) {
            try (Captura avisos = new Captura(EmbeddedContentXml.class.getName())) {
                String cuerpo = conPrefijo(declaracion);
                DEQueryResult r = consultar(cuerpo);
                Assertions.assertEquals(ResultStatus.APPROVED, r.getStatus(), declaracion);
                Assertions.assertEquals("", r.getXml(), declaracion + ": sin el DE (vacío, por contrato)");
                RespuestaConsultaDE h = consultaHeredada(cuerpo);
                Assertions.assertEquals("0422", h.getdCodRes(), declaracion);
                Assertions.assertTrue(h.getxContenDE() == null || h.getxContenDE().getDE() == null, declaracion);
                Assertions.assertTrue(avisos.mensajes().size() >= 1, declaracion + ": " + avisos.mensajes());
                for (String m : avisos.mensajes()) {
                    Assertions.assertTrue(m.startsWith("JBS-RESP-03 "), m);
                }
            }
        }
    }

    /** Caso 6 de la nota: una referencia literal en {@code dMsgRes}, con el contenido escapado, se lee tal cual. */
    @Test
    public void unaReferenciaLiteralEnDMsgResSeLeeTalCual() throws Exception {
        String[][] casos = {{"A &amp;lt; B", "A &lt; B"}, {"A &amp;gt; B", "A &gt; B"}, {"A &amp;amp; B", "A &amp; B"},
            {"A &amp;#60; B", "A &#60; B"}};
        for (String[] c : casos) {
            DEQueryResult r = consultar(conMensaje(escapada, c[0]));
            Assertions.assertEquals(c[1], r.getMessages().get(0).getText(), c[0]);
            Assertions.assertEquals(XML_REF, huella(r.getXml()), c[0]);
            Assertions.assertEquals(DIGEST_REF, huella(r.getDigestValue()), c[0]);
            Assertions.assertEquals(EVENTOS_REF, r.getEvents().size() + " " + huella(String.join("\n", r.getEvents())), c[0]);
        }
    }

    /**
     * Caso 7, no cambia (69.7): un {@code rDE} escapado con espacios y saltos entre sus etiquetas se lee igual que sin ellos.
     * Protege las dos expresiones que se aplican al texto de {@code xContenDE}.
     */
    @Test
    public void unRDEEscapadoConEspaciosEntreEtiquetasSeLeeIgual() throws Exception {
        String cuerpo = escapada.replace("&gt;&lt;", "&gt;\n    &lt;");
        Assertions.assertTrue(contar(cuerpo, "&gt;\n    &lt;") > 100);
        DEQueryResult r = consultar(cuerpo);
        Assertions.assertEquals(XML_REF, huella(r.getXml()));
        Assertions.assertEquals(DIGEST_REF, huella(r.getDigestValue()));
        Assertions.assertEquals(EVENTOS_REF, r.getEvents().size() + " " + huella(String.join("\n", r.getEvents())));
        Assertions.assertNotNull(consultaHeredada(cuerpo).getxContenDE().getDE(), "la lectura del modelo no falla");
    }

    // ------------------------------------------------------------------ filas 3, 5 y 6

    /** Fila 3 (I7-199): la respuesta cruda de la consulta de DE es lo recibido, en línea y escapada. */
    @Test
    public void laRespuestaBrutaDeLaConsultaDeDeEsLoRecibido() throws Exception {
        for (String recibido : List.of(enLinea, escapada)) {
            sim.reset();
            sim.on(SimulatedService.QUERY_DE, Scenario.body(200, SOAP, recibido));
            ISifenClient c = cliente();
            Assertions.assertEquals(recibido, c.queryDE(CDC).getRawResponse());
            Assertions.assertEquals(recibido, c.resolve(c.sign(documento())).getRawResponse());
            Assertions.assertEquals(recibido, Sifen.consultaDE(CDC, sim.config()).getRespuestaBruta());
        }
    }

    /**
     * Fila 5, control positivo (65.2, condición 5): un {@code xContenDE} que no se puede leer da un {@code JBS-RESP-03},
     * capturado por un logger con el nombre de {@code RESPONSE_UTIL} de {@code SifenClientHallazgosBetaTest}, que es la
     * categoría de la clase nueva. La respuesta conserva su {@code dCodRes}.
     */
    @Test
    public void unXContenDEQueNoSePuedeLeerDaJbsResp03ConLaCategoriaNueva() throws Exception {
        Field f = SifenClientHallazgosBetaTest.class.getDeclaredField("RESPONSE_UTIL");
        f.setAccessible(true);
        String categoria = (String) f.get(null);
        Assertions.assertEquals(EmbeddedContentXml.class.getName(), categoria);
        String cuerpo = escapada.replaceFirst("&lt;/rDE&gt;", "&lt;/rDEx&gt;");
        Assertions.assertNotEquals(escapada, cuerpo);
        try (Captura avisos = new Captura(categoria)) {
            DEQueryResult r = consultar(cuerpo);
            Assertions.assertEquals(ResultStatus.APPROVED, r.getStatus(), "el dCodRes se conserva");
            Assertions.assertEquals("", r.getXml(), "sin el DE (vacío, por contrato)");
            Assertions.assertEquals(1, avisos.mensajes().size(), avisos.mensajes().toString());
            Assertions.assertTrue(avisos.mensajes().get(0).startsWith("JBS-RESP-03 "), avisos.mensajes().get(0));
        }
    }

    /** Fila 6 (punto 8 del ADR): las tres respuestas cargan {@code dCodRes} y {@code dMsgRes} cuando el nodo los trae. */
    @Test
    public void lasTresRespuestasCarganDCodResYDMsgRes() throws Exception {
        String ns = " xmlns:ns2=\"" + Constants.SIFEN_NS_URI + "\"";
        String comun = "<ns2:dCodRes>0160</ns2:dCodRes><ns2:dMsgRes>XML Mal Formado.</ns2:dMsgRes>";
        RespuestaRecepcionDE de = RespuestaRecepcionDEXml.read(nodo("<ns2:rRetEnviDe" + ns + ">" + comun + "</ns2:rRetEnviDe>"));
        RespuestaRecepcionEvento ev = RespuestaRecepcionEventoXml.read(
                nodo("<ns2:rRetEnviEventoDe" + ns + ">" + comun + "</ns2:rRetEnviEventoDe>"));
        RespuestaConsultaLoteDE lote = RespuestaConsultaLoteDEXml.read(
                nodo("<ns2:rResEnviConsLoteDe" + ns + ">" + comun + "</ns2:rResEnviConsLoteDe>"));
        Assertions.assertEquals(List.of("0160", "XML Mal Formado."), List.of(de.getdCodRes(), de.getdMsgRes()));
        Assertions.assertEquals(List.of("0160", "XML Mal Formado."), List.of(ev.getdCodRes(), ev.getdMsgRes()));
        Assertions.assertEquals(List.of("0160", "XML Mal Formado."), List.of(lote.getdCodRes(), lote.getdMsgRes()));
    }

    // ------------------------------------------------------------------ D66

    /**
     * D66: el receptor recibe un evento por intercambio, con la etapa, la duración y el resultado, y la traza queda igual a la
     * de una conexión sin receptor propio.
     */
    @Test
    public void elReceptorRecibeUnEventoPorIntercambioYLaTrazaQuedaIgual() throws Exception {
        byte[] ruc = FixturesSifen.recursoBytes("respuestas/consulta-ruc-0502.xml");
        List<ExchangeEvent> eventos = Collections.synchronizedList(new ArrayList<>());
        ExchangeListener traza = ExchangeTrace.subscriber();
        try (Plano s = new Plano()) {
            Path conReceptor = tmp.resolve("con-receptor");
            Path sinReceptor = tmp.resolve("sin-receptor");
            dosIntercambios(SifenConnection.create(e -> {
                eventos.add(e);
                traza.onExchange(e);
            }), s, ruc, conReceptor);
            dosIntercambios(SifenConnection.create(), s, ruc, sinReceptor);

            Assertions.assertEquals(2, eventos.size(), eventos.toString());
            ExchangeEvent bien = eventos.get(0);
            Assertions.assertTrue(bien.succeeded());
            Assertions.assertEquals(ExchangeEvent.Stage.COMPLETED, bien.stage());
            Assertions.assertEquals(200, bien.httpStatus());
            Assertions.assertTrue(bien.durationMs() >= 0);
            Assertions.assertEquals(s.url(), bien.url());
            Assertions.assertArrayEquals(ruc, bien.response());
            ExchangeEvent mal = eventos.get(1);
            Assertions.assertFalse(mal.succeeded());
            Assertions.assertEquals("JBS-CONEX-10", mal.errorCode());
            Assertions.assertEquals(ExchangeEvent.Stage.RECEIVE, mal.stage());
            Assertions.assertTrue(mal.request().length > 0);

            Assertions.assertEquals(traza(sinReceptor), traza(conReceptor), "la traza es la misma");
            Assertions.assertEquals(List.of("error.txt", "pedido.xml", "pedido.xml", "respuesta.xml", "respuesta.xml"),
                    traza(conReceptor).stream().map(t -> t.substring(0, t.indexOf('\t'))).toList());
        }
    }

    // ------------------------------------------------------------------ puntos 3 y 5 del ADR

    /** Punto 3: lo que SAAJ rechazaba como sobre sigue dando {@code JBS-CONEX-10} con HTTP 2xx. */
    @Test
    public void lasRespuestasQueSaajRechazabaSiguenSiendoJbsConex10() throws Exception {
        String e12 = ResponseEnvelope.SOAP12_NS;
        List<String> cuerpos = List.of(
                "<env:Envelope xmlns:env=\"http://schemas.xmlsoap.org/soap/envelope/\"><env:Body><x/></env:Body></env:Envelope>",
                "<env:Envelope xmlns:env=\"" + e12 + "\"><env:Body><x><?pi y?></x></env:Body></env:Envelope>",
                "<?xml version=\"1.0\"?><?pi y?><env:Envelope xmlns:env=\"" + e12 + "\"><env:Body><x/></env:Body></env:Envelope>",
                "<html><body>portal</body></html>",
                "<Envelope><Body/></Envelope>",
                "<!DOCTYPE env:Envelope><env:Envelope xmlns:env=\"" + e12 + "\"><env:Body><x/></env:Body></env:Envelope>",
                "<env:Envelope xmlns:env=\"" + e12 + "\"><env:Body><x/></env:Body></env:Envelope>zzz");
        try (Plano s = new Plano()) {
            for (String cuerpo : cuerpos) {
                s.responder(200, cuerpo.getBytes(StandardCharsets.UTF_8));
                SifenException e = Assertions.assertThrows(SifenException.class,
                        () -> SifenConnection.create().exchange(FixturesSifen.configuracion(), s.url(), mensaje()), cuerpo);
                Assertions.assertEquals("JBS-CONEX-10", e.getCode(), cuerpo + ": " + e.getTechnicalDetail());
            }
            s.responder(200, ("<env:Envelope xmlns:env=\"" + e12 + "\"><!--c--><env:Header/><env:Body><x/></env:Body>"
                    + "</env:Envelope>").getBytes(StandardCharsets.UTF_8));
            Assertions.assertNotNull(SifenConnection.create().exchange(FixturesSifen.configuracion(), s.url(), mensaje())
                    .getSoapResponse(), "un sobre válido se lee");
        }
    }

    /**
     * Punto 5: el nodo principal, el {@code Fault} y el cuerpo vacío dan los mismos códigos y textos de detalle que leía SAAJ
     * (medidos con SAAJ 3.0.6). El {@code Fault} sin {@code Code}, sin {@code Value} o sin {@code Reason} (caso 4 de la nota)
     * se afirma solo por el código.
     */
    @Test
    public void elCuerpoYElFaultSeLeenComoLosLeiaSaaj() throws Exception {
        String f = "<env:Fault><env:Code><env:Value>%s</env:Value></env:Code><env:Reason>%s</env:Reason></env:Fault>";
        detalle("JBS-RESP-01", "SOAP Fault: código=env:Receiver, texto=Error X",
                cuerpo(String.format(f, "env:Receiver", "<env:Text xml:lang=\"es\">Error X</env:Text>")));
        detalle("JBS-RESP-01", "SOAP Fault: código= env:Sender , texto= E1 ", cuerpo(String.format(f, " env:Sender ",
                "<env:Text xml:lang=\"es\"> E1 </env:Text><env:Text xml:lang=\"en\">E2</env:Text>")));
        detalle("JBS-RESP-01", "SOAP Fault: código=c1x, texto=a",
                cuerpo(String.format(f, "<![CDATA[c1]]>x", "<env:Text xml:lang=\"es\">a<!--z-->b</env:Text>")));
        detalle("JBS-RESP-01", "SOAP Fault: código=null, texto=null", cuerpo(String.format(f, "", "<env:Text xml:lang=\"es\"/>")));
        detalle("JBS-RESP-01", "SOAP Fault: código=v, texto=null", cuerpo(String.format(f, "v", "")));
        detalle("JBS-RESP-01", "SOAP Fault: código=env:Receiver, texto=R",
                cuerpo("\n <!--c-->" + String.format(f, "env:Receiver", "<env:Text xml:lang=\"es\">R</env:Text>")));
        detalle("JBS-RESP-02", "El nombre del nodo [x] no coincide con el nombre esperado [rResEnviConsRuc]",
                cuerpo("<x/>" + String.format(f, "env:Receiver", "<env:Text xml:lang=\"es\">R</env:Text>")));
        detalle("JBS-RESP-02", "El nombre del nodo [Fault] no coincide con el nombre esperado [rResEnviConsRuc]",
                cuerpo("<s:Fault xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\"><faultcode>x</faultcode></s:Fault>"));
        detalle("JBS-RESP-02", "cuerpo SOAP vacío; se esperaba rResEnviConsRuc", cuerpo(" \n "));
        detalle("JBS-RESP-02", "cuerpo SOAP nulo; se esperaba rResEnviConsRuc",
                "<env:Envelope xmlns:env=\"" + ResponseEnvelope.SOAP12_NS + "\"><env:Header/></env:Envelope>");
        SifenException ajeno = principal(cuerpo("<ns2:rRetEnviDe xmlns:ns2=\"" + Constants.SIFEN_NS_URI + "\"><ns2:rProtDe>"
                + "<ns2:gResProc><ns2:dCodRes>0160</ns2:dCodRes><ns2:dMsgRes>XML Mal Formado.</ns2:dMsgRes></ns2:gResProc>"
                + "</ns2:rProtDe></ns2:rRetEnviDe>"));
        Assertions.assertEquals("JBS-RESP-02", ajeno.getCode());
        Assertions.assertEquals("0160", ajeno.getSifenResponseCode());
        Assertions.assertEquals("El nombre del nodo [rRetEnviDe] no coincide con el nombre esperado [rResEnviConsRuc]: dCodRes 0160"
                + " «XML Mal Formado.»", ajeno.getTechnicalDetail());
        // caso 4: solo el código
        Assertions.assertEquals("JBS-RESP-03", principal(cuerpo("<env:Fault><env:Code><env:Value>v</env:Value></env:Code>"
                + "</env:Fault>")).getCode(), "sin Reason");
        Assertions.assertEquals("JBS-RESP-03", principal(cuerpo("<env:Fault><env:Code/><env:Reason><env:Text xml:lang=\"es\">R"
                + "</env:Text></env:Reason></env:Fault>")).getCode(), "sin Value");
        Assertions.assertEquals("JBS-RESP-03", principal(cuerpo("<env:Fault><env:Reason><env:Text xml:lang=\"es\">R</env:Text>"
                + "</env:Reason></env:Fault>")).getCode(), "sin Code");
    }

    // ------------------------------------------------------------------ ayudantes

    private static ISifenClient cliente() throws SifenException {
        SifenConfig c = sim.config();
        c.setMaxRetries(0);
        c.setRetryBackoffMs(0);
        return SifenClient.create(c);
    }

    private static DEQueryResult consultar(String cuerpo) throws Exception {
        sim.reset();
        sim.on(SimulatedService.QUERY_DE, Scenario.body(200, SOAP, cuerpo));
        return cliente().queryDE(CDC);
    }

    private static RespuestaConsultaDE consultaHeredada(String cuerpo) throws Exception {
        sim.reset();
        sim.on(SimulatedService.QUERY_DE, Scenario.body(200, SOAP, cuerpo));
        return Sifen.consultaDE(CDC, sim.config());
    }

    private static void resp09(SifenException e) {
        Assertions.assertEquals("JBS-RESP-09", e.getCode(), e.getTechnicalDetail());
        Assertions.assertEquals(ErrorCategory.SIFEN_RESPONSE, e.getCategory());
        Assertions.assertEquals(ErrorCode.JBS_RESP_09.message(String.valueOf(ResponseEnvelope.MAX_BYTES)), e.getUserMessage());
        Assertions.assertEquals("La respuesta de SIFEN supera el tamaño máximo que la librería lee (67108864 bytes).",
                e.getUserMessage());
        Assertions.assertEquals(ACCION_RESP_09, ErrorCode.JBS_RESP_09.getAction());
    }

    /** El DE del caso 4 del catálogo, como en {@code SifenClientHallazgosBetaTest}. */
    private static DocumentoElectronico documento() {
        DocumentoElectronico de = CasosDePrueba.documentos().get(4).construir();
        de.getgDatGralOpe().getgEmis().setdNomEmi("DE generado en ambiente de prueba - sin valor comercial ni fiscal");
        de.getgDtipDE().getgCamItemList().get(0).setdDesProSer(
                "DOCUMENTO ELECTRÓNICO SIN VALOR COMERCIAL NI FISCAL - GENERADO EN AMBIENTE DE PRUEBA");
        de.getgTimb().setdNumDoc("0000802");
        return de;
    }

    private static String recurso(String nombre) throws IOException {
        try (InputStream in = LecturaRespuestasTest.class.getClassLoader().getResourceAsStream(RESPUESTAS + nombre)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /** La respuesta con otro texto en el {@code dMsgRes} de afuera. */
    private static String conMensaje(String respuesta, String mensaje) {
        Matcher m = Pattern.compile("<ns2:dMsgRes>[^<]*</ns2:dMsgRes>").matcher(respuesta);
        Assertions.assertTrue(m.find());
        return respuesta.substring(0, m.start()) + "<ns2:dMsgRes>" + mensaje + "</ns2:dMsgRes>" + respuesta.substring(m.end());
    }

    /** La respuesta escapada con un texto al comienzo de su {@code xContenDE}. */
    private static String conPrefijo(String prefijo) {
        Assertions.assertEquals(1, contar(escapada, "<ns2:xContenDE>"));
        return escapada.replace("<ns2:xContenDE>", "<ns2:xContenDE>" + prefijo);
    }

    /** El primer bloque que va de {@code desde} a {@code hasta}, los dos incluidos. */
    private static String bloque(String texto, String desde, String hasta) {
        int i = texto.indexOf(desde);
        int f = texto.indexOf(hasta, i);
        Assertions.assertTrue(i >= 0 && f > i, desde);
        return texto.substring(i, f + hasta.length());
    }

    private static int contar(String texto, String parte) {
        int n = 0;
        for (int i = texto.indexOf(parte); i >= 0; i = texto.indexOf(parte, i + parte.length())) {
            n++;
        }
        return n;
    }

    private static long referencias(String texto) {
        return texto.chars().filter(ch -> ch == '&').count();
    }

    private static String huella(String valor) throws Exception {
        if (valor == null) {
            return "null";
        }
        byte[] md5 = MessageDigest.getInstance("MD5").digest(valor.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(md5) + " " + valor.length();
    }

    private static Node nodo(String xml) throws Exception {
        return XmlSecurity.newResponseDocumentBuilder().parse(new InputSource(new StringReader(xml))).getDocumentElement();
    }

    private static SOAPMessage mensaje() throws Exception {
        SOAPMessage m = SoapHelper.createSoapMessage();
        m.getSOAPBody().addBodyElement(new QName(Constants.SIFEN_NS_URI, "rEnviConsRUC"))
                .addChildElement("dRUCCons").setTextContent("80123456");
        return m;
    }

    private static String cuerpo(String contenido) {
        return "<env:Envelope xmlns:env=\"" + ResponseEnvelope.SOAP12_NS + "\"><env:Header/><env:Body>" + contenido
                + "</env:Body></env:Envelope>";
    }

    private static SifenException principal(String sobre) throws Exception {
        Document d = ResponseEnvelope.read(sobre.getBytes(StandardCharsets.UTF_8));
        return Assertions.assertThrows(SifenException.class, () -> SoapHelper.getMainNode(d, "rResEnviConsRuc"));
    }

    private static void detalle(String codigo, String detalle, String sobre) throws Exception {
        SifenException e = principal(sobre);
        Assertions.assertEquals(codigo, e.getCode(), detalle);
        Assertions.assertEquals(detalle, e.getTechnicalDetail());
    }

    /** Un intercambio que sale bien y uno que da {@code JBS-CONEX-10}, con la traza encendida hacia la carpeta. */
    private static void dosIntercambios(SifenConnection c, Plano s, byte[] ruc, Path carpeta) throws Exception {
        SifenConfig cfg = FixturesSifen.configuracion();
        cfg.setTraceEnabled(true);
        cfg.setTraceFolder(carpeta.toString());
        s.responder(200, ruc);
        Assertions.assertEquals(200, c.exchange(cfg, s.url(), mensaje()).getStatus());
        s.responder(200, "<html><body>portal</body></html>".getBytes(StandardCharsets.UTF_8));
        SifenException e = Assertions.assertThrows(SifenException.class, () -> c.exchange(cfg, s.url(), mensaje()));
        Assertions.assertEquals("JBS-CONEX-10", e.getCode());
    }

    /** Los archivos de la traza, por tipo y contenido, sin la hora ni el id del nombre. */
    private static List<String> traza(Path carpeta) throws IOException {
        try (Stream<Path> archivos = Files.list(carpeta)) {
            List<String> out = new ArrayList<>();
            for (Path p : archivos.toList()) {
                String nombre = p.getFileName().toString();
                out.add(nombre.substring(nombre.lastIndexOf('_') + 1) + "\t" + Files.readString(p, StandardCharsets.UTF_8));
            }
            Collections.sort(out);
            return out;
        }
    }

    /** Captura los avisos de un logger de log4j, con su nombre, mientras está abierta. */
    private static final class Captura implements AutoCloseable {
        private final String nombre;
        private final List<String> mensajes = Collections.synchronizedList(new ArrayList<>());
        private final AbstractAppender appender;

        Captura(String nombre) {
            this.nombre = nombre;
            LoggerContext contexto = (LoggerContext) LogManager.getContext(false);
            appender = new AbstractAppender("lectura-respuestas", null, null, true, Property.EMPTY_ARRAY) {
                @Override
                public void append(LogEvent event) {
                    mensajes.add(event.getMessage().getFormattedMessage());
                }
            };
            appender.start();
            LoggerConfig propio = LoggerConfig.newBuilder().withLoggerName(nombre).withLevel(Level.WARN)
                    .withAdditivity(false).withConfig(contexto.getConfiguration()).build();
            propio.addAppender(appender, Level.ALL, null);
            contexto.getConfiguration().addLogger(nombre, propio);
            contexto.updateLoggers();
        }

        List<String> mensajes() {
            return new ArrayList<>(mensajes);
        }

        @Override
        public void close() {
            LoggerContext contexto = (LoggerContext) LogManager.getContext(false);
            contexto.getConfiguration().removeLogger(nombre);
            contexto.updateLoggers();
            appender.stop();
        }
    }

    /** Servidor HTTP plano de la prueba: responde lo último que se le dio, de una vez o por partes. */
    private static final class Plano implements AutoCloseable {
        private final HttpServer servidor;
        private final AtomicReference<byte[]> cuerpo = new AtomicReference<>(new byte[0]);
        private volatile int estado = 200;
        private volatile long porPartes = -1;

        Plano() throws IOException {
            servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            servidor.createContext("/", x -> {
                try (InputStream in = x.getRequestBody()) {
                    in.readAllBytes();
                }
                try {
                    if (porPartes >= 0) {
                        x.sendResponseHeaders(estado, 0);
                        byte[] trozo = new byte[64 * 1024];
                        Arrays.fill(trozo, (byte) 'x');
                        try (OutputStream out = x.getResponseBody()) {
                            for (long n = 0; n < porPartes; n += trozo.length) {
                                out.write(trozo);
                            }
                        }
                    } else {
                        byte[] b = cuerpo.get();
                        x.sendResponseHeaders(estado, b.length);
                        try (OutputStream out = x.getResponseBody()) {
                            out.write(b);
                        }
                    }
                } catch (IOException e) {
                    // el cliente cortó al pasar el tope
                } finally {
                    x.close();
                }
            });
            servidor.start();
        }

        void responder(int codigo, byte[] b) {
            estado = codigo;
            porPartes = -1;
            cuerpo.set(b);
        }

        void porPartes(long bytes) {
            estado = 200;
            porPartes = bytes;
        }

        String url() {
            return "http://127.0.0.1:" + servidor.getAddress().getPort() + "/x";
        }

        @Override
        public void close() {
            servidor.stop(0);
        }
    }
}
