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

import com.sun.net.httpserver.HttpsServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import org.javabeanstack.sifen.api.DEQueryResult;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.response.RespuestaConsultaDE;
import org.javabeanstack.sifen.internal.http.ServidoresFase5;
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

/**
 * Dos casos de la lectura de la consulta de DE con las respuestas del simulador:
 *
 * <ul>
 * <li>secciones {@code CDATA}: en un campo del {@code rDE} en línea, envolviendo todo el contenido de
 * {@code xContenDE} y dentro del contenido escapado. {@code getXml()}, {@code getDigestValue()} y {@code getEvents()}
 * dan lo mismo que el mismo {@code rDE} sin {@code CDATA}: la fábrica de respuestas junta el {@code CDATA} con el
 * texto;</li>
 * <li>una declaración con una codificación que el parser lee y Java no conoce ({@code ISO-10646-UCS-4}): la respuesta
 * cruda se decodifica como UTF-8.</li>
 * </ul>
 *
 * <p>Los valores de comparación son los de {@link QueryDeReferenciaTest}.</p>
 */
public class LecturaRespuestasCasosBordeTest {
    private static final String SOAP = "application/soap+xml; charset=utf-8";
    private static final String RESPUESTAS = "org/javabeanstack/sifen/simulator/responses/";
    private static final String CDC = CasosDePrueba.CDC_FACTURA_SIMPLE;
    /** Huellas de {@code deFound} y {@code deFoundEscaped} en {@link QueryDeReferenciaTest#ESPERADO}. */
    private static final String XML_REF = "cc58544c14bf751384864455080aceed 7424";
    private static final String DIGEST_REF = "0a29b5d858afed0bbc50e3e04e428e05 44";
    private static final String EVENTOS_REF = "1 f6d6d48283eb331477d3ca093ae7498b 3368";

    private static SifenSimulator sim;
    private static String enLinea;
    private static String escapada;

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

    /**
     * {@code CDATA} en {@code xContenDE}: en un campo del {@code rDE} en línea, envolviendo el contenido entero y
     * dentro del contenido escapado, {@code getXml()}, el digest y los eventos son los del mismo {@code rDE} sin
     * {@code CDATA}.
     * Con caracteres que se escapan, el {@code CDATA} da lo mismo que el texto escapado.
     */
    @Test
    public void unCdataEnXContenDEDaLoMismoQueSinCdata() throws Exception {
        String campo = "<dDesProSer>";
        int i = enLinea.indexOf(campo) + campo.length();
        int f = enLinea.indexOf("</dDesProSer>", i);
        Assertions.assertTrue(i > campo.length() && f > i);
        referencia(consultar(enLinea.substring(0, i) + "<![CDATA[" + enLinea.substring(i, f) + "]]>"
                + enLinea.substring(f)), "campo del rDE en línea");

        String abre = "<ns2:xContenDE>";
        int a = enLinea.indexOf(abre) + abre.length();
        int c = enLinea.indexOf("</ns2:xContenDE>");
        Assertions.assertFalse(enLinea.substring(a, c).contains("]]>"));
        referencia(consultar(enLinea.substring(0, a) + "<![CDATA[" + enLinea.substring(a, c) + "]]>"
                + enLinea.substring(c)), "el contenido entero en un CDATA");

        String abreEsc = "&lt;dDesProSer&gt;";
        int k = escapada.indexOf(abreEsc) + abreEsc.length();
        int e = escapada.indexOf("&lt;/dDesProSer&gt;", k);
        Assertions.assertTrue(k > abreEsc.length() && e > k);
        referencia(consultar(escapada.substring(0, k) + "&lt;![CDATA[" + escapada.substring(k, e) + "]]&gt;"
                + escapada.substring(e)), "campo del contenido escapado");

        DEQueryResult plano = consultar(enLinea.substring(0, i) + "A &amp; B &lt; C" + enLinea.substring(f));
        DEQueryResult conCdata = consultar(enLinea.substring(0, i) + "<![CDATA[A & B < C]]>" + enLinea.substring(f));
        Assertions.assertNotEquals(XML_REF, huella(plano.getXml()), "el texto cambió el rDE");
        Assertions.assertEquals(huella(plano.getXml()), huella(conCdata.getXml()), "con & y <");
        Assertions.assertEquals(huella(plano.getDigestValue()), huella(conCdata.getDigestValue()));
        Assertions.assertEquals(eventos(plano), eventos(conCdata));
    }

    /**
     * Una declaración con una codificación que el parser lee y Java no conoce ({@code ISO-10646-UCS-4}): la respuesta
     * se lee, y la respuesta cruda es lo recibido decodificado como UTF-8.
     */
    @Test
    public void unaCodificacionQueJavaNoConoceDecodificaLaRespuestaCrudaComoUtf8() throws Exception {
        Assertions.assertFalse(Charset.isSupported("ISO-10646-UCS-4"), "Java no conoce el nombre");
        String ucs4 = enLinea.replace("encoding=\"UTF-8\"", "encoding=\"ISO-10646-UCS-4\"");
        Assertions.assertNotEquals(enLinea, ucs4);
        byte[] bytes = ucs4.getBytes("UTF-32BE");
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
            RespuestaConsultaDE r = Sifen.consultaDE(CDC, cfg);
            Assertions.assertEquals("0422", r.getdCodRes(), "la respuesta se lee");
            Assertions.assertNotNull(r.getxContenDE().getDE(), "con el DE");
            Assertions.assertEquals(new String(bytes, StandardCharsets.UTF_8), r.getRespuestaBruta(),
                    "la respuesta cruda, decodificada como UTF-8");
        } finally {
            s.stop(0);
            ServidoresFase5.restaurar();
        }
    }

    // ------------------------------------------------------------------ ayudantes

    private static ISifenClient cliente() throws Exception {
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

    private static void referencia(DEQueryResult r, String caso) throws Exception {
        Assertions.assertEquals(XML_REF, huella(r.getXml()), caso);
        Assertions.assertEquals(DIGEST_REF, huella(r.getDigestValue()), caso);
        Assertions.assertEquals(EVENTOS_REF, eventos(r), caso);
    }

    private static String eventos(DEQueryResult r) throws Exception {
        return r.getEvents().size() + " " + huella(String.join("\n", r.getEvents()));
    }

    private static String recurso(String nombre) throws IOException {
        ClassLoader cl = LecturaRespuestasCasosBordeTest.class.getClassLoader();
        try (InputStream in = cl.getResourceAsStream(RESPUESTAS + nombre)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String huella(String valor) throws Exception {
        if (valor == null) {
            return "null";
        }
        byte[] md5 = MessageDigest.getInstance("MD5").digest(valor.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(md5) + " " + valor.length();
    }
}
