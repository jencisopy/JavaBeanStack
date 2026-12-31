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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import jakarta.xml.soap.SOAPMessage;
import org.javabeanstack.sifen.api.ConnectionDiagnosis;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.response.RespuestaConsultaDE;
import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.SOAPResponse;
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
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * El diagnóstico de conexión, servicio por servicio (plan MKSIF, §8.16, D157; CA8-16a a CA8-16e), contra
 * {@link SifenSimulator}: qué servicio falla, cuándo es solo un aviso, el segundo intento y el tope de tiempo.
 */
public class ConnectionProbeServicesTest {
    /** Las etapas de los servicios, en el orden en que se prueban. */
    static final List<String> SERVICIOS = List.of("QUERY_DE", "SEND", "SEND_BATCH", "EVENT", "QUERY_BATCH", "QUERY_RUC");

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

    private static ConnectionDiagnosis diagnosticar(SifenConfig c) {
        return ConnectionProbe.diagnose(c, SifenConnection.create(), "0badcafe");
    }

    private static ConnectionDiagnosis diagnosticar() {
        return diagnosticar(sim.config());
    }

    private static ConnectionDiagnosis.Step etapa(ConnectionDiagnosis d, String nombre) {
        return d.getSteps().stream().filter(s -> nombre.equals(s.getName())).findFirst()
                .orElseThrow(() -> new AssertionError("falta la etapa " + nombre + ": " + d));
    }

    /** Las etapas de servicio que no salieron bien. */
    private static List<String> caidos(ConnectionDiagnosis d) {
        return d.getSteps().stream().filter(s -> !s.isOk()).map(ConnectionDiagnosis.Step::getName).toList();
    }

    private static String etapaDe(SimulatedService s) {
        return switch (s) {
            case QUERY_DE -> ConnectionDiagnosis.QUERY_DE;
            case RECEIVE_DE -> ConnectionDiagnosis.SEND;
            case RECEIVE_BATCH -> ConnectionDiagnosis.SEND_BATCH;
            case EVENT -> ConnectionDiagnosis.EVENT;
            case QUERY_BATCH -> ConnectionDiagnosis.QUERY_BATCH;
            case QUERY_RUC -> ConnectionDiagnosis.QUERY_RUC;
        };
    }

    /** CA8-16a y CA8-16d: una etapa por servicio, y a cada uno solo el {@code GET} de su WSDL. */
    @Test
    public void unaEtapaPorServicioSinEnviarNada() {
        ConnectionDiagnosis d = diagnosticar();
        Assertions.assertTrue(d.isOk(), d.toString());
        Assertions.assertFalse(d.hasWarnings(), d.toString());
        List<String> nombres = d.getSteps().stream().map(ConnectionDiagnosis.Step::getName).toList();
        Assertions.assertEquals(List.of("CONFIG", "DNS", "TCP", "TLS"), nombres.subList(0, 4));
        Assertions.assertEquals(SERVICIOS, nombres.subList(4, nombres.size()));
        Assertions.assertEquals(SERVICIOS, sim.requests().stream().map(r -> etapaDe(r.getService())).toList(),
                "un pedido a cada servicio");
        for (RecordedRequest r : sim.requests()) {
            Assertions.assertEquals("GET", r.getMethod(), r.toString());
            Assertions.assertEquals("", r.getBody(), "sin cuerpo: ningún documento");
        }
    }

    /** CA8-16b y CA8-16e: «Consulta RUC» contesta vacío, como SIFEN-test: la conexión sirve, con un aviso. */
    @Test
    public void soloConsultaRucEsUnAviso() {
        sim.on(SimulatedService.QUERY_RUC, Scenario.emptyBody());
        ConnectionDiagnosis d = diagnosticar();
        Assertions.assertTrue(d.isOk(), d.toString());
        Assertions.assertEquals(List.of("QUERY_RUC"), caidos(d), "la respuesta vacía no se da por buena");
        ConnectionDiagnosis.Step ruc = etapa(d, "QUERY_RUC");
        Assertions.assertEquals("JBS-CONEX-10", ruc.getCode());
        Assertions.assertFalse(ruc.getMessage().isEmpty());
        Assertions.assertTrue(ruc.isWarning(), d.toString());
        Assertions.assertTrue(d.hasWarnings(), d.toString());
    }

    /** CA8-16c: cualquier otro servicio caído es un error, con su nombre, y no corta los demás. */
    @ParameterizedTest
    @EnumSource(value = SimulatedService.class, mode = EnumSource.Mode.EXCLUDE, names = "QUERY_RUC")
    public void otroServicioCaidoEsUnError(SimulatedService servicio) {
        sim.on(servicio, Scenario.connectionCut());
        ConnectionDiagnosis d = diagnosticar();
        Assertions.assertFalse(d.isOk(), d.toString());
        Assertions.assertFalse(d.hasWarnings(), d.toString());
        Assertions.assertEquals(List.of(etapaDe(servicio)), caidos(d), "los demás se prueban igual");
        Assertions.assertEquals("JBS-CONEX-07", etapa(d, etapaDe(servicio)).getCode());
    }

    /** Con otro servicio caído, el de «Consulta RUC» también es un error: el aviso es solo si falla nada más que ese. */
    @Test
    public void consultaRucConOtroCaidoEsUnError() {
        sim.on(SimulatedService.QUERY_RUC, Scenario.emptyBody()).on(SimulatedService.EVENT, Scenario.badGateway());
        ConnectionDiagnosis d = diagnosticar();
        Assertions.assertFalse(d.isOk(), d.toString());
        Assertions.assertFalse(d.hasWarnings(), d.toString());
        Assertions.assertEquals(List.of("EVENT", "QUERY_RUC"), caidos(d));
    }

    /**
     * CA8-16e: lo que no es del servicio no se da por bueno en ninguno. El corte no se prueba acá: el JDK ya repite por
     * su cuenta un {@code GET} cortado sin respuesta.
     */
    @ParameterizedTest
    @CsvSource({"RECEIVE_DE,vacia", "RECEIVE_DE,pagina", "RECEIVE_DE,502", "QUERY_RUC,vacia", "QUERY_RUC,502"})
    public void unaFallaPasajeraTieneSegundoIntento(SimulatedService servicio, String falla) {
        Scenario s = switch (falla) {
            case "vacia" -> Scenario.emptyBody();
            case "pagina" -> Scenario.notSoap();
            default -> Scenario.badGateway();
        };
        sim.once(servicio, s);
        ConnectionDiagnosis d = diagnosticar();
        Assertions.assertTrue(d.isOk(), d.toString());
        Assertions.assertEquals(List.of(), caidos(d), "el segundo intento salió bien");
        Assertions.assertEquals(2, sim.requests(servicio).size());
        Assertions.assertEquals(7, sim.requests().size(), "solo se repite el que falló");

        sim.reset();
        sim.on(servicio, s);
        Assertions.assertEquals(List.of(etapaDe(servicio)), caidos(diagnosticar()));
        Assertions.assertEquals(2, sim.requests(servicio).size(), "dos intentos y no más");
    }

    /** El segundo intento va después de probar los demás: SIFEN-test cortó dos pedidos seguidos con 90 ms entre uno y otro. */
    @Test
    public void elSegundoIntentoVaAlFinal() {
        sim.once(SimulatedService.RECEIVE_BATCH, Scenario.emptyBody());
        diagnosticar();
        List<String> orden = sim.requests().stream().map(r -> etapaDe(r.getService())).toList();
        Assertions.assertEquals(7, orden.size(), orden.toString());
        Assertions.assertEquals("SEND_BATCH", orden.get(6), orden.toString());
    }

    /** Un 4xx no cambia reintentando. */
    @Test
    public void un4xxNoSeReintenta() {
        sim.on(SimulatedService.EVENT, Scenario.body(404, "text/plain", "no existe"));
        ConnectionDiagnosis d = diagnosticar();
        Assertions.assertEquals("JBS-CONEX-08", etapa(d, "EVENT").getCode());
        Assertions.assertEquals(1, sim.requests(SimulatedService.EVENT).size());
        Assertions.assertEquals(List.of("EVENT"), caidos(d));
    }

    /**
     * Tope de tiempo: un servicio que no contesta no espera los 60 s de la configuración de fábrica, sino dos intentos de
     * {@link ConnectionProbe#SERVICE_TIMEOUT_MS}, y el mensaje dice lo que se esperó.
     */
    @Test
    public void unServicioMudoNoEsperaElTiempoDeLaConfiguracion() {
        sim.on(SimulatedService.EVENT, Scenario.noResponse());
        long t = System.nanoTime();
        ConnectionDiagnosis d = diagnosticar();
        long s = TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - t);
        Assertions.assertEquals(List.of("EVENT"), caidos(d));
        Assertions.assertEquals("JBS-CONEX-05", etapa(d, "EVENT").getCode());
        Assertions.assertTrue(etapa(d, "EVENT").getMessage().contains("en 5 s"), etapa(d, "EVENT").getMessage());
        Assertions.assertTrue(s >= 9 && s < 20, "tardó " + s + " s");
    }

    /** Un tiempo de la configuración más corto se respeta. Con los seis mudos hay dos intentos de cada uno, si alcanza el tope. */
    @Test
    public void todosMudosConElTopeDeReintentos() {
        for (SimulatedService s : SimulatedService.values()) {
            sim.on(s, Scenario.noResponse());
        }
        SifenConfig c = sim.config();
        c.setHttpReadTimeout(500);
        long t = System.nanoTime();
        ConnectionDiagnosis d = ConnectionProbe.diagnose(c, SifenConnection.create(), "1", null, Duration.ofMinutes(1));
        Assertions.assertEquals(SERVICIOS, caidos(d));
        Assertions.assertFalse(d.isOk() || d.hasWarnings(), d.toString());
        Assertions.assertEquals(12, sim.requests().size(), "dos intentos de cada uno");
        Assertions.assertTrue(TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - t) < 20, "seis servicios, dos veces medio segundo");

        int antes = sim.requests().size();
        d = ConnectionProbe.diagnose(c, SifenConnection.create(), "2", null, Duration.ZERO);
        Assertions.assertEquals(SERVICIOS, caidos(d));
        Assertions.assertEquals(6, sim.requests().size() - antes, "pasado el tope no se reintenta, pero todos se prueban una vez");
    }

    /** Una conexión que cuenta los descartes del contexto TLS y usa el contexto dado desde el segundo pedido. */
    private static final class ConexionContada implements SifenConnection {
        private final SifenConnection real = SifenConnection.create();
        private final SSLContext segundo;
        private int contextos;
        private int descartes;

        private ConexionContada(SSLContext segundo) {
            this.segundo = segundo;
        }

        @Override
        public SOAPResponse exchange(SifenConfig config, String url, SOAPMessage message) {
            throw new AssertionError("el diagnóstico no envía mensajes");
        }

        @Override
        public SSLContext tlsContext(SifenConfig config) throws SifenException {
            return ++contextos > 1 && segundo != null ? segundo : real.tlsContext(config);
        }

        @Override
        public void invalidate() {
            descartes++;
            real.invalidate();
        }

        @Override
        public void close() {
            real.close();
        }
    }

    /** M8-106: la conexión es la de los envíos en curso: su contexto TLS se descarta una vez por prueba, y no por servicio. */
    @Test
    public void elContextoTlsSeDescartaUnaSolaVez() {
        for (SimulatedService s : SimulatedService.values()) {
            sim.on(s, Scenario.connectionCut());
        }
        ConexionContada conexion = new ConexionContada(null);
        Assertions.assertEquals(SERVICIOS, caidos(ConnectionProbe.diagnose(sim.config(), conexion, "1")));
        Assertions.assertEquals(1, conexion.descartes);

        sim.reset();
        sim.on(SimulatedService.EVENT, Scenario.badGateway()).on(SimulatedService.QUERY_RUC, Scenario.emptyBody());
        conexion = new ConexionContada(null);
        Assertions.assertEquals(List.of("EVENT", "QUERY_RUC"), caidos(ConnectionProbe.diagnose(sim.config(), conexion, "2")));
        Assertions.assertEquals(0, conexion.descartes, "SIFEN contestó: el contexto TLS sirve");
    }

    /** M8-149: si la que se corta es la consulta real, su intercambio ya descartó el contexto que usó: no se descarta otro. */
    @Test
    public void laConsultaRealNoDescartaElContextoTls() {
        ConexionContada conexion = new ConexionContada(null);
        ConnectionDiagnosis d = ConnectionProbe.diagnose(sim.config(), conexion, "1", (c, cdc) -> {
            throw SifenException.of(ErrorCode.JBS_CONEX_05, "prueba", null, 5);
        });
        Assertions.assertEquals("JBS-CONEX-05", etapa(d, "PROCESSING").getCode());
        Assertions.assertEquals(0, conexion.descartes);
    }

    /** M8-111 (d): una falla TLS en el primer servicio es del camino: una sola etapa HTTP y no se sigue. */
    @Test
    public void unaFallaTlsEnElPrimerServicioEsDelCamino() throws Exception {
        SSLContext desconfiado = SSLContext.getInstance("TLS");
        desconfiado.init(null, new TrustManager[] {new Desconfiado()}, null);
        ConexionContada conexion = new ConexionContada(desconfiado);
        ConnectionDiagnosis d = ConnectionProbe.diagnose(sim.config(), conexion, "3");
        Assertions.assertEquals(List.of("CONFIG", "DNS", "TCP", "TLS", "HTTP"),
                d.getSteps().stream().map(ConnectionDiagnosis.Step::getName).toList());
        Assertions.assertEquals("JBS-CONEX-06", etapa(d, "HTTP").getCode());
        Assertions.assertFalse(d.isOk() || d.hasWarnings(), d.toString());
        Assertions.assertEquals(0, sim.requests().size());
        Assertions.assertEquals(1, conexion.descartes);
    }

    /** Rechaza el certificado de cualquier servidor. El almacén de la JVM no sirve: el simulador lo cambia por el suyo. */
    private static final class Desconfiado implements X509TrustManager {
        @Override
        public void checkClientTrusted(X509Certificate[] chain, String authType) {
            // no se usa: del lado del cliente
        }

        @Override
        public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
            throw new CertificateException("el certificado del servidor no es de confianza");
        }

        @Override
        public X509Certificate[] getAcceptedIssuers() {
            return new X509Certificate[0];
        }
    }

    /** M8-111 (b): «Consulta RUC» que rechaza el pedido también es un aviso, sin segundo intento. */
    @Test
    public void consultaRucCon4xxEsUnAvisoSinSegundoIntento() {
        sim.on(SimulatedService.QUERY_RUC, Scenario.body(404, "text/plain", "no existe"));
        ConnectionDiagnosis d = diagnosticar();
        Assertions.assertTrue(d.isOk() && d.hasWarnings(), d.toString());
        Assertions.assertEquals("JBS-CONEX-08", etapa(d, "QUERY_RUC").getCode());
        Assertions.assertEquals(1, sim.requests(SimulatedService.QUERY_RUC).size());
    }

    /** D162: la consulta real que revienta es una falla de esa etapa: no lanza ni tapa las demás. */
    @Test
    public void unaConsultaQueRevientaNoTapaLoDemas() {
        for (Throwable t : List.of(new IllegalStateException("x"), new NoClassDefFoundError("x"))) {
            ConnectionDiagnosis d = ConnectionProbe.diagnose(sim.config(), SifenConnection.create(), "1", (c, cdc) -> {
                if (t instanceof Error e) {
                    throw e;
                }
                throw (RuntimeException) t;
            });
            Assertions.assertEquals(List.of("PROCESSING"), caidos(d));
            Assertions.assertEquals("JBS-INT-00", etapa(d, "PROCESSING").getCode());
        }
    }

    /** D162: pasado el tope no hay segundo intento, y la configuración que se usa no es la del cliente. */
    @Test
    public void laConsultaRealRespetaElTopeYNoTocaLaConfiguracion() {
        SifenConfig c = sim.config();
        c.setMaxRetries(3);
        List<SifenConfig> usadas = new ArrayList<>();
        ConnectionDiagnosis d = ConnectionProbe.diagnose(c, SifenConnection.create(), "1", (q, cdc) -> {
            usadas.add(q);
            RespuestaConsultaDE r = new RespuestaConsultaDE();
            r.setdCodRes("0160");
            return r;
        }, Duration.ZERO);
        Assertions.assertEquals("JBS-CONEX-12", etapa(d, "PROCESSING").getCode());
        Assertions.assertEquals(1, usadas.size());
        Assertions.assertNotSame(c, usadas.get(0));
        Assertions.assertEquals(0, usadas.get(0).getMaxRetries());
        Assertions.assertEquals(3, c.getMaxRetries());
        Assertions.assertTrue(c.getHttpReadTimeout() > ConnectionProbe.SERVICE_TIMEOUT_MS, "la del cliente no cambia");
    }

    /** M8-111 (c): el aviso se conserva al serializar y se ve en {@code toString}. */
    @Test
    public void elAvisoSeSerializaYSeMuestra() throws Exception {
        ConnectionDiagnosis d = ConnectionDiagnosis.of(List.of(ConnectionDiagnosis.Step.ok("SEND", 1),
                ConnectionDiagnosis.Step.warning("QUERY_RUC", 2, "JBS-CONEX-10", "mensaje")), "1");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
            out.writeObject(d);
        }
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            ConnectionDiagnosis leido = (ConnectionDiagnosis) in.readObject();
            Assertions.assertTrue(leido.isOk() && leido.hasWarnings() && etapa(leido, "QUERY_RUC").isWarning());
            Assertions.assertFalse(etapa(leido, "SEND").isWarning());
            Assertions.assertEquals("ConnectionDiagnosis[ok=true, [SEND ok 1 ms, QUERY_RUC JBS-CONEX-10 (aviso) 2 ms], op=1]",
                    leido.toString());
        }
    }
}
