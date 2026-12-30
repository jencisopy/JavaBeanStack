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
package org.javabeanstack.sifen.internal.http;

import com.sun.net.httpserver.HttpsServer;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import org.javabeanstack.sifen.api.ConnectionDiagnosis;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.internal.facade.LegacyCores;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Diagnóstico de conexión por etapas (plan JBSSIF, §5.3; RF10, M0-09, CA5-06 en la parte de la API)
 * contra servidores locales y nombres {@code *.invalid} (el resolvedor de pruebas no consulta la red):
 * cada etapa informa resultado y duración, la primera falla del camino corta las siguientes y nunca lanza.
 * Lo que es de cada servicio por separado está en {@link ConnectionProbeServicesTest}.
 */
public class ConnectionProbeTest {
    private static HttpsServer servidor;
    private static final AtomicInteger PEDIDOS = new AtomicInteger();

    @BeforeAll
    public static void levantar() throws Exception {
        ServidoresFase5.confiarEnElAutofirmado();
        servidor = ServidoresFase5.https(0, ServidoresFase5.responde("consulta-ruc-0502.xml", PEDIDOS));
    }

    @AfterAll
    public static void bajar() {
        servidor.stop(0);
        ServidoresFase5.restaurar();
    }

    private static SifenConfig cfg() {
        SifenConfig c = FixturesSifen.configuracion();
        c.setBaseUrl("https://127.0.0.1:" + servidor.getAddress().getPort());
        return c;
    }

    /** Las etapas dadas y, detrás, una por servicio (plan MKSIF, D157). */
    private static List<String> yLosServicios(String... etapas) {
        return Stream.concat(Stream.of(etapas), ConnectionProbeServicesTest.SERVICIOS.stream()).toList();
    }

    private static List<String> nombres(ConnectionDiagnosis d) {
        return d.getSteps().stream().map(ConnectionDiagnosis.Step::getName).toList();
    }

    @Test
    public void todoBienPorEtapas() {
        ConnectionDiagnosis d = ConnectionProbe.diagnose(cfg(), SifenConnection.create(), "0badcafe");
        Assertions.assertTrue(d.isOk(), d.toString());
        Assertions.assertEquals(yLosServicios("CONFIG", "DNS", "TCP", "TLS"), nombres(d));
        Assertions.assertEquals("0badcafe", d.getOperationId());
        Assertions.assertTrue(d.getSteps().stream().allMatch(s -> s.getDurationMs() >= 0 && s.getCode().isEmpty()), d.toString());
    }

    @Test
    public void nombreQueNoSeResuelve() {
        SifenConfig c = cfg();
        c.setBaseUrl("https://sifen-diagnostico.invalid");
        ConnectionDiagnosis d = ConnectionProbe.diagnose(c, LegacyCores.of(c).connection(), "1");
        Assertions.assertFalse(d.isOk());
        Assertions.assertEquals(List.of("CONFIG", "DNS"), nombres(d));
        Assertions.assertEquals("JBS-CONEX-01", ConnectionProbe.firstFailure(d).orElseThrow());
        Assertions.assertTrue(d.getSteps().get(1).getMessage().contains("sifen-diagnostico.invalid"), d.toString());
    }

    @Test
    public void puertoCerrado() throws Exception {
        int puerto;
        try (ServerSocket s = new ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress())) {
            puerto = s.getLocalPort();
        }
        SifenConfig c = cfg();
        c.setBaseUrl("https://127.0.0.1:" + puerto);
        ConnectionDiagnosis d = ConnectionProbe.diagnose(c, LegacyCores.of(c).connection(), "2");
        Assertions.assertEquals(List.of("CONFIG", "DNS", "TCP"), nombres(d));
        Assertions.assertEquals("JBS-CONEX-03", ConnectionProbe.firstFailure(d).orElseThrow());
    }

    /** I5-99 (plan MKSIF, D144): sin ruta de red, como el pedido. */
    @Test
    public void sinRutaDeRed() {
        SifenConfig c = cfg();
        c.setBaseUrl("https://" + SifenConnectionTest.SIN_RUTA);
        ConnectionDiagnosis d = ConnectionProbe.diagnose(c, LegacyCores.of(c).connection(), "15");
        Assertions.assertEquals(List.of("CONFIG", "DNS", "TCP"), nombres(d));
        Assertions.assertEquals("JBS-CONEX-03", ConnectionProbe.firstFailure(d).orElseThrow(), "antes: JBS-CONEX-07: " + d);
    }

    /** I5-100 (plan MKSIF, D144): el proxy contesta un error al abrir el túnel, como el pedido. */
    @ParameterizedTest
    @CsvSource({"502,JBS-CONEX-09", "503,JBS-CONEX-09", "504,JBS-CONEX-09", "403,JBS-CONEX-02", "407,JBS-CONEX-02"})
    public void elProxyNoAbreElTunel(int estado, String codigo) throws Exception {
        try (ServidoresFase5.Crudo proxy = SifenConnectionTest.proxyQueContesta(estado)) {
            SifenConfig c = cfg();
            c.setProxyHost("127.0.0.1");
            c.setProxyPort(proxy.puerto());
            ConnectionDiagnosis d = ConnectionProbe.diagnose(c, LegacyCores.of(c).connection(), "16");
            // un 5xx del proxy puede ser pasajero y se prueba cada servicio; lo que es del proxy corta en el primero (D157)
            Assertions.assertEquals(estado >= 500 ? yLosServicios("CONFIG", "PROXY") : List.of("CONFIG", "PROXY", "HTTP"), nombres(d));
            Assertions.assertEquals(estado >= 500 ? 12 : 1, proxy.pedidos().stream().filter(p -> !p.isEmpty()).count(),
                    "pedidos al proxy, sin la conexión de la etapa PROXY");
            ConnectionDiagnosis.Step http = d.getSteps().get(2);
            Assertions.assertEquals(codigo, http.getCode(), d.toString());
            Assertions.assertTrue(http.getMessage().contains(estado >= 500 ? "HTTP " + estado : "127.0.0.1:" + proxy.puerto()),
                    http.getMessage());
        }
    }

    @Test
    public void certificadoQueNoExiste() {
        SifenConfig c = cfg();
        c.setClientCertificate("/no/existe/empresa.pfx");
        ConnectionDiagnosis d = ConnectionProbe.diagnose(c, SifenConnection.create(), "3");
        Assertions.assertEquals(List.of("CONFIG", "DNS", "TCP", "TLS"), nombres(d));
        Assertions.assertEquals("JBS-CERT-01", ConnectionProbe.firstFailure(d).orElseThrow());
    }

    /**
     * D157: el servidor no acepta el certificado de cliente. Con TLS 1.3 la etapa TLS pasa igual y el rechazo se
     * ve después, como un corte ({@code 07}) o como una falla del TLS ({@code 06}, una sola etapa): nada sale bien.
     */
    @Test
    public void certificadoQueElServidorRechaza() throws Exception {
        SifenConfig c = cfg();
        c.setClientCertificate(Base64.getEncoder().encodeToString(FixturesSifen.recursoBytes("certificados/jbs-sifen-apoderado.p12")));
        int antes = PEDIDOS.get();
        ConnectionDiagnosis d = ConnectionProbe.diagnose(c, SifenConnection.create(), "17");
        Assertions.assertFalse(d.isOk() || d.hasWarnings(), d.toString());
        String codigo = ConnectionProbe.firstFailure(d).orElseThrow();
        Assertions.assertEquals("JBS-CONEX-06".equals(codigo) ? List.of("CONFIG", "DNS", "TCP", "TLS", "HTTP")
                : yLosServicios("CONFIG", "DNS", "TCP", "TLS"), nombres(d), d.toString());
        Assertions.assertTrue(List.of("JBS-CONEX-06", "JBS-CONEX-07").contains(codigo), d.toString());
        Assertions.assertEquals(antes, PEDIDOS.get(), "ningún pedido llegó al servicio");
    }

    @Test
    public void porElProxyDeLaConfiguracion() throws Exception {
        try (ServidoresFase5.ProxyLocal proxy = new ServidoresFase5.ProxyLocal(null, null)) {
            SifenConfig c = cfg();
            c.setProxyHost("127.0.0.1");
            c.setProxyPort(proxy.puerto());
            ConnectionDiagnosis d = ConnectionProbe.diagnose(c, LegacyCores.of(c).connection(), "4");
            Assertions.assertTrue(d.isOk(), d.toString());
            Assertions.assertEquals(yLosServicios("CONFIG", "PROXY"), nombres(d));
            Assertions.assertTrue(proxy.lineas().stream().anyMatch(l -> l.startsWith("CONNECT ")), proxy.lineas().toString());
        }
    }

    /** E5-04: con el usuario del proxy el diagnóstico hace lo mismo que el pedido real. */
    @Test
    public void porUnProxyConUsuarioComoElPedido() throws Exception {
        try (ServidoresFase5.ProxyLocal proxy = new ServidoresFase5.ProxyLocal("usuario-proxy", "clave");
                ServidoresFase5.Crudo destino = new ServidoresFase5.Crudo(n -> ServidoresFase5.Accion.RESPONDER,
                        ServidoresFase5.http200("consulta-ruc-0502.xml"))) {
            SifenConfig c = cfg();
            c.setBaseUrl("http://127.0.0.1:" + destino.puerto());
            c.setProxyHost("127.0.0.1");
            c.setProxyPort(proxy.puerto());
            c.setProxyUser("usuario-proxy");
            c.setProxyPassword("clave");
            ConnectionDiagnosis d = ConnectionProbe.diagnose(c, LegacyCores.of(c).connection(), "8");
            Assertions.assertTrue(d.isOk(), "antes: HTTP JBS-CONEX-02 aunque el pedido pasaba: " + d);
            Assertions.assertEquals(yLosServicios("CONFIG", "PROXY"), nombres(d));
            Assertions.assertEquals(0, proxy.rechazos407());
            c.setProxyPassword("otra");
            ConnectionDiagnosis mala = ConnectionProbe.diagnose(c, LegacyCores.of(c).connection(), "9");
            // §10.7 (I10-22): la credencial rechazada da el mismo código que la operación
            Assertions.assertEquals("JBS-CONEX-11", ConnectionProbe.firstFailure(mala).orElseThrow(), mala.toString());
            Assertions.assertEquals("HTTP", mala.getSteps().get(mala.getSteps().size() - 1).getName());
        }
    }

    @Test
    public void proxyDeLaJvmQueNoResponde() throws Exception {
        int puerto;
        try (ServerSocket s = new ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress())) {
            puerto = s.getLocalPort();
        }
        java.net.ProxySelector original = java.net.ProxySelector.getDefault();
        java.net.ProxySelector.setDefault(SifenConnectionTest.selectorHacia(puerto));
        try {
            SifenConfig c = cfg();
            ConnectionDiagnosis d = ConnectionProbe.diagnose(c, LegacyCores.of(c).connection(), "10");
            Assertions.assertEquals(List.of("CONFIG", "PROXY"), nombres(d));
            Assertions.assertEquals("JBS-CONEX-02", ConnectionProbe.firstFailure(d).orElseThrow());
        } finally {
            java.net.ProxySelector.setDefault(original);
        }
    }

    @Test
    public void proxyQueNoResponde() throws Exception {
        int puerto;
        try (ServerSocket s = new ServerSocket(0, 1, java.net.InetAddress.getLoopbackAddress())) {
            puerto = s.getLocalPort();
        }
        SifenConfig c = cfg();
        c.setProxyHost("127.0.0.1");
        c.setProxyPort(puerto);
        ConnectionDiagnosis d = ConnectionProbe.diagnose(c, LegacyCores.of(c).connection(), "5");
        Assertions.assertEquals(List.of("CONFIG", "PROXY"), nombres(d));
        Assertions.assertEquals("JBS-CONEX-02", ConnectionProbe.firstFailure(d).orElseThrow());
    }

    @Test
    public void sinConfiguracionNoLanza() {
        ConnectionDiagnosis d = ConnectionProbe.diagnose(null, LegacyCores.of(null).connection(), "6");
        Assertions.assertFalse(d.isOk());
        Assertions.assertEquals("JBS-CFG-01", ConnectionProbe.firstFailure(d).orElseThrow());
    }

    @Test
    public void urlConOtroProtocolo() {
        SifenConfig c = cfg();
        c.setBaseUrl("ftp://127.0.0.1");
        ConnectionDiagnosis d = ConnectionProbe.diagnose(c, LegacyCores.of(c).connection(), "7");
        Assertions.assertEquals("JBS-CFG-04", ConnectionProbe.firstFailure(d).orElseThrow());
    }

    private static byte[] respuesta(String linea, String cabecera, String cuerpo) {
        return (linea + "\r\n" + cabecera + "Content-Type: text/html\r\nContent-Length: " + cuerpo.length()
                + "\r\nConnection: close\r\n\r\n" + cuerpo).getBytes(StandardCharsets.US_ASCII);
    }

    private static SifenConfig haciaElCrudo(ServidoresFase5.Crudo destino) {
        SifenConfig c = cfg();
        c.setBaseUrl("http://127.0.0.1:" + destino.puerto());
        c.setMaxRetries(0);
        return c;
    }

    /**
     * I5-56 (plan MKSIF, D136): una respuesta HTTP que no es la del servicio no da la etapa por superada, y el
     * código es el mismo que da un pedido real con ese estado (E5-04), para que la pantalla de diagnóstico no
     * diga «OK» mientras los envíos fallan.
     */
    @ParameterizedTest
    @CsvSource({"301,JBS-CONEX-10", "302,JBS-CONEX-10", "303,JBS-CONEX-10", "307,JBS-CONEX-10", "308,JBS-CONEX-10",
        "400,JBS-CONEX-08", "401,JBS-CONEX-08", "403,JBS-CONEX-08", "404,JBS-CONEX-08", "405,JBS-CONEX-08",
        "500,JBS-CONEX-09", "502,JBS-CONEX-09", "503,JBS-CONEX-09", "504,JBS-CONEX-09"})
    public void estadoQueNoEsDelServicio(int estado, String codigo) throws Exception {
        String location = estado / 100 == 3 ? "Location: http://127.0.0.1:1/portal\r\n" : "";
        try (ServidoresFase5.Crudo destino = new ServidoresFase5.Crudo(n -> ServidoresFase5.Accion.RESPONDER,
                respuesta("HTTP/1.1 " + estado + " X", location, "<html><body>pagina</body></html>"))) {
            SifenConfig c = haciaElCrudo(destino);
            ConnectionDiagnosis d = ConnectionProbe.diagnose(c, LegacyCores.of(c).connection(), "11");
            Assertions.assertFalse(d.isOk(), "HTTP " + estado + " no es sano: " + d);
            Assertions.assertEquals(yLosServicios("CONFIG", "DNS", "TCP"), nombres(d));
            ConnectionDiagnosis.Step http = d.getSteps().get(3);
            Assertions.assertEquals(codigo, http.getCode(), d.toString());
            Assertions.assertTrue(http.getMessage().contains("HTTP " + estado), http.getMessage());
            // D157: un 4xx no cambia reintentando; lo demás tiene un segundo intento
            List<String> gets = destino.pedidos().stream().filter(p -> !p.isEmpty()).toList();
            Assertions.assertEquals(estado / 100 == 4 ? 6 : 12, gets.size(), gets.toString());
            Assertions.assertTrue(gets.stream().allMatch(p -> p.startsWith("GET /de/ws/") && p.contains("?wsdl HTTP")),
                    "solo el WSDL de los servicios: no sigue la redirección");

            SifenException pedido = Assertions.assertThrows(SifenException.class,
                    () -> LegacyCores.of(c).queryRuc(1, c, GenerationCtx.getDefaultFromConfig(c), "80000001"));
            Assertions.assertEquals(pedido.getCode(), http.getCode(), "la sonda y el pedido clasifican igual");
        }
    }

    /**
     * I5-56: los estados que el pedido real da por buenos ({@code SOAPResponse.isRequestSuccessful}), con lo que
     * contesta el servicio (I5-107): su descripción (WSDL) o un mensaje SOAP.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "200|<definitions/>", "202|<definitions/>",
        "200|<?xml version='1.0' encoding='UTF-8'?><wsdl:definitions xmlns:wsdl='http://schemas.xmlsoap.org/wsdl/'/>",
        "200|<?xml version='1.0'?> <!-- <html> generado --> <wsdl:definitions xmlns:wsdl='x' name='sin cierre'>",
        "200|<env:Envelope xmlns:env='http://www.w3.org/2003/05/soap-envelope'><env:Body/></env:Envelope>"})
    public void contestaElServicio(int estado, String cuerpo) throws Exception {
        ConnectionDiagnosis d = diagnosticar(estado, cuerpo);
        Assertions.assertTrue(d.isOk(), d.toString());
    }

    /**
     * I5-107 (plan MKSIF, D147): con un estado bueno, lo que no es del servicio tampoco da la etapa por superada: el
     * pedido real contestaría {@code JBS-CONEX-10}, y la pantalla no puede decir «OK» mientras los envíos fallan.
     */
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "200|<html><body>Ingrese su usuario</body></html>", "202|<html><body>pagina</body></html>",
        "200|<!DOCTYPE html><html><body>definitions</body></html>",
        "200|<!-- <definitions/> --><html/>", "200|<rss version='2.0'/>", "200|<definitionsX/>",
        "200|{'definitions': 1}", "200|en mantenimiento", "200|''"})
    public void contestaOtroConEstadoBueno(int estado, String cuerpo) throws Exception {
        ConnectionDiagnosis d = diagnosticar(estado, cuerpo);
        Assertions.assertEquals("JBS-CONEX-10", ConnectionProbe.firstFailure(d).orElse("ninguna falla"), d.toString());
        ConnectionDiagnosis.Step http = d.getSteps().get(3);
        Assertions.assertEquals("QUERY_DE", http.getName());
        Assertions.assertTrue(http.getMessage().contains("HTTP " + estado), http.getMessage());
    }

    private static ConnectionDiagnosis diagnosticar(int estado, String cuerpo) throws Exception {
        try (ServidoresFase5.Crudo destino = new ServidoresFase5.Crudo(n -> ServidoresFase5.Accion.RESPONDER,
                respuesta("HTTP/1.1 " + estado + " X", "", cuerpo))) {
            SifenConfig c = haciaElCrudo(destino);
            return ConnectionProbe.diagnose(c, LegacyCores.of(c).connection(), "12");
        }
    }

    /**
     * I5-56 e I5-72: otro 2xx, un estado que no se puede leer y algo que ni siquiera es HTTP no los da por buenos el
     * pedido real, así que tampoco el diagnóstico, y los dos informan el mismo código.
     */
    @ParameterizedTest
    @ValueSource(strings = {"HTTP/1.1 201 X", "HTTP/1.1 203 X", "HTTP/1.1 206 X", "HTTP/1.1 nada", "SSH-2.0-servidor"})
    public void ningunEstadoDeError(String linea) throws Exception {
        try (ServidoresFase5.Crudo destino = new ServidoresFase5.Crudo(n -> ServidoresFase5.Accion.RESPONDER,
                respuesta(linea, "", "<html/>"))) {
            SifenConfig c = haciaElCrudo(destino);
            ConnectionDiagnosis d = ConnectionProbe.diagnose(c, LegacyCores.of(c).connection(), "14");
            Assertions.assertFalse(d.isOk(), d.toString());
            Assertions.assertFalse(d.getSteps().get(3).getMessage().contains("-1"), d.toString());

            SifenException pedido = Assertions.assertThrows(SifenException.class,
                    () -> LegacyCores.of(c).queryRuc(1, c, GenerationCtx.getDefaultFromConfig(c), "80000001"));
            Assertions.assertEquals(pedido.getCode(), ConnectionProbe.firstFailure(d).orElseThrow(), d.toString());
        }
    }

    /**
     * M5-41 y D145 (plan MKSIF): un {@code JBS-CONEX-10} no dice quién contestó. El texto no lo afirma y no
     * nombra a un proxy, que puede no existir: los rechazos del proxy son {@code JBS-CONEX-02} y {@code 11}.
     */
    @Test
    public void elTextoDeConex10NoAfirmaQuienContesto() {
        String mensaje = ErrorCode.JBS_CONEX_10.message(302);
        String accion = ErrorCode.JBS_CONEX_10.getAction();
        for (String t : List.of(mensaje, accion)) {
            Assertions.assertFalse(t.contains("proxy") || t.contains("portal") || t.contains("filtro"), t);
            Assertions.assertFalse(t.contains("no es de SIFEN") || t.contains("en lugar de SIFEN"), t);
        }
        Assertions.assertTrue(accion.contains("DNIT"), accion);
        Assertions.assertTrue(mensaje.contains("HTTP 302"), mensaje);
        Assertions.assertTrue(accion.contains("resolve"), "en un envío, resolver y no reenviar: " + accion);
    }
}
