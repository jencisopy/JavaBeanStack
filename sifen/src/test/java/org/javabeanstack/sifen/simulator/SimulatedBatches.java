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
package org.javabeanstack.sifen.simulator;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Lotes recibidos por el simulador, con un número propio cada uno (plan JBSSIF, simulador; pedido de pruebas
 * «diferenciar el número de lote»). Lo usan los escenarios {@link Scenario#batchReceivedNumbered()} y
 * {@link Scenario#batchQueryByNumber()}: la recepción ({@code siRecepLoteDE}) le da a cada lote un
 * {@code dProtConsLote} distinto y guarda los CDC que trae; la consulta ({@code siResultLoteDE}) contesta según el
 * número pedido: 0360 si no existe y, si existe, 0361 (en procesamiento) o 0362 (concluido, con un resultado
 * aprobado por cada CDC de <b>ese</b> lote y un {@code dProtAut} propio de cada documento, el mismo en cada
 * consulta).
 *
 * <p><b>Números de lote</b>: {@code dProtConsLote} es {@code xs:long} en el XSD de la recepción de lote y el Manual
 * Técnico v150 (§9.2) le da hasta 15 dígitos. Sale de un generador que siempre crece y parte de la hora en
 * milisegundos (13 dígitos).</p>
 *
 * <p><b>Protocolos de autorización</b>: en la consulta de lote el {@code dProtAut} es {@code xs:integer} con
 * {@code [0-9]{1,10}} ({@code WS_SiConsLote_v141.xsd}, {@code tgResProcLote}), así que tiene su propio generador,
 * de 1 a 10 dígitos, que también crece: décimas de segundo desde el {@code 2026-01-01T00:00Z}, unos 31 años antes de
 * pasar de 10 dígitos. Lo usan el 0362 numerado y {@link Scenario#approvedNumbered()}, un solo criterio, como los
 * protocolos reales de 8 a 10 dígitos.</p>
 *
 * <p><b>Repetición</b>: en la práctica ningún número se repite entre lotes, entre documentos ni entre reinicios del
 * simulador, mientras el reloj del equipo no retroceda y haya <b>una sola JVM</b> con el simulador: dos JVM a la vez
 * (dos lanzadores, o un lanzador y una corrida de pruebas) pueden dar el mismo número en el mismo instante, y un
 * reinicio después de que el contador se adelantó a la hora puede repetir los últimos.</p>
 *
 * <p>Seguro entre hilos. {@link #shared()} es el registro de la JVM: lo usan los escenarios por omisión del modo
 * numerado ({@link SifenSimulator#NUMBERED_PROPERTY}), así que sobrevive a que el simulador se cierre y se vuelva a
 * levantar en la misma JVM; una prueba que quiera su propio registro crea una instancia y la pasa a los
 * escenarios. Lo que no sobrevive es un reinicio de la JVM: un lote recibido antes da 0360.</p>
 */
public final class SimulatedBatches {

    private static final SimulatedBatches SHARED = new SimulatedBatches();
    private static final Object NUMBERS = new Object();
    private static long last;
    private static final Object PROTOCOLS = new Object();
    private static long lastProtocol;
    /** Origen del generador de protocolos: 2026-01-01T00:00Z, en milisegundos. */
    private static final long PROTOCOL_EPOCH_MS = 1_767_225_600_000L;
    /** Mayor protocolo de autorización admitido por la consulta de lote ({@code [0-9]{1,10}}). */
    static final long PROTOCOL_MAX = 9_999_999_999L;
    private static final System.Logger LOG = System.getLogger(SimulatedBatches.class.getName());

    private static final Pattern XDE = Pattern.compile("<(?:[A-Za-z0-9_]+:)?xDE>([^<]*)</(?:[A-Za-z0-9_]+:)?xDE>");
    /** Un {@code DE} con o sin prefijo, con su {@code Id} entre los atributos (no necesariamente el primero). */
    private static final Pattern DE_ID = Pattern.compile("<(?:\\w+:)?DE\\b[^>]*?\\sId=\"(\\d{44})\"");
    private static final String ENVELOPE_START = "<?xml version=\"1.0\" encoding=\"UTF-8\"?><env:Envelope"
            + " xmlns:env=\"http://www.w3.org/2003/05/soap-envelope\"><env:Header/><env:Body>";
    private static final String ENVELOPE_END = "</env:Body></env:Envelope>";

    /** Un lote recibido: sus CDC, en el orden del envío, y el protocolo de cada uno, asignado en la primera consulta. */
    private record Batch(List<String> cdcs, Map<String, Long> protocols) {
    }

    private final Map<String, Batch> batches = new ConcurrentHashMap<>();

    /**
     * Registro propio, vacío.
     */
    public SimulatedBatches() {
    }

    /**
     * Registro compartido de la JVM.
     *
     * @return el registro.
     */
    public static SimulatedBatches shared() {
        return SHARED;
    }

    /**
     * Próximo número del simulador: mayor que el anterior y que la hora actual en milisegundos.
     *
     * @return el número.
     */
    static long nextNumber() {
        synchronized (NUMBERS) {
            last = Math.max(last + 1, System.currentTimeMillis());
            return last;
        }
    }

    /**
     * Próximo protocolo de autorización ({@code dProtAut}): mayor que el anterior y que las décimas de segundo
     * desde el 2026-01-01T00:00Z, de 1 a 10 dígitos.
     *
     * @return el protocolo.
     * @throws IllegalStateException si pasaría de 10 dígitos.
     */
    static long nextProtocol() {
        synchronized (PROTOCOLS) {
            long ahora = Math.max(1, (System.currentTimeMillis() - PROTOCOL_EPOCH_MS) / 100);
            lastProtocol = Math.max(lastProtocol + 1, ahora);
            if (lastProtocol > PROTOCOL_MAX) {
                throw new IllegalStateException("El protocolo de autorización del simulador pasó de 10 dígitos");
            }
            return lastProtocol;
        }
    }

    /**
     * Registra un lote con sus CDC.
     *
     * @param cdcs CDC del lote, en orden.
     * @return el {@code dProtConsLote} asignado.
     */
    public String register(List<String> cdcs) {
        String number = String.valueOf(nextNumber());
        batches.put(number, new Batch(List.copyOf(cdcs), new ConcurrentHashMap<>()));
        return number;
    }

    /**
     * CDC de un lote recibido.
     *
     * @param number {@code dProtConsLote}.
     * @return sus CDC, en el orden del envío; {@code null} si el lote no existe.
     */
    public List<String> cdcs(String number) {
        Batch b = number == null ? null : batches.get(number.trim());
        return b == null ? null : b.cdcs();
    }

    /**
     * Protocolo de autorización de un documento de un lote: el mismo en cada consulta.
     *
     * @param number {@code dProtConsLote}.
     * @param cdc    CDC del documento.
     * @return el {@code dProtAut}, o {@code null} si el lote no existe o no trae ese CDC.
     */
    public Long protocol(String number, String cdc) {
        Batch b = number == null ? null : batches.get(number.trim());
        if (b == null || !b.cdcs().contains(cdc)) {
            return null;
        }
        return b.protocols().computeIfAbsent(cdc, k -> nextProtocol());
    }

    /**
     * CDC de los {@code DE} de un pedido de recepción de lote: el {@code xDE} es un zip en base64 con el
     * {@code rLoteDE}, y cada {@code DE} lleva su CDC en el atributo {@code Id}.
     *
     * @param body cuerpo del pedido.
     * @return los CDC, en orden; vacía si el pedido no trae un lote legible.
     */
    public static List<String> cdcsOf(String body) {
        List<String> out = new ArrayList<>();
        Matcher x = body == null ? null : XDE.matcher(body);
        if (x == null || !x.find()) {
            return out;
        }
        try (ZipInputStream zin = new ZipInputStream(new ByteArrayInputStream(Base64.getMimeDecoder()
                .decode(x.group(1).trim())))) {
            ZipEntry e = zin.getNextEntry();
            if (e == null) {
                return out;
            }
            Matcher m = DE_ID.matcher(new String(zin.readAllBytes(), StandardCharsets.UTF_8));
            while (m.find()) {
                out.add(m.group(1));
            }
        } catch (IOException | IllegalArgumentException e) {
            return out;
        }
        return out;
    }

    /**
     * Respuesta de la recepción de un lote (0300) con un número nuevo; registra los CDC del pedido. Un pedido sin
     * CDC legibles (sin {@code xDE}, base64 o zip inválidos) se recibe igual, con 0300, como un lote vacío: su
     * consulta da 0362 sin resultados. Queda un aviso que nombra el número, para no confundirlo con un defecto de
     * quien consulta.
     *
     * @param request pedido de {@code siRecepLoteDE}.
     * @return el cuerpo SOAP.
     */
    String received(RecordedRequest request) {
        List<String> cdcs = cdcsOf(request.getBody());
        String number = register(cdcs);
        if (cdcs.isEmpty()) {
            LOG.log(System.Logger.Level.WARNING, "Simulador SIFEN: el lote " + number
                    + " no trae CDC legibles en xDE; se recibe vacío (0300) y su consulta no tendrá resultados");
        }
        return ENVELOPE_START + "<ns2:rResEnviLoteDe xmlns:ns2=\"http://ekuatia.set.gov.py/sifen/xsd\">"
                + "<ns2:dFecProc>2026-11-23T10:00:07-03:00</ns2:dFecProc><ns2:dCodRes>0300</ns2:dCodRes>"
                + "<ns2:dMsgRes>Lote recibido con éxito</ns2:dMsgRes><ns2:dProtConsLote>" + number
                + "</ns2:dProtConsLote><ns2:dTpoProces>0</ns2:dTpoProces></ns2:rResEnviLoteDe>" + ENVELOPE_END;
    }

    /**
     * Respuesta de la consulta de un lote según el número pedido ({@code dProtConsLote} del pedido).
     *
     * @param request   pedido de {@code siResultLoteDE}.
     * @param completed {@code true}: 0362 con un resultado aprobado por CDC; {@code false}: 0361.
     * @return el cuerpo SOAP: 0360 si el número no es de ningún lote recibido.
     */
    String query(RecordedRequest request, boolean completed) {
        String number = request.text("dProtConsLote");
        number = number == null ? null : number.trim();
        List<String> cdcs = cdcs(number);
        StringBuilder sb = new StringBuilder(ENVELOPE_START)
                .append("<ns2:rResEnviConsLoteDe xmlns:ns2=\"http://ekuatia.set.gov.py/sifen/xsd\">")
                .append("<ns2:dFecProc>2026-11-23T10:05:00-03:00</ns2:dFecProc>");
        if (cdcs == null) {
            sb.append("<ns2:dCodResLot>0360</ns2:dCodResLot><ns2:dMsgResLot>Número de Lote inexistente</ns2:dMsgResLot>");
        } else if (!completed) {
            sb.append("<ns2:dCodResLot>0361</ns2:dCodResLot><ns2:dMsgResLot>Lote ").append(number)
                    .append(" en procesamiento</ns2:dMsgResLot>");
        } else {
            sb.append("<ns2:dCodResLot>0362</ns2:dCodResLot><ns2:dMsgResLot>Procesamiento de lote concluido</ns2:dMsgResLot>");
            for (String cdc : cdcs) {
                sb.append("<ns2:gResProcLote><ns2:id>").append(cdc).append("</ns2:id><ns2:dEstRes>Aprobado</ns2:dEstRes>")
                        .append("<ns2:dProtAut>").append(protocol(number, cdc)).append("</ns2:dProtAut>")
                        .append("<ns2:gResProc><ns2:dCodRes>").append(Scenario.APPROVED_CODE)
                        .append("</ns2:dCodRes><ns2:dMsgRes>Autorización del DE satisfactoria</ns2:dMsgRes></ns2:gResProc>")
                        .append("</ns2:gResProcLote>");
            }
        }
        return sb.append("</ns2:rResEnviConsLoteDe>").append(ENVELOPE_END).toString();
    }

    /**
     * Cantidad de lotes registrados.
     *
     * @return la cantidad.
     */
    public int size() {
        return batches.size();
    }

    @Override
    public String toString() {
        Map<String, Integer> resumen = new LinkedHashMap<>();
        batches.forEach((k, v) -> resumen.put(k, v.cdcs().size()));
        return "SimulatedBatches" + Objects.toString(resumen);
    }
}
