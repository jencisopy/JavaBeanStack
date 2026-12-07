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
import org.javabeanstack.sifen.core.fields.request.de.TgOpeCom;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Foto de los documentos y eventos generados del diferencial del lote (d) de §7.2.3 (plan JBSSIF, Fase 7; M7-26,
 * M7-30, M7-31; G6; ADR, «Lote (d)» y «Qué vigila la escritura después de §7.2.3»). Es la de los lotes (a) a (c) con el
 * generador del (d), que alterna DE y eventos.
 *
 * <p>{@code caracterizacion/lote_d_generados.tsv} es la salida del código <b>viejo</b>, antes de delegar el lote: los
 * 2000 documentos de la semilla {@link GeneradosLoteD#SEMILLA}, cada uno con la huella de su XML o con su error. Para un
 * DE el XML es el de {@code generarXml}; para un evento, el mensaje de {@code ReqRecEventoDe}, firmado. Esta prueba los
 * vuelve a generar con {@link GeneradosLoteD} y compara cada línea entera.</p>
 *
 * <ul>
 * <li>Con la validación apagada y con el registro de la librería apagado mientras corre.</li>
 * <li>Exige los mínimos de {@link #MINIMOS}, las dos condiciones del ADR para esta foto: eventos que arman su XML por
 * cada uno de los ocho tipos, con dos cargados y con ninguno (M7-31), y DE que arman su XML con {@code dTotalGs} por
 * cada {@code dCondTiCam} que lo escribe, 1 y 2 (M7-30). Con {@code dCondTiCam} nulo, o con {@code dTiCam} nulo y
 * {@code dCondTiCam} 1, en moneda extranjera, el armado lanza siempre: la foto los guarda como error.</li>
 * <li>No se regenera en §7.2. Si una línea difiere, es un defecto del armado: no se corrige la foto.</li>
 * </ul>
 */
public class SeededDocumentsSnapshotLotDTest {
    private static final String LIBRERIA = "org.javabeanstack.sifen";
    static final String FOTO = "caracterizacion/lote_d_generados.tsv";
    /**
     * Mínimos, medidos sobre la foto al guardarla (2026-11-26, {@code lote_d.md}): como es determinista, lo medido. Se
     * volvieron a medir en §7.8 (tanda de defectos, 2026-12-06): los documentos y eventos con un dato obligatorio sin
     * cargar dejaron de armar su XML.
     */
    static final Map<String, Integer> MINIMOS = new LinkedHashMap<>();

    static {
        MINIMOS.put("evento que escribe Can", 116);
        MINIMOS.put("evento que escribe Inu", 81); // §7.8: 121 antes de la tanda de defectos
        MINIMOS.put("evento que escribe NotRec", 82); // §7.8: 91 antes de la tanda de defectos
        MINIMOS.put("evento que escribe Conf", 102);
        MINIMOS.put("evento que escribe Disconf", 107);
        MINIMOS.put("evento que escribe Descon", 92);
        MINIMOS.put("evento que escribe Tr", 90); // §7.8: 103 antes de la tanda de defectos
        MINIMOS.put("evento que escribe Nom", 57); // §7.8: 102 antes de la tanda de defectos
        MINIMOS.put("evento con dos cargados", 77); // §7.8: 84 antes de la tanda de defectos
        MINIMOS.put("evento sin ninguno cargado", 32);
        MINIMOS.put("DE con dTotalGs, dCondTiCam 1", 159); // §7.8: 163 antes de la tanda de defectos
        MINIMOS.put("DE con dTotalGs, dCondTiCam 2", 106); // §7.8: 107 antes de la tanda de defectos
        MINIMOS.put("DE con gTotSub", 471); // §7.8: 477 antes de la tanda de defectos
        MINIMOS.put("DE con gCamGen", 311); // §7.8: 315 antes de la tanda de defectos
        MINIMOS.put("DE con gCamCarg", 160); // §7.8: 164 antes de la tanda de defectos
        MINIMOS.put("DE con gCamDEAsoc", 309); // §7.8: 315 antes de la tanda de defectos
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

    static boolean tiene(String xml, String elemento) {
        return Pattern.compile("<(\\w+:)?" + elemento + "[\\s>/]").matcher(xml).find();
    }

    @Test
    public void lotDGeneratedDocumentsMatchTheSnapshot() throws Exception {
        List<String> foto = foto();
        Assertions.assertEquals(GeneradosLoteD.MINIMO_GENERADOS, foto.size(), "documentos de la foto");
        List<SoporteValidacion.Fuente> bases = SoporteValidacion.fuentes();
        List<SoporteValidacion.FuenteEvento> eventos = SoporteValidacion.fuentesEvento();
        Map<String, Integer> con = new LinkedHashMap<>();
        for (String k : MINIMOS.keySet()) {
            con.put(k, 0);
        }
        List<String> diferencias = new ArrayList<>();
        Map<String, String> volcado = new LinkedHashMap<>();
        for (int i = 0; i < foto.size(); i++) {
            GeneradosLoteD.Generado d = GeneradosLoteD.generar(i, bases, eventos);
            String clase = GeneradosLoteD.clase(d);
            TgOpeCom oc = d.esEvento() || d.de().getgDatGralOpe() == null ? null : d.de().getgDatGralOpe().getgOpeCom();
            String[] r = GeneradosLoteD.resultado(d, ctx, cfg);
            String linea = GeneradosLoteD.linea(d, r[0]);
            volcado.put(linea, r[1]);
            if (!linea.equals(foto.get(i))) {
                diferencias.add("foto:   " + foto.get(i) + "\n    actual: " + linea);
            }
            String xml = r[1];
            if (xml == null) {
                continue;
            }
            if (d.esEvento()) {
                String cargados = clase.substring(3);
                if (cargados.equals("ninguno")) {
                    con.merge("evento sin ninguno cargado", 1, Integer::sum);
                } else if (!cargados.equals("grupo-nulo")) {
                    String escrito = cargados.contains("+") ? cargados.substring(0, cargados.indexOf('+')) : cargados;
                    con.merge("evento que escribe " + escrito, 1, Integer::sum);
                    if (cargados.contains("+")) {
                        con.merge("evento con dos cargados", 1, Integer::sum);
                    }
                }
                continue;
            }
            for (String g : new String[]{"gTotSub", "gCamGen", "gCamCarg", "gCamDEAsoc"}) {
                if (tiene(xml, g)) {
                    con.merge("DE con " + g, 1, Integer::sum);
                }
            }
            if (oc != null && oc.getcMoneOpe() != null && oc.getcMoneOpe() != CMondT.PYG && oc.getdCondTiCam() != null
                    && tiene(xml, "dTotalGs")) {
                con.merge("DE con dTotalGs, dCondTiCam " + oc.getdCondTiCam().getVal(), 1, Integer::sum);
            }
        }
        VolcadoGenerados.volcar(FOTO, volcado);
        System.out.println("SeededDocumentsSnapshotLotDTest " + FOTO + ": " + foto.size() + " documentos; con XML, por clase: "
                + con + "; diferencias " + diferencias.size());
        Assertions.assertTrue(diferencias.isEmpty(), () -> diferencias.size() + " líneas distintas de la foto\n"
                + String.join("\n", diferencias.subList(0, Math.min(20, diferencias.size()))));
        for (Map.Entry<String, Integer> e : MINIMOS.entrySet()) {
            Assertions.assertTrue(con.get(e.getKey()) >= e.getValue(),
                    e.getKey() + ": " + con.get(e.getKey()) + " (mínimo " + e.getValue() + ")");
        }
    }

    /**
     * Control negativo: el primer evento de cancelación de la foto que arma su XML, con el motivo cambiado después de
     * generarlo, ya no da su línea (otra firma). Sin esto, una foto que comparara algo constante pasaría siempre.
     */
    @Test
    public void theSnapshotSeesAChangedDocument() throws Exception {
        List<SoporteValidacion.Fuente> bases = SoporteValidacion.fuentes();
        List<SoporteValidacion.FuenteEvento> eventos = SoporteValidacion.fuentesEvento();
        int vistos = 0;
        for (String linea : foto()) {
            if (!linea.contains("\tev=Can\t") || !linea.contains("\tOK ")) {
                continue;
            }
            int i = Integer.parseInt(linea.substring(0, linea.indexOf('\t')));
            GeneradosLoteD.Generado d = GeneradosLoteD.generar(i, bases, eventos);
            Assertions.assertEquals(linea, GeneradosLoteD.linea(d, GeneradosLoteD.resultado(d, ctx, cfg)[0]),
                    "sin cambios da la línea de la foto");
            GeneradosLoteD.Generado otro = GeneradosLoteD.generar(i, bases, eventos);
            otro.evento().getgGroupTiEvt().getrGeVeCan().setmOtEve("motivo cambiado para el control de la foto");
            Assertions.assertNotEquals(linea, GeneradosLoteD.linea(otro, GeneradosLoteD.resultado(otro, ctx, cfg)[0]),
                    "un motivo cambiado tiene que dar otra línea");
            vistos++;
            break;
        }
        Assertions.assertEquals(1, vistos, "hay un evento de cancelación OK en la foto");
    }
}
