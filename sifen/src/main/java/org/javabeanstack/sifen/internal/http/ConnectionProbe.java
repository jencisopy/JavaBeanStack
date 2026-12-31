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
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.Socket;
import java.net.URI;
import java.net.URL;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.javabeanstack.sifen.api.ConnectionDiagnosis;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.response.RespuestaConsultaDE;
import org.javabeanstack.sifen.core.exceptions.ErrorCategory;
import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.validation.ValidationMessages;
import org.javabeanstack.sifen.internal.facade.ExceptionTranslator;
import org.javabeanstack.sifen.internal.util.SifenUtil;

/**
 * Diagnóstico de la conexión con SIFEN por etapas, sin enviar ningún documento (plan JBSSIF, §5.3;
 * RF10, M0-09). Es lo que {@code ISifenClient.checkConnection()} devuelve cuando la fachada lo cablea
 * (carril F); reemplaza la etapa {@code NOT_AVAILABLE} de §10.2.
 *
 * <p>Etapas, en orden. Las del camino se prueban una vez y la primera que falla corta las siguientes:</p>
 * <ol>
 *   <li>{@value #CONFIG}: la URL base es absoluta y {@code https} ({@code JBS-CFG-03}/{@code JBS-CFG-04});
 *       con {@code http://} sigue, porque es una prueba local;</li>
 *   <li>{@value #PROXY}: si hay proxy (el de la configuración, o el que elige el {@code ProxySelector} de
 *       la JVM), se conecta por TCP con él ({@code JBS-CONEX-02});</li>
 *   <li>{@value #DNS} y {@value #TCP}: sin proxy, resuelve el nombre ({@code JBS-CONEX-01}) y abre la
 *       conexión TCP ({@code JBS-CONEX-03}/{@code JBS-CONEX-04});</li>
 *   <li>{@value #TLS}: sin proxy, el saludo TLS con el certificado de cliente de la conexión
 *       ({@code JBS-CERT-*} si no se carga, {@code JBS-CONEX-06} si el saludo falla);</li>
 *   <li>una etapa por servicio ({@link ConnectionDiagnosis#QUERY_DE}, {@code SEND}, {@code SEND_BATCH},
 *       {@code EVENT}, {@code QUERY_BATCH} y {@code QUERY_RUC}; plan MKSIF, D157): un {@code GET} de su WSDL por el
 *       mismo camino que un pedido (proxy, TLS), sin seguir redirecciones. Que falle una no corta las demás. La etapa
 *       se da por superada con los estados que el pedido real toma por buenos (200 y 202) y con ningún otro (plan
 *       MKSIF, I5-56). Los demás llevan el código que daría el pedido: 407 es del proxy ({@code JBS-CONEX-02}/{@code JBS-CONEX-11}),
 *       3xx {@code JBS-CONEX-10}, 4xx {@code JBS-CONEX-08}, 5xx {@code JBS-CONEX-09}, y otro 2xx o una
 *       respuesta sin estado, {@code JBS-RESP-02} ({@code UrlSifenConnection.errorOf}); un 5xx del proxy al
 *       abrir el túnel también es {@code JBS-CONEX-09}. Con un estado bueno se mira además quién contesta
 *       (plan MKSIF, I5-107): si la respuesta no es la descripción del servicio (WSDL) ni un mensaje SOAP, como
 *       una página web o una respuesta vacía, es {@code JBS-CONEX-10}, lo mismo que daría el pedido.</li>
 *   <li>{@link ConnectionDiagnosis#PROCESSING} (plan MKSIF, D162), solo si el servicio de consulta de documentos salió
 *       bien: una consulta real, la de un CDC que no existe, porque SIFEN puede publicar sus WSDL y no estar procesando
 *       nada. Es correcta con cualquiera de sus resultados ({@link #QUERY_RESULTS}). Con un 0160 o la respuesta de otro
 *       servicio, SIFEN no está procesando: {@code JBS-CONEX-12}. Con otra respuesta no se sabe la causa: {@code
 *       JBS-CONEX-13}, con el código que dio. Una respuesta vacía es {@code JBS-CONEX-10}, como en un servicio, y una
 *       falla de transporte conserva el suyo.</li>
 * </ol>
 * <p><b>Segundo intento</b>: después de probar los seis, se repiten los que fallaron por algo que puede ser pasajero
 * ({@link #TRANSIENT}); vale el resultado del segundo. <b>Aviso</b>: si lo único que falla es la consulta de RUC, su
 * etapa es un aviso ({@code Step.isWarning()}), porque no se usa para emitir. <b>Tiempo</b>: cada espera de un servicio
 * dura a lo sumo {@link #SERVICE_TIMEOUT_MS} y no se empieza un segundo intento pasado {@link #RETRY_LIMIT}: seis
 * servicios que no contestan tardan cerca de un minuto, y no doce veces el tiempo de lectura de la configuración.</p>
 *
 * <p>Con TLS 1.3 el cliente da por terminado el saludo antes de que el servidor revise su certificado:
 * un certificado de cliente rechazado puede pasar la etapa {@value #TLS} y fallar en el primer servicio.
 * Por proxy no hay etapas {@value #DNS}, {@value #TCP} ni {@value #TLS} propias (las hace el túnel):
 * las cubre el pedido a cada servicio. Si el primero falla por el proxy, el certificado o la configuración, no es de
 * ese servicio sino del camino, y a los demás les pasaría lo mismo: se informa una sola etapa {@value #HTTP} y no se
 * sigue (tampoco se repite seis veces una credencial que el proxy rechaza).</p>
 *
 * <p>Cada etapa informa su duración en milisegundos y, si falla, el código y el mensaje para pantalla.
 * Nunca lanza. Como un diagnóstico es para la pantalla de soporte, si queda una falla de
 * transporte descarta además el contexto TLS de la conexión, una sola vez, al terminar.</p>
 */
public final class ConnectionProbe {
    /** Etapa de la configuración de la URL. */
    public static final String CONFIG = "CONFIG";
    /** Etapa del proxy. */
    public static final String PROXY = "PROXY";
    /** Etapa de la resolución del nombre. */
    public static final String DNS = "DNS";
    /** Etapa de la conexión TCP. */
    public static final String TCP = "TCP";
    /** Etapa del saludo TLS. */
    public static final String TLS = "TLS";
    /** Etapa del pedido HTTP, cuando lo que falla no es de un servicio sino del camino, común a todos. */
    public static final String HTTP = "HTTP";

    private static final Logger LOGGER = LogManager.getLogger(ConnectionProbe.class);

    /** Elementos raíz de lo que contesta el servicio: su descripción (WSDL) o un mensaje SOAP. */
    private static final Set<String> SERVICE_ROOTS = Set.of("definitions", "Envelope");
    /** Lo que se lee de la respuesta: alcanza de sobra para llegar al elemento raíz. */
    private static final int MAX_READ = 64 * 1024;

    /** Tope de cada espera (conectar, leer) en la prueba de un servicio: uno sano contesta en unos 100 ms. */
    static final int SERVICE_TIMEOUT_MS = 5_000;
    /** Pasado este tiempo desde el primer servicio no se empieza ningún segundo intento. */
    static final Duration RETRY_LIMIT = Duration.ofSeconds(60);
    /** Espera antes de repetir la consulta real: SIFEN-test cortó pedidos seguidos con 90 ms entre uno y otro. */
    private static final long QUERY_RETRY_DELAY_MS = 1_000;
    /** Fallas que pueden ser pasajeras: tienen un segundo intento. */
    private static final Set<String> TRANSIENT = Stream.of(ErrorCode.JBS_CONEX_01, ErrorCode.JBS_CONEX_03,
            ErrorCode.JBS_CONEX_04, ErrorCode.JBS_CONEX_05, ErrorCode.JBS_CONEX_07, ErrorCode.JBS_CONEX_09,
            ErrorCode.JBS_CONEX_10, ErrorCode.JBS_CONEX_12, ErrorCode.JBS_CONEX_13, ErrorCode.JBS_RESP_02)
            .map(ErrorCode::getCode).collect(Collectors.toUnmodifiableSet());

    /** Fallas de transporte: SIFEN no llegó a contestar, así que el contexto TLS se descarta. */
    private static final Set<String> TRANSPORT = Stream.of(ErrorCode.JBS_CONEX_01, ErrorCode.JBS_CONEX_03,
            ErrorCode.JBS_CONEX_04, ErrorCode.JBS_CONEX_05, ErrorCode.JBS_CONEX_06, ErrorCode.JBS_CONEX_07)
            .map(ErrorCode::getCode).collect(Collectors.toUnmodifiableSet());

    /**
     * CDC de la consulta real: bien formado, con su dígito verificador, y de un documento que no puede existir, porque su
     * fecha, 01/01/2018, es anterior a la factura electrónica. El RUC es uno cualquiera con su dígito verificador.
     */
    static final String PROBE_CDC = "01801234565001001000000122018010110000000019";
    /**
     * Los resultados de una consulta por CDC (MT v150, Tabla G y §12.3.4.3): no existe, el certificado no tiene permiso
     * para verlo y encontrado. SIFEN da cualquiera de los tres solo después de leer el pedido y buscar el documento.
     */
    private static final Set<String> QUERY_RESULTS = Set.of("0420", "0421", "0422");
    /** «XML Mal Formado.»: a un pedido fijo y bien armado, dice que SIFEN no lo está procesando. */
    private static final String MALFORMED = "0160";

    /** La consulta de un documento por su CDC: la hace el motor, que es quien conoce el pedido. */
    @FunctionalInterface
    public interface DocumentQuery {
        /**
         * Consulta el documento una vez.
         *
         * @param config configuración con que se hace el pedido.
         * @param cdc    CDC.
         * @return la respuesta, con su {@code dCodRes}.
         * @throws SifenException con el código de la falla.
         */
        RespuestaConsultaDE answer(SifenConfig config, String cdc) throws SifenException;
    }

    /** Un servicio de SIFEN: el nombre de su etapa y la URL de su WSDL. */
    private record Service(String name, URL url) {
    }

    private ConnectionProbe() {
    }

    /**
     * Diagnostica la conexión de la configuración.
     *
     * @param config      configuración.
     * @param connection  conexión del motor (su contexto TLS); no puede ser {@code null}.
     * @param operationId id de operación que va en el resultado.
     * @param query       consulta real con que termina el diagnóstico; no puede ser {@code null}.
     * @return el diagnóstico; nunca {@code null} ni lanza.
     */
    public static ConnectionDiagnosis diagnose(SifenConfig config, SifenConnection connection, String operationId,
            DocumentQuery query) {
        return diagnose(config, connection, operationId, query, RETRY_LIMIT);
    }

    /** Solo la conexión, sin la consulta real (pruebas). */
    static ConnectionDiagnosis diagnose(SifenConfig config, SifenConnection connection, String operationId) {
        return diagnose(config, connection, operationId, null, RETRY_LIMIT);
    }

    /**
     * {@link #diagnose(SifenConfig, SifenConnection, String, DocumentQuery)} con otro límite para los segundos intentos
     * (pruebas); con {@code query} nula no hay etapa {@link ConnectionDiagnosis#PROCESSING}.
     */
    static ConnectionDiagnosis diagnose(SifenConfig config, SifenConnection connection, String operationId,
            DocumentQuery query, Duration retryLimit) {
        List<ConnectionDiagnosis.Step> steps = new ArrayList<>();
        try {
            run(config, connection, steps, query, retryLimit);
        } catch (RuntimeException e) {
            LOGGER.error("[{}] {} en el diagnóstico de conexión ({})", OperationContext.label(operationId),
                    ErrorCode.JBS_INT_00.getCode(), e.getClass().getName());
            steps.add(ConnectionDiagnosis.Step.failed("INTERNAL", 0, ErrorCode.JBS_INT_00.getCode(), ErrorCode.JBS_INT_00.message()));
        }
        ConnectionDiagnosis d = ConnectionDiagnosis.of(steps, operationId);
        LOGGER.info("[{}] Diagnóstico de conexión: {}", OperationContext.label(operationId),
                d.hasWarnings() ? "correcto, con un aviso" : d.isOk() ? "correcto" : "con fallas");
        return d;
    }

    private static void run(SifenConfig config, SifenConnection connection, List<ConnectionDiagnosis.Step> steps,
            DocumentQuery query, Duration retryLimit) {
        long t0 = System.nanoTime();
        if (config == null) {
            steps.add(rule(CONFIG, t0, "JBS-CFG-01"));
            return;
        }
        String base = SifenUtil.coalesce(config.getBaseUrl(), config.getLocalBaseUrl());
        List<Service> services;
        try {
            services = services(config, base);
        } catch (IllegalArgumentException | IOException | NullPointerException e) {
            steps.add(rule(CONFIG, t0, "JBS-CFG-03"));
            return;
        }
        URL url = services.get(0).url(); // el camino hasta el servidor es el mismo para todos
        String protocolo = url.getProtocol();
        if (!"https".equalsIgnoreCase(protocolo) && !"http".equalsIgnoreCase(protocolo)) {
            steps.add(rule(CONFIG, t0, "JBS-CFG-04"));
            return;
        }
        int puerto = url.getPort() > 0 ? url.getPort() : url.getDefaultPort();
        steps.add(ConnectionDiagnosis.Step.ok(CONFIG, ms(t0)));

        // proxy: el de la configuración o el que elegiría la JVM para esta URL
        Proxy proxy;
        try {
            proxy = UrlSifenConnection.proxyOf(config);
        } catch (SifenException e) {
            steps.add(ConnectionDiagnosis.Step.failed(PROXY, 0, e.getCode(), e.getUserMessage()));
            return;
        }
        if (proxy == null) {
            proxy = jvmProxy(url);
        }
        int timeout = config.getHttpConnectTimeout();
        if (proxy != null && proxy.type() == Proxy.Type.HTTP) {
            long t = System.nanoTime();
            InetSocketAddress a = (InetSocketAddress) proxy.address();
            String texto = a.getHostString() + ":" + a.getPort();
            try (Socket s = new Socket()) {
                s.connect(a.isUnresolved() ? new InetSocketAddress(a.getHostString(), a.getPort()) : a, timeout);
                steps.add(ConnectionDiagnosis.Step.ok(PROXY, ms(t)));
            } catch (IOException | RuntimeException e) {
                steps.add(failed(PROXY, t, ErrorCode.JBS_CONEX_02, texto));
                return;
            }
        } else {
            long t = System.nanoTime();
            InetAddress ip;
            try {
                ip = InetAddress.getByName(url.getHost());
                steps.add(ConnectionDiagnosis.Step.ok(DNS, ms(t)));
            } catch (IOException e) {
                steps.add(failed(DNS, t, ErrorCode.JBS_CONEX_01, url.getHost()));
                return;
            }
            t = System.nanoTime();
            try (Socket s = new Socket()) {
                s.connect(new InetSocketAddress(ip, puerto), timeout);
                steps.add(ConnectionDiagnosis.Step.ok(TCP, ms(t)));
            } catch (IOException e) {
                ErrorCode c = ExceptionTranslator.translate(e, ExceptionTranslator.Stage.TRANSPORT).orElse(ErrorCode.JBS_CONEX_03);
                steps.add(failed(TCP, t, c, argument(c, url.getHost(), config.getHttpConnectTimeout(), config.getHttpReadTimeout())));
                return;
            }
            if ("https".equalsIgnoreCase(protocolo)) {
                t = System.nanoTime();
                SSLContext ctx;
                try {
                    ctx = connection.tlsContext(config);
                } catch (SifenException e) {
                    steps.add(ConnectionDiagnosis.Step.failed(TLS, ms(t), e.getCode(), e.getUserMessage()));
                    return;
                }
                try (Socket plano = new Socket()) {
                    plano.connect(new InetSocketAddress(ip, puerto), timeout);
                    plano.setSoTimeout(config.getHttpReadTimeout());
                    try (SSLSocket tls = (SSLSocket) ctx.getSocketFactory().createSocket(plano, url.getHost(), puerto, false)) {
                        tls.startHandshake();
                    }
                    steps.add(ConnectionDiagnosis.Step.ok(TLS, ms(t)));
                } catch (IOException e) {
                    connection.invalidate();
                    ErrorCode c = ExceptionTranslator.translate(e, ExceptionTranslator.Stage.TRANSPORT).orElse(ErrorCode.JBS_CONEX_06);
                    steps.add(failed(TLS, t, c, argument(c, url.getHost(), config.getHttpConnectTimeout(), config.getHttpReadTimeout())));
                    return;
                }
            }
        }
        List<ConnectionDiagnosis.Step> servicios = probe(config, connection, services, proxy, query, retryLimit);
        // la consulta real no cuenta: su intercambio ya descartó el contexto que usó (M8-149)
        if (servicios.stream().anyMatch(s -> TRANSPORT.contains(s.getCode())
                && !ConnectionDiagnosis.PROCESSING.equals(s.getName()))) {
            connection.invalidate(); // una vez y no por servicio: la conexión es la de los envíos en curso (M8-106)
        }
        steps.addAll(servicios);
    }

    /** Los servicios que se prueban, en orden; la consulta de RUC al final, porque es la única que no se usa para emitir. */
    private static List<Service> services(SifenConfig config, String base) throws IOException {
        return List.of(
                service(ConnectionDiagnosis.QUERY_DE, base, config.getQueryDEPath()),
                service(ConnectionDiagnosis.SEND, base, config.getSendPath()),
                service(ConnectionDiagnosis.SEND_BATCH, base, config.getSendBatchPath()),
                service(ConnectionDiagnosis.EVENT, base, config.getEventPath()),
                service(ConnectionDiagnosis.QUERY_BATCH, base, config.getQueryBatchPath()),
                service(ConnectionDiagnosis.QUERY_RUC, base, config.getQueryRucPath()));
    }

    private static Service service(String name, String base, String path) throws IOException {
        return new Service(name, URI.create(base + path + "?wsdl").toURL());
    }

    /**
     * Prueba los servicios uno por uno, repite los que fallaron por algo pasajero, hace la consulta real si el servicio de
     * consulta contestó y decide si lo que queda es un aviso.
     */
    private static List<ConnectionDiagnosis.Step> probe(SifenConfig config, SifenConnection connection,
            List<Service> services, Proxy proxy, DocumentQuery query, Duration retryLimit) {
        long t0 = System.nanoTime();
        List<ConnectionDiagnosis.Step> steps = new ArrayList<>();
        for (Service s : services) {
            ConnectionDiagnosis.Step step = http(config, connection, s, proxy);
            if (steps.isEmpty() && isPathFailure(step)) {
                return List.of(ConnectionDiagnosis.Step.failed(HTTP, step.getDurationMs(), step.getCode(), step.getMessage()));
            }
            steps.add(step);
        }
        for (int i = 0; i < steps.size(); i++) {
            if (TRANSIENT.contains(steps.get(i).getCode()) && ms(t0) < retryLimit.toMillis()) {
                steps.set(i, http(config, connection, services.get(i), proxy));
            }
        }
        if (query != null && steps.stream().anyMatch(s -> s.isOk() && ConnectionDiagnosis.QUERY_DE.equals(s.getName()))) {
            SifenConfig acotada = queryConfig(config);
            ConnectionDiagnosis.Step step = processing(acotada, query);
            if (TRANSIENT.contains(step.getCode()) && ms(t0) < retryLimit.toMillis() && Retries.pause(QUERY_RETRY_DELAY_MS)) {
                step = processing(acotada, query);
            }
            steps.add(step);
        }
        List<ConnectionDiagnosis.Step> failed = steps.stream().filter(s -> !s.isOk()).toList();
        if (failed.size() == 1 && ConnectionDiagnosis.QUERY_RUC.equals(failed.get(0).getName())) {
            ConnectionDiagnosis.Step ruc = failed.get(0);
            steps.set(steps.indexOf(ruc), ConnectionDiagnosis.Step.warning(ruc.getName(), ruc.getDurationMs(), ruc.getCode(),
                    ruc.getMessage()));
        }
        return steps;
    }

    /** Copia de la configuración con los topes de la prueba: los segundos intentos los decide el diagnóstico. */
    private static SifenConfig queryConfig(SifenConfig config) {
        SifenConfig copia = config.copy();
        copia.setHttpConnectTimeout(Math.min(config.getHttpConnectTimeout(), SERVICE_TIMEOUT_MS));
        copia.setHttpReadTimeout(Math.min(config.getHttpReadTimeout(), SERVICE_TIMEOUT_MS));
        copia.setMaxRetries(0);
        return copia;
    }

    /** La consulta real: si SIFEN contesta uno de sus resultados, está procesando. */
    private static ConnectionDiagnosis.Step processing(SifenConfig config, DocumentQuery query) {
        long t = System.nanoTime();
        try {
            RespuestaConsultaDE r = query.answer(config, PROBE_CDC);
            String codigo = r.getdCodRes();
            if (QUERY_RESULTS.contains(codigo)) {
                return ConnectionDiagnosis.Step.ok(ConnectionDiagnosis.PROCESSING, ms(t));
            }
            return notTheResult(t, MALFORMED.equals(codigo) ? ErrorCode.JBS_CONEX_12 : ErrorCode.JBS_CONEX_13, codigo,
                    "dCodRes " + codigo + " «" + r.getdMsgRes() + "»");
        } catch (SifenException e) {
            if (e.getCategory() == ErrorCategory.SIFEN_RESPONSE) {
                return notTheResult(t, e);
            }
            LOGGER.debug("Diagnóstico: consulta real: {}: {}", e.getCode(), e.getTechnicalDetail());
            return ConnectionDiagnosis.Step.failed(ConnectionDiagnosis.PROCESSING, ms(t), e.getCode(), e.getUserMessage());
        } catch (RuntimeException | LinkageError e) {
            LOGGER.error("Diagnóstico: {} en la consulta real ({})", ErrorCode.JBS_INT_00.getCode(), e.getClass().getName());
            return ConnectionDiagnosis.Step.failed(ConnectionDiagnosis.PROCESSING, ms(t), ErrorCode.JBS_INT_00.getCode(),
                    ErrorCode.JBS_INT_00.message());
        }
    }

    /**
     * SIFEN contestó y la librería no pudo leer el resultado (JBS-RESP-*). Solo el 0160 y la respuesta de otro servicio
     * dicen que no procesa (JBS-CONEX-12); una respuesta sin contenido es lo mismo que en la etapa de un servicio
     * (JBS-CONEX-10), y con cualquier otra no se sabe la causa, que puede ser del emisor (JBS-CONEX-13).
     */
    private static ConnectionDiagnosis.Step notTheResult(long t0, SifenException e) {
        String codigo = e.getSifenResponseCode();
        String detalle = e.getCode() + ": " + e.getTechnicalDetail();
        if (codigo != null) {
            return notTheResult(t0, MALFORMED.equals(codigo) ? ErrorCode.JBS_CONEX_12 : ErrorCode.JBS_CONEX_13, codigo, detalle);
        }
        if (ResponseEnvelope.isOtherNode(e)) {
            return notTheResult(t0, ErrorCode.JBS_CONEX_12, "de otro servicio", detalle);
        }
        if (ErrorCode.JBS_RESP_02.getCode().equals(e.getCode())) {
            return notTheResult(t0, ErrorCode.JBS_CONEX_10, "2xx, sin contenido", detalle);
        }
        return notTheResult(t0, ErrorCode.JBS_CONEX_13,
                ErrorCode.JBS_RESP_01.getCode().equals(e.getCode()) ? "SOAP Fault" : "sin código", detalle);
    }

    /** La etapa fallida; lo que contestó SIFEN queda en el registro, porque hace falta para reclamar (M8-148). */
    private static ConnectionDiagnosis.Step notTheResult(long t0, ErrorCode code, String answer, String detail) {
        LOGGER.warn("[{}] Diagnóstico: {} en la consulta real: {}", OperationContext.label(null), code.getCode(), detail);
        return failed(ConnectionDiagnosis.PROCESSING, t0, code, answer);
    }

    /** Si la falla es del proxy, del certificado o de la configuración, y no del servicio al que se le pidió. */
    private static boolean isPathFailure(ConnectionDiagnosis.Step step) {
        return !step.isOk() && !TRANSIENT.contains(step.getCode()) && !ErrorCode.JBS_CONEX_08.getCode().equals(step.getCode());
    }

    /**
     * {@code GET} del WSDL de un servicio por el mismo camino que un pedido (E5-04): la conexión la arma
     * {@code UrlSifenConnection.open} con el proxy, la credencial y el contexto TLS del pedido; los tiempos, con el tope
     * de {@link #SERVICE_TIMEOUT_MS}.
     */
    private static ConnectionDiagnosis.Step http(SifenConfig config, SifenConnection connection, Service service, Proxy proxy) {
        String name = service.name();
        URL url = service.url();
        int connectTimeout = Math.min(config.getHttpConnectTimeout(), SERVICE_TIMEOUT_MS);
        int readTimeout = Math.min(config.getHttpReadTimeout(), SERVICE_TIMEOUT_MS);
        long t = System.nanoTime();
        HttpURLConnection c = null;
        UrlSifenConnection.ProxyAuthenticator auth = null;
        try {
            Proxy configurado = UrlSifenConnection.proxyOf(config);
            auth = UrlSifenConnection.ProxyAuthenticator.of(config, configurado);
            SSLContext ctx = "https".equalsIgnoreCase(url.getProtocol()) ? connection.tlsContext(config) : null;
            c = UrlSifenConnection.open(config, url, configurado, ctx, auth);
            c.setRequestMethod("GET");
            c.setConnectTimeout(connectTimeout);
            c.setReadTimeout(readTimeout);
            int estado = c.getResponseCode();
            if (estado == HttpURLConnection.HTTP_PROXY_AUTH) {
                LOGGER.debug("Diagnóstico: 407 del proxy{}", UrlSifenConnection.credentialNote(auth, url));
                // §10.7 (I10-22): con credencial configurada, el mismo código que la operación (JBS-CONEX-11)
                return failed(name, t, auth == null ? ErrorCode.JBS_CONEX_02 : ErrorCode.JBS_CONEX_11, proxyText(proxy));
            }
            LOGGER.debug("Diagnóstico: {}: HTTP {} de {}, Location: {}", name, estado, url.getHost(), c.getHeaderField("Location"));
            ErrorCode porEstado = UrlSifenConnection.errorOf(estado);
            if (porEstado == null && !isServiceResponse(c)) {
                porEstado = ErrorCode.JBS_CONEX_10;
            }
            return porEstado == null ? ConnectionDiagnosis.Step.ok(name, ms(t))
                    : failed(name, t, porEstado, String.valueOf(estado));
        } catch (SifenException e) {
            return ConnectionDiagnosis.Step.failed(name, ms(t), e.getCode(), e.getUserMessage());
        } catch (IOException e) {
            ErrorCode codigo = ExceptionTranslator.translate(e, ExceptionTranslator.Stage.TRANSPORT).orElse(ErrorCode.JBS_CONEX_07);
            if (codigo == ErrorCode.JBS_CONEX_02 && auth != null && UrlSifenConnection.proxyAuthRejected(e)) {
                codigo = ErrorCode.JBS_CONEX_11; // §10.7 (I10-22): como la operación
            }
            if (codigo == ErrorCode.JBS_CONEX_02 || codigo == ErrorCode.JBS_CONEX_11) {
                LOGGER.debug("Diagnóstico: el proxy rechazó el túnel{}", UrlSifenConnection.credentialNote(auth, url));
            }
            if (codigo == ErrorCode.JBS_CONEX_09) {
                return failed(name, t, codigo, ExceptionTranslator.tunnelErrorStatus(e).orElse("5xx"));
            }
            return failed(name, t, codigo, codigo == ErrorCode.JBS_CONEX_02 || codigo == ErrorCode.JBS_CONEX_11
                    ? proxyText(proxy) : argument(codigo, url.getHost(), connectTimeout, readTimeout));
        } finally {
            if (c != null) {
                c.disconnect();
            }
        }
    }

    /** Si la respuesta es del servicio y no de otro que contestó con un estado bueno: decide el elemento raíz. */
    private static boolean isServiceResponse(HttpURLConnection c) throws IOException {
        byte[] inicio;
        try (InputStream in = c.getInputStream()) {
            inicio = in.readNBytes(MAX_READ);
        }
        XMLInputFactory factory = XMLInputFactory.newInstance();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        try {
            XMLStreamReader xml = factory.createXMLStreamReader(new ByteArrayInputStream(inicio));
            while (xml.next() != XMLStreamConstants.START_ELEMENT) {
                // prólogo, comentarios e instrucciones: se sigue hasta el elemento raíz
            }
            return SERVICE_ROOTS.contains(xml.getLocalName());
        } catch (XMLStreamException e) {
            LOGGER.debug("Diagnóstico: la respuesta no es XML ({} bytes leídos)", inicio.length);
            return false;
        }
    }

    private static Proxy jvmProxy(URL url) {
        return UrlSifenConnection.jvmProxy(url);
    }

    private static String proxyText(Proxy proxy) {
        if (proxy == null || !(proxy.address() instanceof InetSocketAddress a)) {
            return "de la JVM";
        }
        return a.getHostString() + ":" + a.getPort();
    }

    private static Object argument(ErrorCode c, String host, int connectTimeout, int readTimeout) {
        switch (c) {
            case JBS_CONEX_04:
                return connectTimeout / 1000;
            case JBS_CONEX_05:
                return readTimeout / 1000;
            default:
                return host;
        }
    }

    private static ConnectionDiagnosis.Step failed(String step, long t0, ErrorCode code, Object arg) {
        return ConnectionDiagnosis.Step.failed(step, ms(t0), code.getCode(), code.message(arg));
    }

    private static ConnectionDiagnosis.Step rule(String step, long t0, String code) {
        return ConnectionDiagnosis.Step.failed(step, ms(t0), code, ValidationMessages.message(code));
    }

    private static long ms(long t0) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - t0);
    }

    /** Para las pruebas: el código de la primera etapa fallida, si hay. */
    static Optional<String> firstFailure(ConnectionDiagnosis d) {
        return d.getSteps().stream().filter(s -> !s.isOk()).map(ConnectionDiagnosis.Step::getCode).findFirst();
    }
}
