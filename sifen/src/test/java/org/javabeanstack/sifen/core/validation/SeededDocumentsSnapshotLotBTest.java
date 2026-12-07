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

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.fields.request.de.TgCamCond;
import org.javabeanstack.sifen.core.fields.request.de.TgPaConEIni;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.test.caracterizacion.Caracterizacion;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Foto de los documentos generados del diferencial del lote (b) de §7.2.3 (plan JBSSIF, Fase 7; M7-26, M7-28; G6; ADR,
 * «Grupos que ningún golden ejercita, después de delegar»). Es la del lote (a) ({@link SeededDocumentsSnapshotTest}) con
 * el generador del (b).
 *
 * <p>{@code caracterizacion/lote_b_generados.tsv} es la salida del código <b>viejo</b>, antes de delegar el lote: los
 * 1000 documentos de la semilla {@link GeneradosLoteB#SEMILLA}, cada uno con la huella de su XML o con su error. Esta
 * prueba los vuelve a generar con {@link GeneradosLoteB} y compara cada línea entera (número, semilla, modo, base,
 * {@code iTiDE} y resultado). Así G6 sigue mirando los pares del (b) que los golden y las otras fotos casi no ven (los
 * de M7-27 y M7-28), contra el código viejo y no contra el nuevo consigo mismo.</p>
 *
 * <ul>
 * <li>Con la validación apagada, como el diferencial, y con el registro de la librería apagado mientras corre.</li>
 * <li>Cuenta, entre los documentos que arman su XML, cuántos traen escrito cada grupo de {@link #MINIMOS} y exige ese
 * mínimo: si la foto dejara de verlos, la vigilancia sería de nombre.</li>
 * <li>No se regenera en §7.2 (no lee {@code jbs.sifen.caracterizacion.fijar}). En §7.3 cambia como
 * {@code mutaciones.tsv}, con la diferencia justificada. Si una línea difiere, es un defecto del armado: no se
 * corrige la foto.</li>
 * </ul>
 */
public class SeededDocumentsSnapshotLotBTest {
    private static final String LIBRERIA = "org.javabeanstack.sifen";
    static final String FOTO = "caracterizacion/lote_b_generados.tsv";
    /**
     * Mínimo de documentos {@code OK} que traen escrito cada grupo: los tres de M7-28 y los nueve de M7-27. Son los
     * valores que da la foto (2026-11-26): como es determinista, el mínimo es lo medido; si §7.3 la regenera, se
     * vuelve a medir. Se volvieron a medir en §7.8 (tanda de defectos, 2026-12-06): los documentos con un dato
     * obligatorio sin cargar dejaron de armar su XML (salían con {@code null} o con 0).
     */
    static final Map<String, Integer> MINIMOS = new LinkedHashMap<>();

    static {
        MINIMOS.put("gCamNRE", 4); // §7.8: 18 antes de la tanda de defectos
        MINIMOS.put("gCamAE", 11); // §7.8: 30 antes de la tanda de defectos
        MINIMOS.put("gCompPub", 4); // §7.8: 28 antes de la tanda de defectos
        MINIMOS.put("gPagTarCD", 43); // §7.8: 150 antes de la tanda de defectos
        MINIMOS.put("gPagCheq", 32); // §7.8: 103 antes de la tanda de defectos
        MINIMOS.put("gCuotas", 27); // §7.8: 115 antes de la tanda de defectos
        MINIMOS.put("gGrupEner", 176); // §7.8: 383 antes de la tanda de defectos
        MINIMOS.put("gGrupSeg", 154); // §7.8: 373 antes de la tanda de defectos
        MINIMOS.put("gGrupPolSeg", 137); // §7.8: 330 antes de la tanda de defectos
        MINIMOS.put("gGrupSup", 175); // §7.8: 391 antes de la tanda de defectos
        MINIMOS.put("gGrupAdi", 164); // §7.8: 367 antes de la tanda de defectos
    }

    private static SifenConfig cfg;
    private static GenerationCtx ctx;

    @BeforeAll
    public static void configurar() {
        cfg = SoporteValidacion.configuracion(false);
        ctx = SoporteValidacion.contexto(cfg);
        Assertions.assertFalse(cfg.isPreValidationEnabled(), "con la validación apagada, como el diferencial");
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

    static List<String> foto() throws java.io.IOException {
        List<String> foto = new ArrayList<>();
        for (String linea : FixturesSifen.recurso(FOTO).split("\n")) {
            if (!linea.isEmpty() && !linea.startsWith("#")) {
                foto.add(linea);
            }
        }
        return foto;
    }

    @Test
    public void lotBGeneratedDocumentsMatchTheSnapshot() throws Exception {
        List<String> foto = foto();
        Assertions.assertEquals(GeneradosLoteB.MINIMO_GENERADOS, foto.size(), "documentos de la foto");
        List<SoporteValidacion.Fuente> bases = SoporteValidacion.fuentes();
        Map<String, Pattern> patrones = new LinkedHashMap<>();
        Map<String, Integer> con = new LinkedHashMap<>();
        for (String g : MINIMOS.keySet()) {
            patrones.put(g, Pattern.compile("<(\\w+:)?" + g + "[\\s>]"));
            con.put(g, 0);
        }
        List<String> diferencias = new ArrayList<>();
        int ok = 0;
        Map<String, String> volcado = new LinkedHashMap<>();
        for (int i = 0; i < foto.size(); i++) {
            GeneradosLoteB.Generado d = GeneradosLoteB.generar(i, bases);
            String resultado;
            String generado = null;
            try {
                String xml = d.de().generarXml(ctx, cfg);
                generado = xml;
                resultado = "OK " + Caracterizacion.sha256(xml);
                ok++;
                for (Map.Entry<String, Pattern> e : patrones.entrySet()) {
                    if (e.getValue().matcher(xml).find()) {
                        con.merge(e.getKey(), 1, Integer::sum);
                    }
                }
            } catch (Throwable t) {
                resultado = "ERROR " + Caracterizacion.error(t);
            }
            String linea = GeneradosLoteB.linea(d, resultado);
            volcado.put(linea, generado);
            if (!linea.equals(foto.get(i))) {
                diferencias.add("foto:   " + foto.get(i) + "\n    actual: " + linea);
            }
        }
        VolcadoGenerados.volcar(FOTO, volcado);
        System.out.println("SeededDocumentsSnapshotLotBTest " + FOTO + ": " + foto.size() + " documentos, " + ok
                + " con XML; de esos, con cada grupo: " + con + "; diferencias " + diferencias.size());
        Assertions.assertTrue(diferencias.isEmpty(), () -> diferencias.size() + " líneas distintas de la foto\n"
                + String.join("\n", diferencias.subList(0, Math.min(20, diferencias.size()))));
        for (Map.Entry<String, Integer> e : MINIMOS.entrySet()) {
            Assertions.assertTrue(con.get(e.getKey()) >= e.getValue(),
                    "documentos con " + e.getKey() + " escrito: " + con.get(e.getKey()) + " (mínimo " + e.getValue() + ")");
        }
    }

    /**
     * Control negativo: el primer documento de la foto que arma su XML con un pago de contado de importe conocido, con
     * ese importe cambiado después de generarlo, ya no da su línea. Sin esto, una foto que comparara algo constante
     * pasaría siempre.
     */
    @Test
    public void theSnapshotSeesAChangedDocument() throws Exception {
        List<SoporteValidacion.Fuente> bases = SoporteValidacion.fuentes();
        Pattern pago = Pattern.compile("<(\\w+:)?gPaConEIni[\\s>]");
        int vistos = 0;
        for (String linea : foto()) {
            if (!linea.contains("\tOK ")) {
                continue;
            }
            int i = Integer.parseInt(linea.substring(0, linea.indexOf('\t')));
            GeneradosLoteB.Generado d = GeneradosLoteB.generar(i, bases);
            TgCamCond cond = d.de().getgDtipDE().getgCamCond();
            if (cond == null || cond.getgPaConEIniList() == null || cond.getgPaConEIniList().isEmpty()
                    || cond.getgPaConEIniList().get(0) == null || cond.getgPaConEIniList().get(0).getdMonTiPag() == null) {
                continue;
            }
            String xml = d.de().generarXml(ctx, cfg);
            if (!pago.matcher(xml).find()) {
                continue;
            }
            Assertions.assertEquals(linea, GeneradosLoteB.linea(d, "OK " + Caracterizacion.sha256(xml)),
                    "sin cambios da la línea de la foto");
            GeneradosLoteB.Generado otro = GeneradosLoteB.generar(i, bases);
            TgPaConEIni p = otro.de().getgDtipDE().getgCamCond().getgPaConEIniList().get(0);
            p.setdMonTiPag(p.getdMonTiPag().add(BigDecimal.ONE));
            String cambiado = GeneradosLoteB.linea(otro, "OK " + Caracterizacion.sha256(otro.de().generarXml(ctx, cfg)));
            Assertions.assertNotEquals(linea, cambiado, "un pago cambiado tiene que dar otra línea");
            vistos++;
            break;
        }
        Assertions.assertEquals(1, vistos, "hay un documento OK con un pago de contado en la foto");
    }
}
