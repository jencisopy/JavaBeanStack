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

import com.sun.net.httpserver.HttpServer;
import jakarta.xml.soap.SOAPMessage;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import javax.xml.namespace.QName;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.Constants;
import org.javabeanstack.sifen.internal.request.SoapHelper;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Tres ramas de la lectura de una respuesta en la conexión, contra un servidor HTTP local:
 *
 * <ul>
 * <li>una respuesta 4xx o 5xx que pasa el tope de {@link ResponseEnvelope#MAX_BYTES} da {@code JBS-CONEX-08} o
 * {@code JBS-CONEX-09}, con el largo declarado y sin declarar;</li>
 * <li>el borde: una respuesta de exactamente {@link ResponseEnvelope#MAX_BYTES} bytes se lee entera, y una de un byte
 * más no;</li>
 * <li>un receptor de eventos que lanza no corta el intercambio: sale el resultado, o la excepción de SIFEN, como sin
 * él.</li>
 * </ul>
 */
public class RespuestaTopeYReceptorTest {

    /** Un 4xx o un 5xx que pasa el tope da el código de su clase de estado, con el largo declarado y sin declarar. */
    @Test
    public void unError4xxO5xxQuePasaElTopeDaJbsConex08O09() throws Exception {
        try (Servidor s = new Servidor()) {
            s.responder(500, ResponseEnvelope.MAX_BYTES + 1L, true);
            tope(s, "JBS-CONEX-09", 500);
            s.responder(404, ResponseEnvelope.MAX_BYTES + 1L, false);
            tope(s, "JBS-CONEX-08", 404);
            s.responder(503, ResponseEnvelope.MAX_BYTES + 1L, false);
            tope(s, "JBS-CONEX-09", 503);
            s.responder(400, ResponseEnvelope.MAX_BYTES + 1L, true);
            tope(s, "JBS-CONEX-08", 400);
        }
    }

    /**
     * El borde del tope: exactamente {@link ResponseEnvelope#MAX_BYTES} bytes se leen enteros, con el largo declarado y
     * sin declarar; un byte más da {@code null}. Con un largo declarado mayor que el tope no se lee nada.
     */
    @Test
    public void unaRespuestaDeExactamenteElTopeSeLeeEntera() throws Exception {
        int max = ResponseEnvelope.MAX_BYTES;
        Assertions.assertEquals(67_108_864, max);
        Generada justa = new Generada(max);
        byte[] leidos = ResponseEnvelope.readCapped(justa, max, max);
        Assertions.assertNotNull(leidos, "con el largo declarado");
        Assertions.assertEquals(max, leidos.length);
        leidos = null;
        Generada sinLargo = new Generada(max);
        leidos = ResponseEnvelope.readCapped(sinLargo, -1, max);
        Assertions.assertNotNull(leidos, "sin el largo declarado");
        Assertions.assertEquals(max, leidos.length);
        leidos = null;
        Assertions.assertNull(ResponseEnvelope.readCapped(new Generada(max + 1L), -1, max),
                "un byte más, sin el largo declarado");
        Generada declaradaDeMas = new Generada(max + 1L);
        Assertions.assertNull(ResponseEnvelope.readCapped(declaradaDeMas, max + 1L, max),
                "un byte más, con el largo declarado");
        Assertions.assertEquals(0, declaradaDeMas.entregados, "con un largo declarado mayor que el tope no lee nada");
    }

    /** Un receptor que lanza no corta el intercambio: sale el resultado, o la excepción de SIFEN, como sin él. */
    @Test
    public void unReceptorQueLanzaNoCortaElIntercambio() throws Exception {
        byte[] ruc = FixturesSifen.recursoBytes("respuestas/consulta-ruc-0502.xml");
        AtomicInteger llamadas = new AtomicInteger();
        SifenConnection c = SifenConnection.create(e -> {
            llamadas.incrementAndGet();
            throw new IllegalStateException("el receptor falla");
        });
        try (Servidor s = new Servidor()) {
            s.responder(200, ruc);
            Assertions.assertEquals(200, c.exchange(FixturesSifen.configuracion(), s.url(), mensaje()).getStatus());
            s.responder(200, "<html><body>portal</body></html>".getBytes(StandardCharsets.UTF_8));
            SifenException e = Assertions.assertThrows(SifenException.class,
                    () -> c.exchange(FixturesSifen.configuracion(), s.url(), mensaje()));
            Assertions.assertEquals("JBS-CONEX-10", e.getCode(), e.getTechnicalDetail());
        }
        Assertions.assertEquals(2, llamadas.get(), "el receptor recibió los dos eventos");
    }

    // ------------------------------------------------------------------ ayudantes

    private static void tope(Servidor s, String codigo, int estado) throws Exception {
        SifenException e = Assertions.assertThrows(SifenException.class,
                () -> SifenConnection.create().exchange(FixturesSifen.configuracion(), s.url(), mensaje()));
        Assertions.assertEquals(codigo, e.getCode(), e.getTechnicalDetail());
        Assertions.assertEquals("HTTP " + estado + ", respuesta de más de " + ResponseEnvelope.MAX_BYTES + " bytes",
                e.getTechnicalDetail());
    }

    private static SOAPMessage mensaje() throws Exception {
        SOAPMessage m = SoapHelper.createSoapMessage();
        m.getSOAPBody().addBodyElement(new QName(Constants.SIFEN_NS_URI, "rEnviConsRUC"))
                .addChildElement("dRUCCons").setTextContent("80123456");
        return m;
    }

    /** Flujo de {@code n} bytes generados al leer, sin reservarlos de antemano; cuenta lo que entregó. */
    private static final class Generada extends InputStream {
        private final long total;
        private long entregados;

        Generada(long total) {
            this.total = total;
        }

        @Override
        public int read() {
            if (entregados >= total) {
                return -1;
            }
            entregados++;
            return 'x';
        }

        @Override
        public int read(byte[] b, int off, int len) {
            if (entregados >= total) {
                return -1;
            }
            int n = (int) Math.min(len, total - entregados);
            Arrays.fill(b, off, off + n, (byte) 'x');
            entregados += n;
            return n;
        }
    }

    /**
     * Servidor HTTP local: responde un cuerpo dado o {@code n} bytes generados, con el estado indicado, con el largo
     * declarado o por partes.
     */
    private static final class Servidor implements AutoCloseable {
        private final HttpServer servidor;
        private volatile int estado = 200;
        private volatile byte[] cuerpo = new byte[0];
        private volatile long generados = -1;
        private volatile boolean declarado = true;

        Servidor() throws IOException {
            servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            servidor.createContext("/", x -> {
                try (InputStream in = x.getRequestBody()) {
                    in.readAllBytes();
                }
                try {
                    if (generados >= 0) {
                        x.sendResponseHeaders(estado, declarado ? generados : 0);
                        byte[] trozo = new byte[64 * 1024];
                        Arrays.fill(trozo, (byte) 'x');
                        try (OutputStream out = x.getResponseBody()) {
                            for (long n = 0; n < generados; n += trozo.length) {
                                out.write(trozo, 0, (int) Math.min(trozo.length, generados - n));
                            }
                        }
                    } else {
                        byte[] b = cuerpo;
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
            generados = -1;
            cuerpo = b;
        }

        void responder(int codigo, long bytes, boolean conLargo) {
            estado = codigo;
            generados = bytes;
            declarado = conLargo;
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
