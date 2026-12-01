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

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Pattern;
import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.EventResult;
import org.javabeanstack.sifen.api.ResultStatus;
import org.javabeanstack.sifen.api.SendResult;
import org.javabeanstack.sifen.api.SignedDocument;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Respuestas de SIFEN-test de la Fase 12 grabadas en el simulador (plan JBSSIF, §12.4.4; {@link RecordedResponses}):
 * cada una, servida por el simulador y leída por {@link SifenClient}, da el estado, el código y el mensaje que dio la
 * librería en vivo. Sin red: el simulador escucha en {@code 127.0.0.1}.
 */
public class RecordedResponsesTest {
    private static final String MOTIVO = "Cancelacion de prueba del documento";
    /** Las claves del catálogo, en su orden: una por cada código y mensaje de la Fase 12 que el simulador no tenía. */
    private static final List<String> IDS = List.of("evento-0100", "evento-4003", "evento-4009", "evento-4010", "evento-4065",
            "recepcion-0100", "recepcion-0160-de-12", "recepcion-0160-de-68", "recepcion-0160-de-56", "recepcion-1005",
            "recepcion-1150", "recepcion-1318", "recepcion-1320", "recepcion-1331", "recepcion-1862", "recepcion-2404",
            "recepcion-2417", "recepcion-2438");
    private static final AtomicInteger NUMERO = new AtomicInteger(300);
    private static SifenSimulator sim;

    @BeforeAll
    public static void levantar() throws Exception {
        sim = SifenSimulator.start();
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

    /** Sin reintentos: una recepción nunca se repite sola, y así cada pedido es una respuesta del catálogo. */
    private static ISifenClient cliente() throws SifenException {
        SifenConfig c = sim.config();
        c.setMaxRetries(0);
        c.setRetryBackoffMs(0);
        return SifenClient.create(c);
    }

    /** El DE del caso 4 del catálogo con un número propio y las leyendas de DEV (Q14). */
    private static DocumentoElectronico documento() {
        DocumentoElectronico de = CasosDePrueba.documentos().get(4).construir();
        de.getgDatGralOpe().getgEmis().setdNomEmi("DE generado en ambiente de prueba - sin valor comercial ni fiscal");
        de.getgDtipDE().getgCamItemList().get(0).setdDesProSer(
                "DOCUMENTO ELECTRÓNICO SIN VALOR COMERCIAL NI FISCAL - GENERADO EN AMBIENTE DE PRUEBA");
        de.getgTimb().setdNumDoc(String.format("%07d", NUMERO.incrementAndGet()));
        return de;
    }

    private static List<RecordedResponses.Entry> de(SimulatedService servicio) {
        List<RecordedResponses.Entry> l = new ArrayList<>();
        for (RecordedResponses.Entry e : RecordedResponses.entries()) {
            if (e.getService() == servicio) {
                l.add(e);
            }
        }
        return l;
    }

    @Test
    public void elCatalogoTraeDieciochoRespuestasSinDatosReales() {
        List<String> ids = new ArrayList<>();
        for (RecordedResponses.Entry e : RecordedResponses.entries()) {
            ids.add(e.getId());
            Assertions.assertFalse(e.getMessage().isBlank(), e.getId() + ": sin mensaje");
            Assertions.assertTrue(e.getCode().matches("[0-9]{4}"), e.getId() + ": código " + e.getCode());
        }
        Assertions.assertEquals(IDS, ids);
        Assertions.assertEquals(13, de(SimulatedService.RECEIVE_DE).size());
        Assertions.assertEquals(5, de(SimulatedService.EVENT).size());
        String crudo = Scenario.read(Scenario.RESOURCES + RecordedResponses.CATALOG);
        // ni un CDC (44 dígitos) ni un RUC o un número de documento (7 dígitos o más), ni firmas
        Assertions.assertFalse(Pattern.compile("[0-9]{7,}").matcher(crudo).find(), "el catálogo no lleva números largos");
        Assertions.assertFalse(crudo.contains("Signature") || crudo.contains("Digest") || crudo.contains("X509"), "ni firmas ni digest");
    }

    @Test
    public void cadaRecepcionVuelveConElEstadoElCodigoYElMensajeDeSifenTest() throws Exception {
        ISifenClient c = cliente();
        int pedidos = 0;
        for (RecordedResponses.Entry e : de(SimulatedService.RECEIVE_DE)) {
            sim.once(SimulatedService.RECEIVE_DE, e.scenario());
            SignedDocument doc = c.sign(documento());
            SendResult r = c.send(doc);
            Assertions.assertEquals(e.getStatus(), r.getStatus(), e.getId() + ": " + r);
            Assertions.assertEquals(e.getCode(), r.getResponseCode(), e.getId());
            Assertions.assertEquals(e.getMessage(), r.getMessage(), e.getId() + ": el mensaje llega tal cual");
            Assertions.assertEquals(doc.getCdc(), r.getCdc(), e.getId() + ": la plantilla devuelve el CDC del DE recibido");
            Assertions.assertEquals(++pedidos, sim.requests(SimulatedService.RECEIVE_DE).size(), e.getId() + ": sin reintentos");
        }
        Assertions.assertEquals(ResultStatus.APPROVED, c.send(c.sign(documento())).getStatus(),
                "consumidas las de una sola vez, vuelve la recepción aprobada");
    }

    @Test
    public void cadaEventoVuelveConElEstadoElCodigoYElMensajeDeSifenTest() throws Exception {
        ISifenClient c = cliente();
        int pedidos = 0;
        for (RecordedResponses.Entry e : de(SimulatedService.EVENT)) {
            sim.once(SimulatedService.EVENT, e.scenario());
            EventResult r = c.cancel(CasosDePrueba.CDC_FACTURA_SIMPLE, MOTIVO);
            Assertions.assertEquals(e.getStatus(), r.getStatus(), e.getId() + ": " + r);
            Assertions.assertEquals(e.getCode(), r.getResponseCode(), e.getId());
            Assertions.assertEquals(e.getMessage(), r.getMessage(), e.getId() + ": el mensaje llega tal cual");
            Assertions.assertEquals("", r.getAuthorizationProtocol(), e.getId() + ": un evento no registrado no trae protocolo");
            Assertions.assertEquals(++pedidos, sim.requests(SimulatedService.EVENT).size(), e.getId() + ": sin reintentos");
        }
        Assertions.assertEquals(ResultStatus.APPROVED, c.cancel(CasosDePrueba.CDC_FACTURA_SIMPLE, MOTIVO).getStatus(),
                "consumidas las de una sola vez, vuelve el evento registrado");
    }

    @Test
    public void el0100EsResultadoDesconocidoYLosDatosSonRechazo() {
        for (RecordedResponses.Entry e : RecordedResponses.entries()) {
            ResultStatus esperado = "0100".equals(e.getCode()) ? ResultStatus.UNRECOGNIZED
                    : "1005".equals(e.getCode()) ? ResultStatus.APPROVED_WITH_OBSERVATION : ResultStatus.REJECTED;
            Assertions.assertEquals(esperado, e.getStatus(), e.getId() + ": I8-08, I8-10 (0100) y A004b (1005)");
        }
    }

    @Test
    public void unaClaveQueNoEstaEsUnErrorYLaListaNoSeModifica() {
        Assertions.assertThrows(IllegalArgumentException.class, () -> RecordedResponses.scenario("recepcion-9999"));
        Assertions.assertSame(RecordedResponses.entry("evento-4009"), RecordedResponses.entry("evento-4009"));
        Assertions.assertThrows(UnsupportedOperationException.class, () -> RecordedResponses.entries().clear());
    }
}
