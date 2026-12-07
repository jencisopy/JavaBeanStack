/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso
* Email: jorge.enciso.r@gmail.com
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
package org.javabeanstack.sifen.test.golden;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.javabeanstack.sifen.api.entrada.EntradaDE;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TgCamCarg;
import org.javabeanstack.sifen.core.fields.request.de.TgCamGen;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.types.TcUniMed;
import org.javabeanstack.sifen.test.casos.CasosEntrada;

/**
 * Los casos de verificación de la entrada neutra (plan JBSENT, §5.1, D24, D25; diseño {@code Jbs_sifen_entrada_neutra.md},
 * «Verificación»): los <b>28 golden</b> (DE-01, DE-05 a DE-14 y DE-16 a DE-32) y los <b>7 candidatos obligatorios</b>
 * (DE-34, DE-42, DE-43 y DE-57 a DE-60), armados por la entrada con los mismos datos que su caso {@code Tg*}.
 *
 * <p>Cada caso fija {@code codigoSeguridad}, {@code fechaEmision} y {@code fechaFirma} como el original y carga los
 * importes con el mismo texto, porque la escala cambia el XML. Los <i>builders</i> viven en {@link CasosEntrada}; acá
 * está el catálogo: el id, el archivo de referencia y, solo donde el diseño lo prevé, el <b>ajuste {@code Tg*}</b> que
 * se aplica sobre lo que devuelve {@code toDocument}, con su motivo:</p>
 * <ul>
 * <li><b>DE-23</b>: la remisión del golden no lleva la relevancia de la mercadería; el valor por omisión de D42 la pone,
 * así que el caso la vacía (diferencia admitida, D42).</li>
 * <li><b>DE-34</b>: {@code gCamGen}/{@code gCamCarg} están fuera del alcance (D3); se completan por {@code Tg*} (D24,
 * RF10), lo que prueba la mezcla.</li>
 * </ul>
 *
 * <p>DE-57 a DE-60 van sin ningún setter {@code Tg*}. Quedan fuera DE-02, DE-03 y DE-04 (relectura del XML de un ERP,
 * sin constructor por objeto) y DE-15 (compra pública).</p>
 */
public final class CasosDeEntradaNeutra {

    /** Los 28 golden del diseño, en orden. */
    public static final List<String> GOLDEN = List.of("DE-01", "DE-05", "DE-06", "DE-07", "DE-08", "DE-09", "DE-10", "DE-11",
            "DE-12", "DE-13", "DE-14", "DE-16", "DE-17", "DE-18", "DE-19", "DE-20", "DE-21", "DE-22", "DE-23", "DE-24", "DE-25",
            "DE-26", "DE-27", "DE-28", "DE-29", "DE-30", "DE-31", "DE-32");
    /** Los 7 candidatos obligatorios del diseño, en orden. */
    public static final List<String> CANDIDATOS = List.of("DE-34", "DE-42", "DE-43", "DE-57", "DE-58", "DE-59", "DE-60");

    private CasosDeEntradaNeutra() {
    }

    /**
     * Un caso de la entrada neutra.
     *
     * @param id identificador del caso ({@code DE-01}…).
     * @param referencia archivo de referencia, relativo a {@code golden/} ({@code DE-06.obj.xml},
     * {@code candidatos/DE-34.xml}).
     * @param entrada el <i>builder</i> de la entrada (nuevo en cada llamada).
     * @param ajusteTg el ajuste {@code Tg*} sobre lo que devuelve {@code toDocument}, o {@code null}.
     * @param motivoAjuste por qué hace falta el ajuste (vacío si no hay).
     */
    public record Caso(String id, String referencia, Supplier<EntradaDE.Builder> entrada, Consumer<DocumentoElectronico> ajusteTg,
                       String motivoAjuste) {

        /** @return {@code true} si la referencia es un candidato de {@code golden/candidatos/}. */
        public boolean esCandidato() {
            return referencia.startsWith("candidatos/");
        }

        /** @return {@code true} si el caso completa el documento por {@code Tg*}. */
        public boolean tieneAjusteTg() {
            return ajusteTg != null;
        }

        /**
         * Aplica el ajuste {@code Tg*}, si el caso tiene.
         *
         * @param de el documento que devolvió {@code toDocument}.
         * @return el mismo documento.
         */
        public DocumentoElectronico ajustar(DocumentoElectronico de) {
            if (ajusteTg != null) {
                ajusteTg.accept(de);
            }
            return de;
        }

        @Override
        public String toString() {
            return id;
        }
    }

    /**
     * El ajuste de DE-23: vacía la relevancia de la mercadería que puso el valor por omisión (D42).
     *
     * @param de el documento de la remisión.
     */
    public static void vaciarRelevancia(DocumentoElectronico de) {
        for (TgCamItem i : de.getgDtipDE().getgCamItemList()) {
            i.setcRelMerc(null);
            i.setdCanQuiMer(null);
            i.setdPorQuiMer(null);
        }
    }

    /**
     * El ajuste de DE-34: los campos de la carga ({@code gCamGen}/{@code gCamCarg}) de {@code CasosFase12.exportacionBienes()}.
     *
     * @param de el documento de la exportación.
     */
    public static void completarCarga(DocumentoElectronico de) {
        TgCamCarg carga = new TgCamCarg();
        carga.setcUniMedTotPes(TcUniMed.kg);
        carga.setdTotPesMerc(BigInteger.valueOf(25000));
        carga.setcUniMedTotVol(TcUniMed.M3);
        carga.setdTotVolMerc(BigInteger.valueOf(32));
        TgCamGen gen = new TgCamGen();
        gen.setgCamCarg(carga);
        de.setgCamGen(gen);
    }

    private static Caso caso(String id, Supplier<EntradaDE.Builder> entrada) {
        return new Caso(id, id + ".xml", entrada, null, "");
    }

    private static Caso porObjeto(String id, Supplier<EntradaDE.Builder> entrada) {
        // Mismo criterio que GoldenXmlTest.documentoPorObjeto: sin el redondeo, el golden es el del armado por objeto.
        return new Caso(id, id + ".obj.xml", entrada, null, "");
    }

    private static Caso candidato(String id, Supplier<EntradaDE.Builder> entrada) {
        return new Caso(id, "candidatos/" + id + ".xml", entrada, null, "");
    }

    /**
     * Los 28 golden.
     *
     * @return lista inmutable, en el orden de {@link #GOLDEN}.
     */
    public static List<Caso> golden() {
        List<Caso> l = new ArrayList<>();
        l.add(caso("DE-01", CasosEntrada::de01));
        l.add(caso("DE-05", CasosEntrada::de05));
        l.add(porObjeto("DE-06", CasosEntrada::de06));
        l.add(caso("DE-07", CasosEntrada::de07));
        l.add(caso("DE-08", CasosEntrada::de08));
        l.add(caso("DE-09", CasosEntrada::de09));
        l.add(caso("DE-10", CasosEntrada::de10));
        l.add(caso("DE-11", CasosEntrada::de11));
        l.add(caso("DE-12", CasosEntrada::de12));
        l.add(caso("DE-13", CasosEntrada::de13));
        l.add(caso("DE-14", CasosEntrada::de14));
        l.add(caso("DE-16", CasosEntrada::de16));
        l.add(caso("DE-17", CasosEntrada::de17));
        l.add(caso("DE-18", CasosEntrada::de18));
        l.add(caso("DE-19", CasosEntrada::de19));
        l.add(caso("DE-20", CasosEntrada::de20));
        l.add(caso("DE-21", CasosEntrada::de21));
        l.add(caso("DE-22", CasosEntrada::de22));
        l.add(new Caso("DE-23", "DE-23.xml", CasosEntrada::de23, CasosDeEntradaNeutra::vaciarRelevancia,
                "La remisión del golden no lleva la relevancia de la mercadería (no valida, E715); el valor por omisión de "
                + "D42 la pone y el caso la vacía por Tg*"));
        l.add(caso("DE-24", CasosEntrada::de24));
        l.add(caso("DE-25", () -> CasosEntrada.inmobiliariaPyg(true)));
        l.add(porObjeto("DE-26", () -> CasosEntrada.inmobiliariaPyg(false)));
        l.add(caso("DE-27", () -> CasosEntrada.inmobiliariaUsd(true, "100.00")));
        l.add(porObjeto("DE-28", () -> CasosEntrada.inmobiliariaUsd(false, "100.00")));
        l.add(caso("DE-29", () -> CasosEntrada.inmobiliariaUsd(true, "100.16")));
        l.add(caso("DE-30", CasosEntrada::de30));
        l.add(caso("DE-31", CasosEntrada::de31));
        l.add(caso("DE-32", CasosEntrada::de32));
        return Collections.unmodifiableList(l);
    }

    /**
     * Los 7 candidatos obligatorios.
     *
     * @return lista inmutable, en el orden de {@link #CANDIDATOS}.
     */
    public static List<Caso> candidatos() {
        List<Caso> l = new ArrayList<>();
        l.add(new Caso("DE-34", "candidatos/DE-34.xml", CasosEntrada::de34, CasosDeEntradaNeutra::completarCarga,
                "gCamGen/gCamCarg están fuera del alcance de la entrada (D3); se completan por Tg* (D24, RF10)"));
        l.add(candidato("DE-42", CasosEntrada::de42));
        l.add(candidato("DE-43", CasosEntrada::de43));
        l.add(candidato("DE-57", CasosEntrada::de57));
        l.add(candidato("DE-58", CasosEntrada::de58));
        l.add(candidato("DE-59", CasosEntrada::de59));
        l.add(candidato("DE-60", CasosEntrada::de60));
        return Collections.unmodifiableList(l);
    }

    /**
     * Los 35 casos: los golden y después los candidatos.
     *
     * @return lista inmutable.
     */
    public static List<Caso> todos() {
        List<Caso> l = new ArrayList<>(golden());
        l.addAll(candidatos());
        return Collections.unmodifiableList(l);
    }
}
