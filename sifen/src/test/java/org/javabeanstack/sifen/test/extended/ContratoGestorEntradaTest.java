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
package org.javabeanstack.sifen.test.extended;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import org.javabeanstack.sifen.api.extended.Ajuste;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.IGestorComprobante;
import org.javabeanstack.sifen.api.extended.Receptor;
import org.javabeanstack.sifen.api.extended.ResultadoAjuste;
import org.javabeanstack.sifen.api.extended.VistaComprobante;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * CA8-05: el gestor cumple su contrato (mismo comprobante, mismos ajustes, también con la misma instancia en varios hilos)
 * y sus fallas no rompen {@code build()} (D47, RNF9).
 */
public class ContratoGestorEntradaTest {

    /** Un gestor de prueba que asigna y modifica, sin estado. */
    static final IGestorComprobante ASIGNA_Y_MODIFICA = v -> {
        v.set("receptor.codigoCliente", "C-" + v.getComprobante().getNumero());
        v.set("emisor.sucursal", "SUCURSAL " + v.getComprobante().getEstablecimiento());
        if (v.get("transporte.entregas[1].telefono") != null) {
            v.set("transporte.entregas[1].telefono", "021 000001");
        }
    };

    /** Un gestor de prueba que intenta campos prohibidos, sin estado. */
    static final IGestorComprobante PROHIBIDOS = v -> {
        v.set("receptor.ruc", "7654321");
        v.set("items[0].precioUnitario", "1");
        v.clear("fechaEmision");
        v.set("receptor.numeroCasa", "1");
        v.set("noExiste", "x");
    };

    /** Los gestores del contrato. */
    static final Map<String, IGestorComprobante> GESTORES = Map.of("flexible", IGestorComprobante.flexible(),
            "asignaYModifica", ASIGNA_Y_MODIFICA, "prohibidos", PROHIBIDOS);

    /** El comprobante del contrato: con un teléfono para F1 y la dirección sin ciudad para F2. */
    private static Comprobante.Builder comprobante() {
        Receptor r = DatosGestor.receptor().telefono("021 ABC").ubicacion(DatosGestor.sinCiudad()).build();
        return DatosGestor.factura().receptor(r);
    }

    /** Mismo comprobante, mismos ajustes ({@code equals}), dos veces seguidas y en varios hilos con la misma instancia. */
    @Test
    public void mismaEntradaMismosAjustesTambienEnVariosHilos() throws Exception {
        for (Map.Entry<String, IGestorComprobante> g : GESTORES.entrySet()) {
            Supplier<Comprobante> armar = () -> comprobante().gestor(g.getValue()).build();
            Comprobante referencia = armar.get();
            Assertions.assertFalse(referencia.getAjustes().isEmpty(), g.getKey() + " escribe o intenta escribir algo");
            Comprobante otra = armar.get();
            Assertions.assertEquals(referencia, otra, g.getKey());
            Assertions.assertEquals(referencia.getAjustes(), otra.getAjustes(), g.getKey());
            ExecutorService hilos = Executors.newFixedThreadPool(8);
            try {
                List<Callable<Comprobante>> tareas = new ArrayList<>();
                for (int i = 0; i < 200; i++) {
                    tareas.add(armar::get);
                }
                for (Future<Comprobante> f : hilos.invokeAll(tareas)) {
                    Comprobante e = f.get();
                    Assertions.assertEquals(referencia, e, g.getKey());
                    Assertions.assertEquals(referencia.getAjustes(), e.getAjustes(), g.getKey());
                }
            } finally {
                hilos.shutdownNow();
            }
        }
    }

    /** Los ajustes de los gestores de prueba son los esperados. */
    @Test
    public void losGestoresDePruebaHacenLoQueDicen() {
        Comprobante asigna = comprobante().gestor(ASIGNA_Y_MODIFICA).build();
        Assertions.assertEquals("C-0000001", asigna.getReceptor().getCodigoCliente());
        Assertions.assertEquals("SUCURSAL 001", asigna.getEmisor().getSucursal());
        Assertions.assertEquals("021 000001", asigna.getTransporte().getEntregas().get(1).getTelefono());
        Assertions.assertEquals(List.of(ResultadoAjuste.MODIFICADO, ResultadoAjuste.MODIFICADO, ResultadoAjuste.MODIFICADO),
                asigna.getAjustes().stream().map(Ajuste::getResultado).toList());
        Comprobante prohibidos = comprobante().gestor(PROHIBIDOS).build();
        Assertions.assertEquals(comprobante().build(), prohibidos);
        Assertions.assertEquals(5, prohibidos.getAjustes().size());
        for (Ajuste a : prohibidos.getAjustes()) {
            Assertions.assertEquals(ResultadoAjuste.IGNORADO_NO_PERMITIDO, a.getResultado(), a.getRuta());
        }
    }

    /** Escribe dos campos, intenta uno prohibido y lanza. */
    private static IGestorComprobante queLanza(Throwable error) {
        return v -> {
            v.set("receptor.email", "otro@example.com");
            v.clear("receptor.telefono");
            v.set("receptor.ruc", "7654321");
            ContratoGestorEntradaTest.<RuntimeException>lanzar(error);
        };
    }

    /** Lanza una excepción comprobada sin declararla. */
    @SuppressWarnings("unchecked")
    private static <T extends Throwable> void lanzar(Throwable error) throws T {
        throw (T) error;
    }

    private static void afirmarFallido(Throwable error) {
        Comprobante sin = comprobante().build();
        Comprobante e = Assertions.assertDoesNotThrow(() -> comprobante().gestor(queLanza(error)).build());
        Assertions.assertEquals(sin, e, "ningún campo cambió");
        Assertions.assertEquals("021 ABC", e.getReceptor().getTelefono());
        Assertions.assertEquals(1, e.getAjustes().size());
        Ajuste a = e.getAjustes().get(0);
        Assertions.assertEquals(ResultadoAjuste.GESTOR_FALLIDO, a.getResultado());
        Assertions.assertNull(a.getRuta());
        Assertions.assertNull(a.getValorAnterior());
        Assertions.assertNull(a.getValorNuevo());
        Assertions.assertEquals("El gestor lanzó una excepción: " + error.getClass().getName() + ".", a.getMotivo());
        Assertions.assertFalse(a.getMotivo().contains("0981"), "sin el mensaje de la excepción");
        Assertions.assertEquals("Ajuste[ruta=null, resultado=GESTOR_FALLIDO]", a.toString());
    }

    /** Un gestor que lanza una {@code RuntimeException} después de escribir dos campos y de un intento ignorado. */
    @Test
    public void unaRuntimeExceptionNoRompeBuild() {
        afirmarFallido(new IllegalStateException("telefono 0981 123456 del cliente"));
    }

    /** Un gestor que lanza una excepción comprobada sin declararla. */
    @Test
    public void unaExcepcionComprobadaNoRompeBuild() {
        afirmarFallido(new IOException("direccion 0981 de la persona"));
    }

    /**
     * Un {@code InterruptedException} del gestor deja el ajuste {@code GESTOR_FALLIDO} y el hilo conserva la marca de
     * interrupción; con otra excepción, la marca queda como estaba.
     */
    @Test
    public void unaInterruptedExceptionConservaLaMarcaDelHilo() {
        try {
            Assertions.assertFalse(Thread.currentThread().isInterrupted());
            afirmarFallido(new InterruptedException("interrumpido"));
            Assertions.assertTrue(Thread.interrupted(), "la marca de interrupción se restauró (y se limpia acá)");
            afirmarFallido(new IllegalStateException("otra"));
            Assertions.assertFalse(Thread.currentThread().isInterrupted(), "otra excepción no marca el hilo");
        } finally {
            Thread.interrupted();   // el hilo del test queda limpio pase lo que pase
        }
    }

    /** Un {@code Error} de la JVM no se atrapa. */
    @Test
    public void unErrorNoSeAtrapa() {
        Assertions.assertThrows(AssertionError.class,
                () -> comprobante().gestor(v -> {
                    throw new AssertionError("error de la JVM");
                }).build());
    }

    /** Una escritura en la vista después de {@code beforeBuild} no cambia nada ni lanza. */
    @Test
    public void unaEscrituraTardiaNoCambiaNada() throws Exception {
        AtomicReference<VistaComprobante> guardada = new AtomicReference<>();
        Comprobante e = comprobante().gestor(v -> {
            guardada.set(v);
            v.set("receptor.email", "otro@example.com");
        }).build();
        List<Ajuste> antes = e.getAjustes();
        VistaComprobante v = guardada.get();
        Assertions.assertDoesNotThrow(() -> {
            v.set("receptor.codigoCliente", "TARDE");
            v.clear("receptor.email");
        });
        Thread hilo = new Thread(() -> v.set("receptor.nombreFantasia", "OTRO HILO"));
        hilo.start();
        hilo.join();
        Assertions.assertEquals("otro@example.com", e.getReceptor().getEmail());
        Assertions.assertEquals("C-001", e.getReceptor().getCodigoCliente());
        Assertions.assertEquals(antes, e.getAjustes());
        Assertions.assertEquals(1, e.getAjustes().size());
        Assertions.assertFalse(v.isPermitido("receptor.email"));
    }
}
