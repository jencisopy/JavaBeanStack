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
package org.javabeanstack.sifen.internal.calc;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.test.caracterizacion.Caracterizacion;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link DECalculator} (plan JBSSIF, §7.2.2, encargo 7): en cada fuente, {@code compute(de)} sobre la instancia
 * recién creada, <b>antes</b> de generar, da lo mismo que los getters después de {@code generarXml} sobre esa misma
 * instancia (importes de cada ítem, IVA y los 24 totales, con {@code equals} de {@code BigDecimal}); volver a
 * calcular después de generar da lo mismo; {@code compute} no modifica el documento; con {@code iTiDE} 7,
 * {@code totals()} es nulo.
 *
 * <p>Esto prueba que {@code calc} da lo mismo que el armado de hoy; la equivalencia del armado de hoy con el de antes
 * la fijan los golden (G2) y la foto {@code calculados} (G6). Validación previa apagada, como los golden.</p>
 */
public class DECalculatorTest {
    private static SifenConfig cfg;
    private static GenerationCtx ctx;

    private static final String LIBRERIA = "org.javabeanstack.sifen";

    @BeforeAll
    public static void configurar() {
        cfg = FixturesSifen.configuracion();
        ctx = FixturesSifen.contexto(cfg);
        // las variantes que no generan terminan en JBS-INT-00, que la librería registra con la traza: se apaga solo acá
        org.apache.logging.log4j.core.LoggerContext contexto = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        org.apache.logging.log4j.core.config.LoggerConfig apagado = org.apache.logging.log4j.core.config.LoggerConfig.newBuilder()
                .withLoggerName(LIBRERIA).withLevel(org.apache.logging.log4j.Level.OFF).withAdditivity(false)
                .withConfig(contexto.getConfiguration()).build();
        contexto.getConfiguration().addLogger(LIBRERIA, apagado);
        contexto.updateLoggers();
    }

    @org.junit.jupiter.api.AfterAll
    public static void restaurar() {
        org.apache.logging.log4j.core.LoggerContext contexto = (org.apache.logging.log4j.core.LoggerContext) org.apache.logging.log4j.LogManager.getContext(false);
        contexto.getConfiguration().removeLogger(LIBRERIA);
        contexto.updateLoggers();
    }

    /** Variantes de cada fuente que tocan ramas que el catálogo casi no tiene. */
    static Map<String, Consumer<DocumentoElectronico>> variants() {
        Map<String, Consumer<DocumentoElectronico>> m = new LinkedHashMap<>();
        m.put("", de -> { });
        m.put("+iTImp=ISC", de -> gOpeCom(de, TTImp.ISC));
        m.put("+iTImp=RENTA", de -> gOpeCom(de, TTImp.RENTA));
        m.put("+iTImp=NINGUNO", de -> gOpeCom(de, TTImp.NINGUNO));
        m.put("+iTImp=IVA_RENTA", de -> gOpeCom(de, TTImp.IVA_RENTA));
        m.put("+sinRedondeo", de -> de.setRedondeo(Boolean.FALSE));
        m.put("+comision", de -> {
            if (de.getgTotSub() != null) {
                de.getgTotSub().setdComi(new BigDecimal("110000"));
            }
        });
        return m;
    }

    private static void gOpeCom(DocumentoElectronico de, TTImp imp) {
        if (de.getgDatGralOpe() != null && de.getgDatGralOpe().getgOpeCom() != null) {
            de.getgDatGralOpe().getgOpeCom().setiTImp(imp);
        }
    }

    /** Qué ramas tocó la corrida (para que ninguna pase en vacío). */
    private final Map<String, Integer> ramas = new TreeMap<>();

    private void rama(String r) {
        ramas.merge(r, 1, Integer::sum);
    }

    @Test
    public void computeBeforeGenerationEqualsTheGettersAfterGenerarXmlInEverySource() throws Exception {
        List<String> fallas = new ArrayList<>();
        Map<String, Integer> salidas = new TreeMap<>();
        int compared = 0;
        for (CalcFixtures.Source s : CalcFixtures.sources()) {
            for (Map.Entry<String, Consumer<DocumentoElectronico>> v : variants().entrySet()) {
                String clave = s.key() + v.getKey();
                DocumentoElectronico de = s.create().get();
                v.getValue().accept(de);
                List<String> before = Caracterizacion.volcar(de);
                DEAmounts calc;
                Throwable calcError = null;
                try {
                    calc = DECalculator.compute(de);
                } catch (RuntimeException e) {
                    calc = null;
                    calcError = e;
                }
                if (!before.equals(Caracterizacion.volcar(de))) {
                    fallas.add(clave + ": compute modificó el DE");
                }
                Throwable genError = null;
                try {
                    de.generarXml(ctx, cfg);
                } catch (Exception e) {
                    genError = e;
                }
                if (v.getKey().isEmpty() && genError != null) {
                    fallas.add(clave + ": la fuente original no genera: " + Caracterizacion.error(genError));
                    continue;
                }
                if (genError != null) {
                    salidas.merge(calcError == null ? "generarXml falla, compute no" : "fallan los dos", 1, Integer::sum);
                    continue;
                }
                if (calcError != null) {
                    fallas.add(clave + ": generarXml terminó bien y compute lanzó " + Caracterizacion.error(calcError));
                    continue;
                }
                salidas.merge("generan los dos", 1, Integer::sum);
                List<String> d = ModelAmounts.differences(ModelAmounts.of(de), calc);
                if (!d.isEmpty()) {
                    fallas.add(clave + ": " + d);
                }
                // volver a calcular después de generar da lo mismo
                List<String> d2 = ModelAmounts.differences(calc, DECalculator.compute(de));
                if (!d2.isEmpty()) {
                    fallas.add(clave + " (recalculado): " + d2);
                }
                contarRamas(de, calc);
                compared++;
            }
        }
        System.out.println("DECalculatorTest: " + compared + " DE comparados (" + CalcFixtures.sources().size() + " fuentes × "
                + variants().size() + " variantes); " + salidas + "; ramas " + ramas);
        Assertions.assertTrue(fallas.isEmpty(), fallas.size() + " diferencias:\n" + String.join("\n", fallas));
        Assertions.assertTrue(compared >= 136, "compared " + compared);
        for (String r : List.of("iTiDE=7", "iTiDE=4", "iTImp=2 fuera de la autofactura", "dCondTiCam=2",
                "ítem sin gCamIVA", "IVA recalculado", "IVA del modelo", "dComi≠0", "redondeo=false")) {
            Assertions.assertTrue(ramas.getOrDefault(r, 0) > 0, "ninguna fuente toca la rama «" + r + "»: " + ramas);
        }
    }

    private void contarRamas(DocumentoElectronico de, DEAmounts calc) {
        int tipo = de.getgTimb().getiTiDE().getVal();
        rama("iTiDE=" + tipo);
        if (tipo == 7) {
            Assertions.assertNull(calc.totals(), "remisión con totales");
        } else {
            Assertions.assertNotNull(calc.totals());
            if (de.getgTotSub().getdComi() != null && de.getgTotSub().getdComi().signum() != 0) {
                rama("dComi≠0");
            }
            if (Boolean.FALSE.equals(de.getgTotSub().getRedondeo())) {
                rama("redondeo=false");
            }
        }
        if (de.getgDatGralOpe().getgOpeCom() != null) {
            TTImp imp = de.getgDatGralOpe().getgOpeCom().getiTImp();
            if (imp != null && imp.getVal() == 2 && tipo != 4) {
                rama("iTImp=2 fuera de la autofactura");
            }
            if (de.getgDatGralOpe().getgOpeCom().getdCondTiCam() != null && de.getgDatGralOpe().getgOpeCom().getdCondTiCam().getVal() == 2) {
                rama("dCondTiCam=2");
            }
            boolean recalcula = imp != null && imp.getVal() != 2 && tipo != 4 && tipo != 7;
            for (TgCamItem item : de.getgDtipDE().getgCamItemList()) {
                if (item.getgCamIVA() == null) {
                    rama("ítem sin gCamIVA");
                } else {
                    rama(recalcula ? "IVA recalculado" : "IVA del modelo");
                }
            }
        }
    }

    /** La remisión no tiene totales: {@code totals()} es nulo y los importes del ítem son los del modelo. */
    @Test
    public void remissionHasNoTotals() throws Exception {
        int remisiones = 0;
        for (CalcFixtures.Source s : CalcFixtures.sources()) {
            DocumentoElectronico de = s.create().get();
            if (de.getgTimb().getiTiDE().getVal() != 7) {
                continue;
            }
            DEAmounts a = DECalculator.compute(de);
            Assertions.assertNull(a.totals(), s.key());
            Assertions.assertEquals(ModelAmounts.of(de).items(), a.items(), s.key());
            remisiones++;
        }
        Assertions.assertTrue(remisiones > 0, "hay remisiones entre las fuentes");
    }

    @Test
    public void totalsHaveTwentyFourComponents() {
        Assertions.assertEquals(24, ModelAmounts.TOTALS);
    }

    @Test
    public void amountsListsAreImmutable() throws Exception {
        DEAmounts a = DECalculator.compute(CalcFixtures.sources().get(0).create().get());
        Assertions.assertThrows(UnsupportedOperationException.class, () -> a.items().clear());
        Assertions.assertThrows(UnsupportedOperationException.class, () -> a.vat().clear());
    }
}
