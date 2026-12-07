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
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgValorItem;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.test.caracterizacion.Caracterizacion;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Foto de los documentos generados del diferencial del lote (c) de §7.2.3 (plan JBSSIF, Fase 7; M7-26, M7-30; G6; ADR,
 * «Grupos que ningún golden ejercita, después de delegar»). Es la de los lotes (a) y (b)
 * ({@link SeededDocumentsSnapshotTest}, {@link SeededDocumentsSnapshotLotBTest}) con el generador del (c).
 *
 * <p>{@code caracterizacion/lote_c_generados.tsv} es la salida del código <b>viejo</b>, antes de delegar el lote: los
 * 1000 documentos de la semilla {@link GeneradosLoteC#SEMILLA}, cada uno con la huella de su XML o con su error. Esta
 * prueba los vuelve a generar con {@link GeneradosLoteC} y compara cada línea entera (número, semilla, modo, base,
 * {@code iTiDE} y resultado). Así G6 sigue mirando los grupos del ítem que los golden casi no ven (M7-30), contra el
 * código viejo y no contra el nuevo consigo mismo.</p>
 *
 * <ul>
 * <li>Con la validación apagada, como el diferencial, y con el registro de la librería apagado mientras corre.</li>
 * <li>Cuenta, entre los documentos que arman su XML, cuántos traen escrito cada elemento de {@link #MINIMOS} y exige
 * ese mínimo: si la foto dejara de verlos, la vigilancia sería de nombre.</li>
 * <li>No se regenera en §7.2 (no lee {@code jbs.sifen.caracterizacion.fijar}). En §7.3 cambia como
 * {@code mutaciones.tsv}, con la diferencia justificada. Si una línea difiere, es un defecto del armado: no se
 * corrige la foto.</li>
 * </ul>
 */
public class SeededDocumentsSnapshotLotCTest {
    private static final String LIBRERIA = "org.javabeanstack.sifen";
    static final String FOTO = "caracterizacion/lote_c_generados.tsv";
    /**
     * Mínimo de documentos {@code OK} que traen escrito cada elemento: los grupos del lote (c) y {@code dTotOpeGs}, que
     * M7-30 marca porque sale poco. Son los valores medidos sobre la foto al guardarla (2026-11-26, {@code lote_c.md}):
     * como es determinista, el mínimo es lo medido; si §7.3 la regenera, se vuelve a medir. Se volvieron a medir en
     * §7.8 (tanda de defectos, 2026-12-06): los documentos con un dato obligatorio sin cargar dejaron de armar su XML.
     */
    static final Map<String, Integer> MINIMOS = new LinkedHashMap<>();

    static {
        MINIMOS.put("gCamItem", 209); // §7.8: 328 antes de la tanda de defectos
        MINIMOS.put("gValorItem", 203); // §7.8: 315 antes de la tanda de defectos
        MINIMOS.put("gValorRestaItem", 203); // §7.8: 315 antes de la tanda de defectos
        MINIMOS.put("dPorcDesIt", 201); // §7.8: 315 antes de la tanda de defectos
        MINIMOS.put("gCamIVA", 199); // §7.8: 308 antes de la tanda de defectos
        MINIMOS.put("gRasMerc", 126); // §7.8: 202 antes de la tanda de defectos
        MINIMOS.put("gVehNuevo", 113); // §7.8: 169 antes de la tanda de defectos
        MINIMOS.put("dTotOpeGs", 7);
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
    public void lotCGeneratedDocumentsMatchTheSnapshot() throws Exception {
        List<String> foto = foto();
        Assertions.assertEquals(GeneradosLoteC.MINIMO_GENERADOS, foto.size(), "documentos de la foto");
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
            GeneradosLoteC.Generado d = GeneradosLoteC.generar(i, bases);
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
            String linea = GeneradosLoteC.linea(d, resultado);
            volcado.put(linea, generado);
            if (!linea.equals(foto.get(i))) {
                diferencias.add("foto:   " + foto.get(i) + "\n    actual: " + linea);
            }
        }
        VolcadoGenerados.volcar(FOTO, volcado);
        System.out.println("SeededDocumentsSnapshotLotCTest " + FOTO + ": " + foto.size() + " documentos, " + ok
                + " con XML; de esos, con cada elemento: " + con + "; diferencias " + diferencias.size());
        Assertions.assertTrue(diferencias.isEmpty(), () -> diferencias.size() + " líneas distintas de la foto\n"
                + String.join("\n", diferencias.subList(0, Math.min(20, diferencias.size()))));
        for (Map.Entry<String, Integer> e : MINIMOS.entrySet()) {
            Assertions.assertTrue(con.get(e.getKey()) >= e.getValue(),
                    "documentos con " + e.getKey() + " escrito: " + con.get(e.getKey()) + " (mínimo " + e.getValue() + ")");
        }
    }

    /**
     * Control negativo: el primer documento de la foto que arma su XML con un ítem de precio unitario conocido, con ese
     * precio cambiado después de generarlo, ya no da su línea. Sin esto, una foto que comparara algo constante pasaría
     * siempre.
     */
    @Test
    public void theSnapshotSeesAChangedDocument() throws Exception {
        List<SoporteValidacion.Fuente> bases = SoporteValidacion.fuentes();
        Pattern valor = Pattern.compile("<(\\w+:)?gValorItem[\\s>]");
        int vistos = 0;
        for (String linea : foto()) {
            if (!linea.contains("\tOK ")) {
                continue;
            }
            int i = Integer.parseInt(linea.substring(0, linea.indexOf('\t')));
            GeneradosLoteC.Generado d = GeneradosLoteC.generar(i, bases);
            TgValorItem v = primerValor(d);
            if (v == null || v.getdPUniProSer() == null) {
                continue;
            }
            String xml = d.de().generarXml(ctx, cfg);
            if (!valor.matcher(xml).find()) {
                continue;
            }
            Assertions.assertEquals(linea, GeneradosLoteC.linea(d, "OK " + Caracterizacion.sha256(xml)),
                    "sin cambios da la línea de la foto");
            GeneradosLoteC.Generado otro = GeneradosLoteC.generar(i, bases);
            TgValorItem w = primerValor(otro);
            w.setdPUniProSer(w.getdPUniProSer().add(BigDecimal.ONE));
            String cambiado;
            try {
                cambiado = GeneradosLoteC.linea(otro, "OK " + Caracterizacion.sha256(otro.de().generarXml(ctx, cfg)));
            } catch (Throwable t) {
                cambiado = GeneradosLoteC.linea(otro, "ERROR " + Caracterizacion.error(t));
            }
            Assertions.assertNotEquals(linea, cambiado, "un precio cambiado tiene que dar otra línea");
            vistos++;
            break;
        }
        Assertions.assertEquals(1, vistos, "hay un documento OK con un precio unitario en la foto");
    }

    private static TgValorItem primerValor(GeneradosLoteC.Generado d) {
        if (d.de().getgDtipDE() == null || d.de().getgDtipDE().getgCamItemList() == null) {
            return null;
        }
        for (TgCamItem it : d.de().getgDtipDE().getgCamItemList()) {
            if (it != null && it.getgValorItem() != null) {
                return it.getgValorItem();
            }
        }
        return null;
    }
}
