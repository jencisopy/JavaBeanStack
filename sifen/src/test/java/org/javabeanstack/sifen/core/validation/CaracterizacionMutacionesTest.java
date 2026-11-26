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
package org.javabeanstack.sifen.core.validation;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.event.TrGesEve;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.internal.request.MensajesSifen;
import org.javabeanstack.sifen.test.caracterizacion.Caracterizacion;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Foto de caracterización de las mutaciones con la validación previa <b>apagada</b> (plan JBSSIF, Fase 7, §7.2.1; D62,
 * G6; regla 1 del plan de §7.2: «tampoco el de un documento inválido con la validación apagada: si hoy sale el texto
 * {@code null}, sigue saliendo»).
 *
 * <p>Recorre los mismos puntos de mutación que {@code NullSafetyMutationTest} ({@link GrafoDe}: objeto o texto a
 * {@code null}, primitivo a {@code 0}, lista a {@code null}, vacía o con un {@code null}, grupo opcional vacío) sobre
 * las mismas fuentes —el catálogo por objeto y leído, los enriquecidos, los de la Fase 12 y los eventos— y, por cada
 * mutación, anota lo que hace hoy el armado sin validar: la huella del C14N de la salida, o el error normalizado (tipo,
 * código de {@code SifenException} y tipo de la causa raíz, nunca el mensaje). Cada mutación se genera dos veces: si
 * las dos salidas difieren queda {@code NO-DETERMINISTA} (la foto no depende del reloj ni del azar).</p>
 *
 * <p>La foto lleva una línea por fuente ({@code caracterizacion/mutaciones.tsv}: huella del volcado y cantidad de
 * mutaciones); el volcado por mutación se escribe con {@code -Djbs.sifen.caracterizacion.volcado}. Formato y
 * propiedades: {@link Caracterizacion}.</p>
 */
public class CaracterizacionMutacionesTest {
    private static final String LIBRERIA = "org.javabeanstack.sifen";
    private static SifenConfig cfg;
    private static GenerationCtx ctx;

    @BeforeAll
    public static void configurar() {
        cfg = SoporteValidacion.configuracion(false);
        ctx = SoporteValidacion.contexto(cfg);
        Assertions.assertFalse(cfg.isPreValidationEnabled(), "la foto es con la validación apagada");
        // miles de mutaciones terminan en JBS-INT-00, que la librería registra con la traza: se apaga solo acá
        LoggerContext contexto = (LoggerContext) LogManager.getContext(false);
        LoggerConfig apagado = LoggerConfig.newBuilder().withLoggerName(LIBRERIA).withLevel(Level.OFF)
                .withAdditivity(false).withConfig(contexto.getConfiguration()).build();
        contexto.getConfiguration().addLogger(LIBRERIA, apagado);
        contexto.updateLoggers();
    }

    @AfterAll
    public static void restaurar() {
        LoggerContext contexto = (LoggerContext) LogManager.getContext(false);
        contexto.getConfiguration().removeLogger(LIBRERIA);
        contexto.updateLoggers();
    }

    /** Una fuente a mutar: fábrica de instancias nuevas y cómo se genera su XML. */
    record Sujeto(String id, Supplier<Object> crear, boolean evento) {
    }

    static List<Sujeto> sujetos() {
        List<Sujeto> l = new ArrayList<>();
        for (SoporteValidacion.Fuente f : SoporteValidacion.fuentes()) {
            l.add(new Sujeto("catalogo/" + f.id(), f::crearCorregido, false));
        }
        for (SoporteValidacion.FuenteEnriquecida f : SoporteValidacion.fuentesEnriquecidas()) {
            l.add(new Sujeto("enriquecido/" + f.id(), f::crear, false));
        }
        for (SoporteValidacion.FuenteEnriquecida f : SoporteValidacion.fuentesFase12()) {
            l.add(new Sujeto("fase12/" + f.id(), f::crear, false));
        }
        for (SoporteValidacion.FuenteEvento f : SoporteValidacion.fuentesEvento()) {
            l.add(new Sujeto("evento/" + f.id(), f::crear, true));
        }
        return l;
    }

    @Test
    public void laSalidaOElErrorDeCadaMutacionSinValidarNoCambia() throws Exception {
        Map<String, String> foto = new LinkedHashMap<>();
        Map<String, List<String>> volcados = new LinkedHashMap<>();
        Map<String, Integer> resumen = new TreeMap<>();
        int total = 0;
        for (Sujeto s : sujetos()) {
            List<String> lineas = new ArrayList<>();
            lineas.add("(sin mutar) = " + generar(s, s.crear().get()));
            for (GrafoDe.Punto p : GrafoDe.puntos(s.crear().get())) {
                String uno = mutarYGenerar(s, p);
                String dos = mutarYGenerar(s, p);
                String r = uno.equals(dos) ? uno : "NO-DETERMINISTA";
                lineas.add(p.ruta() + " <= " + p.tipo() + " = " + r);
                resumen.merge(r.startsWith("OK ") ? "OK" : r, 1, Integer::sum);
                total++;
            }
            String clave = s.id().replace('/', ':');
            foto.put(clave, Caracterizacion.resumen(lineas));
            volcados.put(clave, lineas);
        }
        System.out.println("CaracterizacionMutacionesTest: " + foto.size() + " fuentes, " + total + " mutaciones; " + resumen);
        Assertions.assertFalse(resumen.containsKey("NO-DETERMINISTA"), "hay mutaciones cuya salida no es determinista: " + resumen);
        Caracterizacion.comparar("mutaciones", foto, volcados);
    }

    private String mutarYGenerar(Sujeto s, GrafoDe.Punto p) {
        Object raiz = s.crear().get();
        try {
            GrafoDe.aplicar(raiz, p);
        } catch (RuntimeException e) {
            return "NO-APLICA " + Caracterizacion.error(e);
        }
        return generar(s, raiz);
    }

    private String generar(Sujeto s, Object raiz) {
        try {
            String xml = s.evento()
                    ? MensajesSifen.mensajeEvento(NullSafetyMutationTest.envolver((TrGesEve) raiz), cfg)
                    : ((DocumentoElectronico) raiz).generarXml(ctx, cfg);
            return xml == null ? "NULL" : "OK " + Caracterizacion.c14n(xml);
        } catch (Throwable e) {
            return "ERROR " + Caracterizacion.error(e);
        }
    }
}
