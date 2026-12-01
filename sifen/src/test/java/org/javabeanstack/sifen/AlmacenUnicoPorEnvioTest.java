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

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.javabeanstack.sifen.api.ResultStatus;
import org.javabeanstack.sifen.api.SignedDocument;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.internal.cert.CertificateStore;
import org.javabeanstack.sifen.internal.facade.ClientCore;
import org.javabeanstack.sifen.internal.facade.LegacyCores;
import org.javabeanstack.sifen.simulator.Scenario;
import org.javabeanstack.sifen.simulator.SifenSimulator;
import org.javabeanstack.sifen.simulator.SimulatedService;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * El almacén de certificados de la validación y la firma, uno por objeto de configuración
 * ({@link CertificateStore#of(SifenConfig)}), y el motor heredado, uno por objeto de configuración
 * ({@link LegacyCores#of(SifenConfig)}).
 *
 * <ul>
 * <li>En el camino de {@code SifenClient}, la validación y la firma de un envío usan un solo almacén, con una sola
 * entrada de certificado, y los envíos siguientes del mismo cliente reusan ese almacén. Al cerrarse el cliente, el
 * almacén sale del mapa.</li>
 * <li>El alta en los dos mapas débiles es atómica: varios hilos que piden a la vez el valor de una misma configuración
 * reciben el mismo objeto. Después de soltarlo, el pedido siguiente crea otro.</li>
 * </ul>
 *
 * <p>El mapa de los almacenes se lee por reflexión, solo para contar sus valores por identidad; la prueba no lo cambia.
 * No depende del recolector de basura: el cliente retiene su configuración mientras se mide.</p>
 */
public class AlmacenUnicoPorEnvioTest {
    private static final int HILOS = 16;
    private static final int RONDAS = 50;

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

    /** Un envío de {@code SifenClient} (firma y envío) usa un solo almacén, con una sola carga; el cliente lo reusa. */
    @Test
    public void unEnvioDeSifenClientUsaUnSoloAlmacen() throws Exception {
        sim.reset();
        sim.on(SimulatedService.RECEIVE_DE, Scenario.approved());
        SifenConfig cfg = sim.config();
        cfg.setMaxRetries(0);
        cfg.setRetryBackoffMs(0);
        ISifenClient c = SifenClient.create(cfg);
        try {
            Set<CertificateStore> antes = almacenes();

            SignedDocument primero = c.sign(documento("0000803"));
            Assertions.assertEquals(ResultStatus.APPROVED, c.send(primero).getStatus());
            Set<CertificateStore> nuevos = almacenes();
            nuevos.removeAll(antes);
            Assertions.assertEquals(1, nuevos.size(), "almacenes nuevos tras el primer envío");
            CertificateStore almacen = nuevos.iterator().next();
            Assertions.assertEquals(1, entradas(almacen), "cargas del certificado en el almacén del envío");

            SignedDocument segundo = c.sign(documento("0000804"));
            Assertions.assertEquals(ResultStatus.APPROVED, c.send(segundo).getStatus());
            Set<CertificateStore> despues = almacenes();
            despues.removeAll(antes);
            Assertions.assertEquals(Set.of(almacen), despues, "el segundo envío reusa el almacén");
            Assertions.assertEquals(1, entradas(almacen), "sigue con una sola carga");

            c.close();
            Assertions.assertFalse(almacenes().contains(almacen), "al cerrarse el cliente, el almacén sale del mapa");
        } finally {
            c.close();
        }
    }

    /** El alta en los dos mapas débiles es atómica y lo soltado se vuelve a crear. Sin configuración no se guarda. */
    @Test
    public void elAltaEnLosDosMapasDebilesEsAtomica() throws Exception {
        ExecutorService hilos = Executors.newFixedThreadPool(HILOS);
        try {
            for (int i = 0; i < RONDAS; i++) {
                SifenConfig cfg = FixturesSifen.configuracion();
                List<Object> almacenes = aLaVez(hilos, () -> CertificateStore.of(cfg));
                List<Object> motores = aLaVez(hilos, () -> LegacyCores.of(cfg));
                Assertions.assertEquals(1, distintos(almacenes), "almacenes de una misma configuración, ronda " + i);
                Assertions.assertEquals(1, distintos(motores), "motores de una misma configuración, ronda " + i);
                Assertions.assertSame(almacenes.get(0), CertificateStore.of(cfg));
                Assertions.assertSame(motores.get(0), LegacyCores.of(cfg));

                CertificateStore.release(cfg);
                LegacyCores.release(cfg);
                Assertions.assertNotSame(almacenes.get(0), CertificateStore.of(cfg), "soltado, se crea otro almacén");
                Assertions.assertNotSame(motores.get(0), LegacyCores.of(cfg), "soltado, se crea otro motor");
                CertificateStore.release(cfg);
                LegacyCores.release(cfg);
            }
        } finally {
            hilos.shutdownNow();
            Assertions.assertTrue(hilos.awaitTermination(10, TimeUnit.SECONDS));
        }
        Assertions.assertNotSame(CertificateStore.of(null), CertificateStore.of(null),
                "sin configuración, uno nuevo cada vez");
        ClientCore sinConfiguracion = LegacyCores.of(null);
        Assertions.assertNotSame(sinConfiguracion, LegacyCores.of(null), "sin configuración, uno nuevo cada vez");
    }

    // ------------------------------------------------------------------ ayudantes

    private interface Pedido {
        Object pedir();
    }

    /** Corre el pedido en todos los hilos, soltados a la vez. */
    private static List<Object> aLaVez(ExecutorService hilos, Pedido pedido) throws Exception {
        CountDownLatch listos = new CountDownLatch(HILOS);
        CountDownLatch largada = new CountDownLatch(1);
        List<Future<Object>> futuros = new ArrayList<>();
        for (int i = 0; i < HILOS; i++) {
            futuros.add(hilos.submit(() -> {
                listos.countDown();
                largada.await();
                return pedido.pedir();
            }));
        }
        Assertions.assertTrue(listos.await(10, TimeUnit.SECONDS), "los hilos no arrancaron");
        largada.countDown();
        List<Object> out = new ArrayList<>();
        for (Future<Object> f : futuros) {
            out.add(f.get(10, TimeUnit.SECONDS));
        }
        return out;
    }

    private static int distintos(List<Object> valores) {
        Set<Object> s = Collections.newSetFromMap(new IdentityHashMap<>());
        s.addAll(valores);
        return s.size();
    }

    /** Los almacenes del mapa por configuración, por identidad. */
    private static Set<CertificateStore> almacenes() throws Exception {
        Field f = CertificateStore.class.getDeclaredField("BY_CONFIG");
        f.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<SifenConfig, CertificateStore> mapa = (Map<SifenConfig, CertificateStore>) f.get(null);
        Set<CertificateStore> out = Collections.newSetFromMap(new IdentityHashMap<>());
        synchronized (mapa) {
            out.addAll(mapa.values());
        }
        return out;
    }

    /** Cuántos certificados cargó un almacén. */
    private static int entradas(CertificateStore almacen) throws Exception {
        Field f = CertificateStore.class.getDeclaredField("entradas");
        f.setAccessible(true);
        return ((Map<?, ?>) f.get(almacen)).size();
    }

    /** El DE del caso 4 del catálogo, como en {@code LecturaRespuestasTest}, con su propio número. */
    private static DocumentoElectronico documento(String numero) {
        DocumentoElectronico de = CasosDePrueba.documentos().get(4).construir();
        de.getgDatGralOpe().getgEmis().setdNomEmi("DE generado en ambiente de prueba - sin valor comercial ni fiscal");
        de.getgDtipDE().getgCamItemList().get(0).setdDesProSer(
                "DOCUMENTO ELECTRÓNICO SIN VALOR COMERCIAL NI FISCAL - GENERADO EN AMBIENTE DE PRUEBA");
        de.getgTimb().setdNumDoc(numero);
        return de;
    }
}
