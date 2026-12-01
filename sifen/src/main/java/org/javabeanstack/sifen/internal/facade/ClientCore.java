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

import java.time.Clock;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.beans.EventosDE;
import org.javabeanstack.sifen.core.beans.response.RespuestaConsultaDE;
import org.javabeanstack.sifen.core.beans.response.RespuestaConsultaLoteDE;
import org.javabeanstack.sifen.core.beans.response.RespuestaConsultaRUC;
import org.javabeanstack.sifen.core.beans.response.RespuestaRecepcionDE;
import org.javabeanstack.sifen.core.beans.response.RespuestaRecepcionEvento;
import org.javabeanstack.sifen.core.beans.response.RespuestaRecepcionLoteDE;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.cert.CertificateStore;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.internal.http.ExchangeTrace;
import org.javabeanstack.sifen.internal.http.SifenConnection;
import org.javabeanstack.sifen.internal.request.BodyWriter;
import org.javabeanstack.sifen.internal.request.ReqConsDe;
import org.javabeanstack.sifen.internal.request.ReqConsLoteDe;
import org.javabeanstack.sifen.internal.request.ReqConsRuc;
import org.javabeanstack.sifen.internal.request.ReqRecDe;
import org.javabeanstack.sifen.internal.request.ReqRecEventoDe;
import org.javabeanstack.sifen.internal.request.ReqRecLoteDe;

/**
 * El motor de una empresa (plan JBSSIF, Fase 7, §7.2.7; D61, I7-116, I7-181, M7-54): lo que necesita para operar con
 * SIFEN, debajo de las dos fachadas. Una instancia por motor, <b>sin estado estático</b>.
 *
 * <p><b>Qué tiene.</b> La conexión, el contador de pedidos ({@code dId}), el reloj y el almacén de certificados de la
 * validación y la firma. El TLS tiene el suyo en la conexión, que no se toca: así una falla de transporte no vacía lo
 * que usan la validación y la firma (M7-54). El almacén de validar y firmar es el de su configuración
 * ({@link CertificateStore#of(SifenConfig)}, Q63 (a)): el motor no lo guarda en un campo, y lo suelta al cerrarse.</p>
 *
 * <p><b>Qué hace.</b> Arma las peticiones ({@code Req*}), les entrega la conexión y quien escribe el cuerpo
 * ({@link BodyWriter}, con una lambda que llama al pipeline), y firma por {@link DEPipeline#sign}, con los mismos
 * argumentos con que lo llamaba la raíz. No valida, no registra y no traduce errores: eso queda en las fachadas,
 * con {@link Operations}.</p>
 *
 * <p><b>No guarda la configuración.</b> La recibe en cada llamada. Tiene siempre su conexión propia, que cierra
 * {@link #close(SifenConfig)}. Dos formas:</p>
 * <ul>
 * <li>la de un cliente ({@link #create(Clock)}, la usa {@code SifenClient});</li>
 * <li>la heredada (la de {@link LegacyCores}, que usa {@code Sifen}): una por objeto de configuración; la numeración
 *     de los pedidos es la de la fachada, que la pasa en cada llamada.</li>
 * </ul>
 */
public final class ClientCore {
    /** La conexión propia del motor, con su contexto TLS. */
    private final SifenConnection connection;
    private final AtomicLong requestCounter = new AtomicLong(1);
    private final Clock clock;

    private ClientCore(SifenConnection connection, Clock clock) {
        this.connection = connection;
        this.clock = clock;
    }

    /**
     * Crea el motor de un cliente, con una conexión propia.
     *
     * @param clock reloj del cliente; {@code null} = el del sistema en UTC.
     * @return el motor.
     */
    public static ClientCore create(Clock clock) {
        return new ClientCore(connection(), clock == null ? Clock.systemUTC() : clock);
    }

    /** Motor heredado: con su conexión propia y el reloj del sistema. Lo guarda {@link LegacyCores}. */
    static ClientCore legacy() {
        return new ClientCore(connection(), Clock.systemUTC());
    }

    /**
     * La conexión de un motor, con el receptor de los eventos de transporte (plan JBSSIF, §7.2.8; D66). En 2.3 el único
     * suscriptor es la traza; las métricas son de §8.9.
     */
    private static SifenConnection connection() {
        return SifenConnection.create(ExchangeTrace.subscriber());
    }

    // ------------------------------------------------------------------ estado del motor

    /**
     * La conexión con que este motor envía los pedidos: la propia. La configuración no la elige (la conexión no la
     * guarda: la recibe en cada pedido); se conserva en la firma, que usan las pruebas.
     *
     * @param config configuración del pedido.
     * @return la conexión.
     */
    public SifenConnection connection(SifenConfig config) {
        return connection;
    }

    /**
     * El reloj del motor.
     *
     * @return el reloj.
     */
    public Clock clock() {
        return clock;
    }

    /**
     * El próximo número de pedido ({@code dId}) del motor.
     *
     * @return el número; el primero es 1.
     */
    public long nextRequestId() {
        return requestCounter.getAndIncrement();
    }

    /**
     * Cuántos números de pedido entregó el motor.
     *
     * @return la cantidad.
     */
    public long requests() {
        return requestCounter.get() - 1;
    }

    /**
     * El almacén de certificados de la validación y la firma: el de la configuración (Q63 (a)).
     *
     * @param config configuración.
     * @return el almacén de esa configuración.
     */
    public CertificateStore certificateStore(SifenConfig config) {
        return CertificateStore.of(config);
    }

    /**
     * Contexto de generación nuevo para una operación (es mutable: no se comparte entre hilos).
     *
     * @param config configuración.
     * @return el contexto.
     */
    public GenerationCtx context(SifenConfig config) {
        return GenerationCtx.getDefaultFromConfig(config);
    }

    // ------------------------------------------------------------------ firma

    /**
     * Arma el {@code rDE}, lo firma una vez y devuelve su XML, por {@link DEPipeline#sign}: valida según la
     * configuración, calcula el CDC, escribe, firma y arma el QR, y deja el resultado en el documento.
     *
     * @param de     el documento.
     * @param config la configuración, con el certificado, el CSC y el ambiente.
     * @return el {@code rDE} firmado.
     * @throws SifenException lo que lance el pipeline.
     */
    public String sign(DocumentoElectronico de, SifenConfig config) throws SifenException {
        return DEPipeline.sign(de, config);
    }

    // ------------------------------------------------------------------ quien escribe el cuerpo

    /**
     * Quien escribe un DE dentro de {@code xDE}: {@link DEPipeline#assemble(DocumentoElectronico, GenerationCtx,
     * jakarta.xml.soap.SOAPElement, SifenConfig)}, con el CDC que calcula.
     *
     * @param de            el documento.
     * @param generationCtx el contexto de generación.
     * @param config        la configuración.
     * @return quien escribe.
     */
    public static BodyWriter documentBody(DocumentoElectronico de, GenerationCtx generationCtx, SifenConfig config) {
        return parent -> DEPipeline.assemble(de, generationCtx, parent, config);
    }

    /**
     * Quien escribe los DE de un lote dentro de {@code rLoteDE}, en el orden de la lista, con el mismo armado que
     * {@link #documentBody}.
     *
     * @param documents     los documentos.
     * @param generationCtx el contexto de generación.
     * @param config        la configuración.
     * @return quien escribe.
     */
    public static BodyWriter batchBody(List<DocumentoElectronico> documents, GenerationCtx generationCtx,
            SifenConfig config) {
        return parent -> {
            for (DocumentoElectronico de : documents) {
                DEPipeline.assemble(de, generationCtx, parent, config);
            }
        };
    }

    /**
     * Quien escribe los eventos dentro de {@code gGroupGesEve}: {@link EventPipeline#write}.
     *
     * @param events los eventos.
     * @param config la configuración.
     * @return quien escribe.
     */
    public static BodyWriter eventsBody(EventosDE events, SifenConfig config) {
        return parent -> EventPipeline.write(events, parent, config);
    }

    // ------------------------------------------------------------------ consultas

    /**
     * Consulta de RUC.
     *
     * @param dId           número del pedido.
     * @param config        configuración.
     * @param generationCtx contexto de generación.
     * @param ruc           RUC sin el DV.
     * @return la respuesta.
     * @throws SifenException con el código de la falla.
     */
    public RespuestaConsultaRUC queryRuc(long dId, SifenConfig config, GenerationCtx generationCtx, String ruc)
            throws SifenException {
        ReqConsRuc request = new ReqConsRuc(dId, config);
        request.setdRUCCons(ruc);
        return (RespuestaConsultaRUC) request.makeRequest(generationCtx, config.getQueryRucPath(), connection(config));
    }

    /**
     * Consulta de DE.
     *
     * @param dId           número del pedido.
     * @param config        configuración.
     * @param generationCtx contexto de generación.
     * @param cdc           CDC.
     * @return la respuesta.
     * @throws SifenException con el código de la falla.
     */
    public RespuestaConsultaDE queryDE(long dId, SifenConfig config, GenerationCtx generationCtx, String cdc)
            throws SifenException {
        ReqConsDe request = new ReqConsDe(dId, config);
        request.setdCDC(cdc);
        return (RespuestaConsultaDE) request.makeRequest(generationCtx, config.getQueryDEPath(), connection(config));
    }

    /**
     * Consulta de lote.
     *
     * @param dId           número del pedido.
     * @param config        configuración.
     * @param generationCtx contexto de generación.
     * @param batchNumber   número de lote.
     * @return la respuesta.
     * @throws SifenException con el código de la falla.
     */
    public RespuestaConsultaLoteDE queryBatch(long dId, SifenConfig config, GenerationCtx generationCtx,
            String batchNumber) throws SifenException {
        ReqConsLoteDe request = new ReqConsLoteDe(dId, config);
        request.setdProtConsLote(batchNumber);
        return (RespuestaConsultaLoteDE) request.makeRequest(generationCtx, config.getQueryBatchPath(),
                connection(config));
    }

    // ------------------------------------------------------------------ recepciones

    /**
     * Recepción de un DE ya firmado, que se envía tal cual.
     *
     * @param dId           número del pedido.
     * @param config        configuración.
     * @param generationCtx contexto de generación.
     * @param signedXml     el {@code rDE} firmado.
     * @return la respuesta.
     * @throws SifenException con el código de la falla.
     */
    public RespuestaRecepcionDE sendSigned(long dId, SifenConfig config, GenerationCtx generationCtx, String signedXml)
            throws SifenException {
        ReqRecDe request = new ReqRecDe(dId, config);
        request.setSignedXml(signedXml);
        return (RespuestaRecepcionDE) request.makeRequest(generationCtx, config.getSendPath(), connection(config));
    }

    /**
     * Recepción de un DE que se arma y se firma en el envío (la forma de la fachada heredada).
     *
     * @param dId           número del pedido.
     * @param config        configuración.
     * @param generationCtx contexto de generación.
     * @param de            el documento.
     * @return la respuesta.
     * @throws SifenException con el código de la falla.
     */
    public RespuestaRecepcionDE sendDE(long dId, SifenConfig config, GenerationCtx generationCtx, DocumentoElectronico de)
            throws SifenException {
        ReqRecDe request = new ReqRecDe(dId, config);
        request.setBody(documentBody(de, generationCtx, config));
        return (RespuestaRecepcionDE) request.makeRequest(generationCtx, config.getSendPath(), connection(config));
    }

    /**
     * Recepción de un lote de DE ya firmados, que se envían tal cual.
     *
     * @param dId           número del pedido.
     * @param config        configuración.
     * @param generationCtx contexto de generación.
     * @param signedXmlList los {@code rDE} firmados, en el orden del lote.
     * @return la respuesta.
     * @throws SifenException con el código de la falla.
     */
    public RespuestaRecepcionLoteDE sendSignedBatch(long dId, SifenConfig config, GenerationCtx generationCtx,
            List<String> signedXmlList) throws SifenException {
        ReqRecLoteDe request = new ReqRecLoteDe(dId, config);
        request.setSignedXmlList(signedXmlList);
        return (RespuestaRecepcionLoteDE) request.makeRequest(generationCtx, config.getSendBatchPath(),
                connection(config));
    }

    /**
     * Recepción de un lote de DE que se arman y se firman en el envío (la forma de la fachada heredada).
     *
     * @param dId           número del pedido.
     * @param config        configuración.
     * @param generationCtx contexto de generación.
     * @param documents     los documentos, en el orden del lote.
     * @return la respuesta.
     * @throws SifenException con el código de la falla.
     */
    public RespuestaRecepcionLoteDE sendBatch(long dId, SifenConfig config, GenerationCtx generationCtx,
            List<DocumentoElectronico> documents) throws SifenException {
        ReqRecLoteDe request = new ReqRecLoteDe(dId, config);
        request.setBody(batchBody(documents, generationCtx, config));
        return (RespuestaRecepcionLoteDE) request.makeRequest(generationCtx, config.getSendBatchPath(),
                connection(config));
    }

    /**
     * Recepción de eventos: se escriben y se firman en el envío.
     *
     * @param dId           número del pedido.
     * @param config        configuración.
     * @param generationCtx contexto de generación.
     * @param events        los eventos.
     * @return la respuesta.
     * @throws SifenException con el código de la falla.
     */
    public RespuestaRecepcionEvento sendEvents(long dId, SifenConfig config, GenerationCtx generationCtx, EventosDE events)
            throws SifenException {
        ReqRecEventoDe request = new ReqRecEventoDe(dId, config);
        request.setBody(eventsBody(events, config));
        return (RespuestaRecepcionEvento) request.makeRequest(generationCtx, config.getEventPath(), connection(config));
    }

    // ------------------------------------------------------------------ cierre

    /**
     * Cierra la conexión propia (contexto TLS y certificados del transporte) y suelta el almacén de validar y firmar de
     * la configuración: al cerrar un cliente o soltar un motor heredado, su almacén se vacía.
     *
     * @param config la configuración del motor (la copia del cliente, o la del motor heredado).
     */
    public void close(SifenConfig config) {
        connection.close();
        CertificateStore.release(config);
    }
}
