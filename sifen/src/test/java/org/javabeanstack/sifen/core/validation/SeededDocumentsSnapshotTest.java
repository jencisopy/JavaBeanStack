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
import java.util.regex.Pattern;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.test.caracterizacion.Caracterizacion;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Foto de los documentos generados del diferencial del lote (a) de §7.2.3 (plan JBSSIF, Fase 7; M7-26; G6; ADR,
 * «Grupos que ningún golden ejercita, después de delegar»).
 *
 * <p>{@code caracterizacion/lote_a_generados.tsv} es la salida del código <b>viejo</b>, antes de delegar el lote: los
 * 1000 documentos de la semilla {@link GeneradosLoteA#SEMILLA}, cada uno con la huella de su XML o con su error. Esta
 * prueba los vuelve a generar con {@link GeneradosLoteA} y compara cada línea entera (número, semilla, modo, base,
 * {@code iTiDE} y resultado). Así G6 sigue mirando {@code gOblAfe} y {@code gRespDE}, que los golden y las otras fotos
 * casi no ven, contra el código viejo y no contra el nuevo consigo mismo.</p>
 *
 * <ul>
 * <li>Con la validación apagada, como el diferencial, y con el registro de la librería apagado mientras corre.</li>
 * <li>Cuenta, entre los documentos que arman su XML, cuántos traen escritos {@code gOblAfe} y {@code gRespDE}, y exige
 * un mínimo de cada uno: si la foto dejara de verlos, la vigilancia sería de nombre.</li>
 * <li>No se regenera en §7.2 (no lee {@code jbs.sifen.caracterizacion.fijar}). En §7.3 cambia como
 * {@code mutaciones.tsv}, con la diferencia justificada. Si una línea difiere, es un defecto del armado: no se
 * corrige la foto.</li>
 * </ul>
 */
public class SeededDocumentsSnapshotTest {
    private static final String LIBRERIA = "org.javabeanstack.sifen";
    static final String FOTO = "caracterizacion/lote_a_generados.tsv";
    /**
     * Mínimo de documentos {@code OK} con {@code gOblAfe} escrito. Es lo que da la foto (2026-11-26): de los 246 que
     * arman su XML, 196 traen {@code gOblAfe} y 232 {@code gRespDE}. Como la foto es determinista, el mínimo es el valor
     * medido; si §7.3 la regenera, se vuelve a medir. Se volvió a medir en §7.8 (tanda de defectos, 2026-12-06): 245
     * arman su XML, 196 con {@code gOblAfe} y 231 con {@code gRespDE}.
     */
    static final int MINIMO_CON_GOBLAFE = 196;
    /** Mínimo de documentos {@code OK} con {@code gRespDE} escrito (ver {@link #MINIMO_CON_GOBLAFE}). */
    static final int MINIMO_CON_GRESPDE = 231; // §7.8: 232 antes de la tanda de defectos
    private static final Pattern G_OBL_AFE = Pattern.compile("<(\\w+:)?gOblAfe[\\s>]");
    private static final Pattern G_RESP_DE = Pattern.compile("<(\\w+:)?gRespDE[\\s>]");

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

    @Test
    public void lotAGeneratedDocumentsMatchTheSnapshot() throws Exception {
        List<String> foto = new ArrayList<>();
        for (String linea : FixturesSifen.recurso(FOTO).split("\n")) {
            if (!linea.isEmpty() && !linea.startsWith("#")) {
                foto.add(linea);
            }
        }
        Assertions.assertEquals(GeneradosLoteA.MINIMO_GENERADOS, foto.size(), "documentos de la foto");
        List<SoporteValidacion.Fuente> bases = SoporteValidacion.fuentes();
        List<String> diferencias = new ArrayList<>();
        int ok = 0;
        int conOblAfe = 0;
        int conRespDE = 0;
        Map<String, String> volcado = new LinkedHashMap<>();
        for (int i = 0; i < foto.size(); i++) {
            GeneradosLoteA.Generado d = GeneradosLoteA.generar(i, bases);
            String resultado;
            String generado = null;
            try {
                String xml = d.de().generarXml(ctx, cfg);
                generado = xml;
                resultado = "OK " + Caracterizacion.sha256(xml);
                ok++;
                conOblAfe += G_OBL_AFE.matcher(xml).find() ? 1 : 0;
                conRespDE += G_RESP_DE.matcher(xml).find() ? 1 : 0;
            } catch (Throwable t) {
                resultado = "ERROR " + Caracterizacion.error(t);
            }
            String linea = GeneradosLoteA.linea(d, resultado);
            volcado.put(linea, generado);
            if (!linea.equals(foto.get(i))) {
                diferencias.add("foto:   " + foto.get(i) + "\n    actual: " + linea);
            }
        }
        VolcadoGenerados.volcar(FOTO, volcado);
        System.out.println("SeededDocumentsSnapshotTest " + FOTO + ": " + foto.size() + " documentos, " + ok
                + " con XML; de esos, con gOblAfe " + conOblAfe + " y con gRespDE " + conRespDE + "; diferencias "
                + diferencias.size());
        Assertions.assertTrue(diferencias.isEmpty(), () -> diferencias.size() + " líneas distintas de la foto\n"
                + String.join("\n", diferencias.subList(0, Math.min(20, diferencias.size()))));
        Assertions.assertTrue(conOblAfe >= MINIMO_CON_GOBLAFE, "documentos con gOblAfe escrito: " + conOblAfe);
        Assertions.assertTrue(conRespDE >= MINIMO_CON_GRESPDE, "documentos con gRespDE escrito: " + conRespDE);
    }

    /**
     * Control negativo: el primer documento de la foto que arma su XML, con un dato de {@code gRespDE} cambiado
     * después de generarlo, ya no da su línea. Sin esto, una foto que comparara algo constante pasaría siempre.
     */
    @Test
    public void theSnapshotSeesAChangedDocument() throws Exception {
        List<SoporteValidacion.Fuente> bases = SoporteValidacion.fuentes();
        String[] lineas = FixturesSifen.recurso(FOTO).split("\n");
        int vistos = 0;
        for (String linea : lineas) {
            if (linea.isEmpty() || linea.startsWith("#") || !linea.contains("\tOK ")) {
                continue;
            }
            int i = Integer.parseInt(linea.substring(0, linea.indexOf('\t')));
            GeneradosLoteA.Generado d = GeneradosLoteA.generar(i, bases);
            if (d.de().getgDatGralOpe() == null || d.de().getgDatGralOpe().getgEmis() == null
                    || d.de().getgDatGralOpe().getgEmis().getgRespDE() == null) {
                continue;
            }
            String igual = GeneradosLoteA.linea(d, "OK " + Caracterizacion.sha256(d.de().generarXml(ctx, cfg)));
            Assertions.assertEquals(linea, igual, "sin cambios da la línea de la foto");
            GeneradosLoteA.Generado otro = GeneradosLoteA.generar(i, bases);
            otro.de().getgDatGralOpe().getgEmis().getgRespDE().setdNomRespDE("otro nombre");
            String cambiado = GeneradosLoteA.linea(otro, "OK " + Caracterizacion.sha256(otro.de().generarXml(ctx, cfg)));
            Assertions.assertNotEquals(linea, cambiado, "un gRespDE cambiado tiene que dar otra línea");
            vistos++;
            break;
        }
        Assertions.assertEquals(1, vistos, "hay un documento OK con gRespDE en la foto");
    }
}
