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
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.validation.support.DEData;
import org.javabeanstack.sifen.internal.calc.DEAmounts;
import org.javabeanstack.sifen.internal.calc.DECalculator;
import org.javabeanstack.sifen.internal.calc.ModelAmounts;
import org.javabeanstack.sifen.internal.calc.PreviousCode;
import org.javabeanstack.sifen.internal.calc.PreviousCode.Outcome;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.test.caracterizacion.Caracterizacion;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@code internal.calc} sobre las mutaciones de {@link GrafoDe} (plan JBSSIF, §7.2.2, encargos 7 y 8): las mismas
 * fuentes de DE de {@code CaracterizacionMutacionesTest} (el catálogo corregido, los enriquecidos y la Fase 12; los
 * eventos no tienen importes) y los mismos puntos de mutación, con la validación apagada. Está en este paquete porque
 * {@link SoporteValidacion} y {@link GrafoDe} son de paquete.
 *
 * <ul>
 * <li>{@code DEData.itemTotal}, {@code operationTotal} y {@code totalInGuaranies} dan lo mismo que la fórmula de antes
 * ({@link PreviousCode}) en cada DE mutado, valor o tipo de excepción.</li>
 * <li>Cuando {@code generarXml} termina bien, {@code DECalculator.compute}, llamado antes sobre la misma instancia,
 * terminó bien y da lo mismo que los getters; recalcular después da lo mismo.</li>
 * <li>Cuando {@code generarXml} falla, solo se cuenta qué hizo {@code compute}: el orden de los errores es I7-30.</li>
 * </ul>
 */
public class CalcEquivalenceMutationTest {
    private static final String LIBRERIA = "org.javabeanstack.sifen";
    private static SifenConfig cfg;
    private static GenerationCtx ctx;

    @BeforeAll
    public static void configurar() {
        cfg = SoporteValidacion.configuracion(false);
        ctx = SoporteValidacion.contexto(cfg);
        Assertions.assertFalse(cfg.isPreValidationEnabled(), "con la validación apagada");
        // como CaracterizacionMutacionesTest: miles de JBS-INT-00 registrarían la traza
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

    record Sujeto(String id, Supplier<DocumentoElectronico> crear) {
    }

    static List<Sujeto> sujetos() {
        List<Sujeto> l = new ArrayList<>();
        for (SoporteValidacion.Fuente f : SoporteValidacion.fuentes()) {
            l.add(new Sujeto("catalogo/" + f.id(), f::crearCorregido));
        }
        for (SoporteValidacion.FuenteEnriquecida f : SoporteValidacion.fuentesEnriquecidas()) {
            l.add(new Sujeto("enriquecido/" + f.id(), f::crear));
        }
        for (SoporteValidacion.FuenteEnriquecida f : SoporteValidacion.fuentesFase12()) {
            l.add(new Sujeto("fase12/" + f.id(), f::crear));
        }
        return l;
    }

    @Test
    public void calcMatchesTheBuildAndThePreviousDeDataOnEveryMutation() {
        List<String> fallas = new ArrayList<>();
        Map<String, Integer> resumen = new TreeMap<>();
        int total = 0;
        for (Sujeto s : sujetos()) {
            List<GrafoDe.Punto> puntos = GrafoDe.puntos(s.crear().get());
            for (int i = -1; i < puntos.size(); i++) {
                DocumentoElectronico de = s.crear().get();
                String clave = s.id() + (i < 0 ? " (sin mutar)" : " " + puntos.get(i).ruta() + " <= " + puntos.get(i).tipo());
                if (i >= 0) {
                    try {
                        GrafoDe.aplicar(de, puntos.get(i));
                    } catch (RuntimeException e) {
                        resumen.merge("no aplica", 1, Integer::sum);
                        continue;
                    }
                }
                total++;
                // DEData: la fórmula de antes y la de ahora, sobre el DE mutado
                Outcome pi = PreviousCode.perItemOrError(de, PreviousCode::itemTotal);
                Outcome ni = PreviousCode.perItemOrError(de, DEData::itemTotal);
                Outcome po = Outcome.of(() -> PreviousCode.operationTotal(de));
                Outcome no = Outcome.of(() -> DEData.operationTotal(de));
                Outcome pg = Outcome.of(() -> PreviousCode.totalInGuaranies(de));
                Outcome ng = Outcome.of(() -> DEData.totalInGuaranies(de));
                if (!pi.equals(ni) || !po.equals(no) || !pg.equals(ng)) {
                    fallas.add(clave + ": DEData antes " + pi + " / " + po + " / " + pg + ", ahora " + ni + " / " + no + " / " + ng);
                }

                // DECalculator antes de generar, sobre la misma instancia
                DEAmounts calc = null;
                Throwable calcError = null;
                try {
                    calc = DECalculator.compute(de);
                } catch (RuntimeException e) {
                    calcError = e;
                }
                Throwable genError = null;
                try {
                    de.generarXml(ctx, cfg);
                } catch (Throwable e) {
                    genError = e;
                }
                if (genError == null) {
                    if (calcError != null) {
                        fallas.add(clave + ": generarXml terminó bien y compute lanzó " + Caracterizacion.error(calcError));
                        resumen.merge("genera; compute lanza", 1, Integer::sum);
                        continue;
                    }
                    List<String> d = ModelAmounts.differences(ModelAmounts.of(de), calc);
                    if (!d.isEmpty()) {
                        fallas.add(clave + ": " + d);
                    }
                    Outcome again = Outcome.of(() -> DECalculator.compute(de));
                    if (!again.ok() || !ModelAmounts.differences(calc, (DEAmounts) again.value()).isEmpty()) {
                        fallas.add(clave + ": recalcular después de generar da " + again);
                    }
                    resumen.merge("generan los dos", 1, Integer::sum);
                } else if (calcError == null) {
                    resumen.merge("generarXml falla; compute no", 1, Integer::sum);
                } else {
                    String mismo = Caracterizacion.error(calcError).equals(raiz(genError)) ? "misma raíz" : "otra raíz";
                    resumen.merge("fallan los dos, " + mismo, 1, Integer::sum);
                }
            }
        }
        System.out.println("CalcEquivalenceMutationTest: " + sujetos().size() + " fuentes, " + total + " DE (sin mutar y mutados); " + resumen);
        Assertions.assertTrue(fallas.isEmpty(), fallas.size() + " diferencias:\n" + String.join("\n", fallas.subList(0, Math.min(60, fallas.size()))));
        Assertions.assertTrue(resumen.getOrDefault("generan los dos", 0) > 1000, resumen.toString());
    }

    /** La raíz de un error del armado, en la forma de {@code Caracterizacion.error} sin envoltorio. */
    private static String raiz(Throwable t) {
        Throwable r = t;
        while (r.getCause() != null && r.getCause() != r) {
            r = r.getCause();
        }
        return Caracterizacion.error(r);
    }
}
