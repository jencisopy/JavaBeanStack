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

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.javabeanstack.sifen.ISifenClient;
import org.javabeanstack.sifen.SifenClient;
import org.javabeanstack.sifen.api.BatchQueryResult;
import org.javabeanstack.sifen.api.BatchSendResult;
import org.javabeanstack.sifen.api.BatchStatus;
import org.javabeanstack.sifen.api.ResultStatus;
import org.javabeanstack.sifen.api.SendResult;
import org.javabeanstack.sifen.api.SignedDocument;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Lotes numerados del simulador ({@link SimulatedBatches}): cada lote recibido tiene su {@code dProtConsLote}, la
 * consulta contesta por número (0360 si no existe, 0361 o 0362 con los CDC de <b>ese</b> lote) y cada documento
 * aprobado trae su {@code dProtAut}. Con los escenarios fijos de siempre ({@link Scenario#batchReceived()} y
 * {@link Scenario#batchCompleted()}) estas pruebas fallan: los dos lotes dan el mismo número y cualquier número da
 * 0362 con el mismo CDC fijo.
 */
public class SimulatedBatchesTest {

    /** Los escenarios de recepción y de consulta de lote que se prueban, con un registro propio. */
    private static Scenario[] escenarios(SimulatedBatches registro, boolean concluido) {
        return new Scenario[]{Scenario.batchReceivedNumbered(registro), Scenario.batchQueryByNumber(registro, concluido)};
    }

    private static DocumentoElectronico factura(int numero) {
        DocumentoElectronico de = CasosDePrueba.documentos().get(4).construir();
        de.getgDatGralOpe().getgEmis().setdNomEmi("DE generado en ambiente de prueba - sin valor comercial ni fiscal");
        de.getgDtipDE().getgCamItemList().get(0).setdDesProSer(
                "DOCUMENTO ELECTRÓNICO SIN VALOR COMERCIAL NI FISCAL - GENERADO EN AMBIENTE DE PRUEBA");
        de.getgTimb().setdNumDoc(String.format("%07d", numero));
        return de;
    }

    @Test
    public void dosLotesDanNumerosDistintosYCadaConsultaTraeSusCdc() throws Exception {
        try (SifenSimulator sim = SifenSimulator.start()) {
            Scenario[] e = escenarios(new SimulatedBatches(), true);
            sim.on(SimulatedService.RECEIVE_BATCH, e[0]);
            sim.on(SimulatedService.QUERY_BATCH, e[1]);
            ISifenClient c = SifenClient.create(sim.config());
            SignedDocument a = c.sign(factura(911));
            SignedDocument b = c.sign(factura(912));
            SignedDocument d = c.sign(factura(913));
            BatchSendResult uno = c.sendBatch(List.of(a, b));
            BatchSendResult dos = c.sendBatch(List.of(d));
            Assertions.assertNotEquals(uno.getBatchNumber(), dos.getBatchNumber(), "cada lote con su número");
            for (String n : List.of(uno.getBatchNumber(), dos.getBatchNumber())) {
                Assertions.assertTrue(n.matches("\\d{1,15}"), "numérico, hasta 15 dígitos (MT v150 §9.2): " + n);
            }
            BatchQueryResult r1 = c.queryBatch(uno.getBatchNumber());
            Assertions.assertEquals(BatchStatus.COMPLETED, r1.getStatus());
            Assertions.assertEquals(List.of(a.getCdc(), b.getCdc()), r1.getResults().stream().map(SendResult::getCdc).toList(),
                    "los CDC de ese lote, en su orden");
            BatchQueryResult r2 = c.queryBatch(dos.getBatchNumber());
            Assertions.assertEquals(List.of(d.getCdc()), r2.getResults().stream().map(SendResult::getCdc).toList());
            Assertions.assertTrue(r1.getResults().stream().allMatch(x -> x.getStatus() == ResultStatus.APPROVED));
            Set<String> protocolos = new HashSet<>();
            r1.getResults().forEach(x -> protocolos.add(x.getAuthorizationProtocol()));
            r2.getResults().forEach(x -> protocolos.add(x.getAuthorizationProtocol()));
            Assertions.assertEquals(3, protocolos.size(), "un dProtAut distinto por documento: " + protocolos);
            for (String p : protocolos) {
                Assertions.assertTrue(p.matches("[0-9]{1,10}"),
                        "E5-08: el dProtAut del 0362 cumple [0-9]{1,10} (WS_SiConsLote_v141.xsd, tgResProcLote): " + p);
            }
            Assertions.assertEquals(r1.getResults().get(0).getAuthorizationProtocol(),
                    c.queryBatch(uno.getBatchNumber()).getResults().get(0).getAuthorizationProtocol(),
                    "el mismo protocolo en cada consulta");
        }
    }

    @Test
    public void registerDesdeVariosHilosDaNumerosDistintos() throws Exception {
        SimulatedBatches registro = new SimulatedBatches();
        int hilos = 8;
        int porHilo = 250;
        ExecutorService pool = Executors.newFixedThreadPool(hilos);
        CountDownLatch largada = new CountDownLatch(1);
        Set<String> numeros = ConcurrentHashMap.newKeySet();
        List<Future<?>> tareas = new ArrayList<>();
        for (int h = 0; h < hilos; h++) {
            tareas.add(pool.submit(() -> {
                largada.await();
                for (int i = 0; i < porHilo; i++) {
                    numeros.add(registro.register(List.of()));
                }
                return null;
            }));
        }
        largada.countDown();
        for (Future<?> t : tareas) {
            t.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();
        Assertions.assertEquals(hilos * porHilo, numeros.size(), "ningún número repetido");
        Assertions.assertEquals(hilos * porHilo, registro.size());
        Assertions.assertTrue(numeros.stream().allMatch(n -> n.matches("\\d{1,15}")));
    }

    @Test
    public void unSoloProtocoloPorCdcConConsultasSimultaneas() throws Exception {
        SimulatedBatches registro = new SimulatedBatches();
        String cdc = "0".repeat(43) + "1";
        String lote = registro.register(List.of(cdc));
        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch largada = new CountDownLatch(1);
        Set<Long> protocolos = ConcurrentHashMap.newKeySet();
        List<Future<?>> tareas = new ArrayList<>();
        for (int h = 0; h < 8; h++) {
            tareas.add(pool.submit(() -> {
                largada.await();
                for (int i = 0; i < 100; i++) {
                    protocolos.add(registro.protocol(lote, cdc));
                }
                return null;
            }));
        }
        largada.countDown();
        for (Future<?> t : tareas) {
            t.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();
        Assertions.assertEquals(1, protocolos.size(), "el mismo protocolo en todas las consultas: " + protocolos);
        long p = protocolos.iterator().next();
        Assertions.assertTrue(p >= 1 && p <= SimulatedBatches.PROTOCOL_MAX, "de 1 a 10 dígitos: " + p);
        Assertions.assertNull(registro.protocol(lote, "1".repeat(44)), "un CDC que no es del lote no tiene protocolo");
        Assertions.assertNull(registro.protocol("1", cdc), "un lote que no existe tampoco");
    }

    @Test
    public void elGeneradorDeProtocolosCreceYNoPasaDeDiezDigitos() {
        long anterior = SimulatedBatches.nextProtocol();
        for (int i = 0; i < 1000; i++) {
            long p = SimulatedBatches.nextProtocol();
            Assertions.assertTrue(p > anterior, "siempre crece");
            Assertions.assertTrue(String.valueOf(p).length() <= 10, "hasta 10 dígitos: " + p);
            anterior = p;
        }
    }

    @Test
    public void cdcsOfSinXdeConBase64InvalidoYConPrefijo() throws Exception {
        Assertions.assertEquals(List.of(), SimulatedBatches.cdcsOf(null));
        Assertions.assertEquals(List.of(), SimulatedBatches.cdcsOf("<rEnvioLote><dId>1</dId></rEnvioLote>"), "sin xDE");
        Assertions.assertEquals(List.of(), SimulatedBatches.cdcsOf("<xDE>esto no es base64 !!</xDE>"), "base64 inválido");
        Assertions.assertEquals(List.of(), SimulatedBatches.cdcsOf("<xDE>" + Base64.getEncoder().encodeToString(
                "no es un zip".getBytes(StandardCharsets.UTF_8)) + "</xDE>"), "base64 válido que no es zip");
        String a = "0".repeat(43) + "1";
        String b = "0".repeat(43) + "2";
        String rLote = "<rLoteDE><rDE><ns:DE xmlns:ns=\"http://ekuatia.set.gov.py/sifen/xsd\" Id=\"" + a + "\"/></rDE>"
                + "<rDE><DE Id=\"" + b + "\"/></rDE></rLoteDE>";
        ByteArrayOutputStream zip = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(zip)) {
            z.putNextEntry(new ZipEntry("lote.xml"));
            z.write(rLote.getBytes(StandardCharsets.UTF_8));
            z.closeEntry();
        }
        String b64 = Base64.getEncoder().encodeToString(zip.toByteArray());
        Assertions.assertEquals(List.of(a, b), SimulatedBatches.cdcsOf("<ns2:rEnvioLote><ns2:xDE>" + b64
                + "</ns2:xDE></ns2:rEnvioLote>"), "xDE con prefijo de espacio de nombres y DE con y sin prefijo");
        Assertions.assertEquals(List.of(a, b), SimulatedBatches.cdcsOf("<xDE>\n" + b64 + "\n</xDE>"), "con saltos de línea");
    }

    @Test
    public void unNumeroInexistenteDa0360() throws Exception {
        try (SifenSimulator sim = SifenSimulator.start()) {
            Scenario[] e = escenarios(new SimulatedBatches(), true);
            sim.on(SimulatedService.RECEIVE_BATCH, e[0]);
            sim.on(SimulatedService.QUERY_BATCH, e[1]);
            ISifenClient c = SifenClient.create(sim.config());
            c.sendBatch(List.of(c.sign(factura(921))));
            BatchQueryResult r = c.queryBatch("123");
            Assertions.assertEquals(BatchStatus.NOT_FOUND, r.getStatus(), "0360");
            Assertions.assertEquals("0360", r.getResponseCode());
            Assertions.assertTrue(r.getResults().isEmpty());
        }
    }

    @Test
    public void enProcesoDa0361SoloParaUnLoteRecibido() throws Exception {
        try (SifenSimulator sim = SifenSimulator.start()) {
            Scenario[] e = escenarios(new SimulatedBatches(), false);
            sim.on(SimulatedService.RECEIVE_BATCH, e[0]);
            sim.on(SimulatedService.QUERY_BATCH, e[1]);
            ISifenClient c = SifenClient.create(sim.config());
            BatchSendResult lote = c.sendBatch(List.of(c.sign(factura(931))));
            BatchQueryResult r = c.queryBatch(lote.getBatchNumber());
            Assertions.assertEquals(BatchStatus.IN_PROCESS, r.getStatus());
            Assertions.assertEquals("0361", r.getResponseCode());
            Assertions.assertEquals(BatchStatus.NOT_FOUND, c.queryBatch("987654321").getStatus());
        }
    }

    /**
     * Cambia una propiedad de sistema de toda la JVM ({@link SifenSimulator#NUMBERED_PROPERTY}) y la devuelve al
     * terminar: es seguro mientras surefire no corra clases de prueba en paralelo en esta JVM (hoy no lo hace en
     * {@code sifen/pom.xml}). Si eso cambia, esta prueba tiene que ir aparte.
     */
    @Test
    public void elModoNumeradoCambiaLosEscenariosPorOmisionYSinElNo() throws Exception {
        String antes = System.getProperty(SifenSimulator.NUMBERED_PROPERTY);
        try {
            System.setProperty(SifenSimulator.NUMBERED_PROPERTY, "true");
            try (SifenSimulator sim = SifenSimulator.start()) {
                ISifenClient c = SifenClient.create(sim.config());
                BatchSendResult uno = c.sendBatch(List.of(c.sign(factura(941))));
                BatchSendResult dos = c.sendBatch(List.of(c.sign(factura(942))));
                Assertions.assertNotEquals(uno.getBatchNumber(), dos.getBatchNumber());
                Assertions.assertEquals(BatchStatus.NOT_FOUND, c.queryBatch(Scenario.BATCH_NUMBER).getStatus(),
                        "el número fijo de siempre no es de ningún lote");
                Assertions.assertEquals(1, c.queryBatch(dos.getBatchNumber()).getResults().size());
                SendResult x = c.send(c.sign(factura(943)));
                SendResult y = c.send(c.sign(factura(944)));
                Assertions.assertEquals(ResultStatus.APPROVED, x.getStatus());
                Assertions.assertNotEquals(x.getAuthorizationProtocol(), y.getAuthorizationProtocol(),
                        "§5.16.2: un dProtAut por documento aprobado");
                Assertions.assertTrue(x.getAuthorizationProtocol().matches("[0-9]{1,10}"),
                        "el mismo criterio de protocolo que el 0362: " + x.getAuthorizationProtocol());
                sim.reset();
                BatchSendResult tres = c.sendBatch(List.of(c.sign(factura(945))));
                Assertions.assertEquals(1, c.queryBatch(uno.getBatchNumber()).getResults().size(),
                        "reset no olvida los lotes ya recibidos (el registro es el de la JVM)");
                Assertions.assertNotEquals(dos.getBatchNumber(), tres.getBatchNumber());
            }
            System.clearProperty(SifenSimulator.NUMBERED_PROPERTY);
            try (SifenSimulator sim = SifenSimulator.start()) {
                ISifenClient c = SifenClient.create(sim.config());
                Assertions.assertEquals(Scenario.BATCH_NUMBER, c.sendBatch(List.of(c.sign(factura(951)))).getBatchNumber(),
                        "sin la propiedad, el número fijo de siempre");
                Assertions.assertEquals(Scenario.AUTHORIZATION_PROTOCOL, c.send(c.sign(factura(952))).getAuthorizationProtocol());
            }
        } finally {
            if (antes == null) {
                System.clearProperty(SifenSimulator.NUMBERED_PROPERTY);
            } else {
                System.setProperty(SifenSimulator.NUMBERED_PROPERTY, antes);
            }
        }
    }
}
