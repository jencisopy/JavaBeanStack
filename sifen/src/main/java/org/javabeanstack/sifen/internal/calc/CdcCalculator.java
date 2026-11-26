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

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.de.TdDatGralOpe;
import org.javabeanstack.sifen.core.fields.request.de.TgEmis;
import org.javabeanstack.sifen.core.fields.request.de.TgOpeDE;
import org.javabeanstack.sifen.core.fields.request.de.TgTimb;
import org.javabeanstack.sifen.internal.util.SifenUtil;

/**
 * CDC del DE y dígito verificador módulo 11 (plan JBSSIF, §7.2.2): el cálculo que estaba en
 * {@code DocumentoElectronico.calcularCDC}, sin cambios. El dígito verificador vive en
 * {@code SifenUtil.generateDv}, que es el sexto método transversal (Q57 (3), I7-26): {@link #dv} lo llama.
 */
public final class CdcCalculator {

    private CdcCalculator() {
    }

    /**
     * CDC calculado.
     *
     * @param id el CDC completo (los 43 dígitos y el dígito verificador).
     * @param dv el dígito verificador ({@code dDVId}).
     */
    public record Cdc(String id, String dv) {
    }

    /**
     * Calcula el CDC del DE sin modificarlo: tipo de DE, RUC y DV del emisor, establecimiento, punto de expedición,
     * número, tipo de contribuyente, fecha de emisión, tipo de emisión y código de seguridad, más el dígito
     * verificador.
     *
     * @param de documento electrónico; solo se lee.
     * @return el CDC y su dígito verificador.
     * @throws SifenException {@code JBS-ENT-07} si falta un dato del CDC (I3-49), con los nombres de los que faltan.
     * @throws NumberFormatException si un dato no es numérico y el dígito verificador no se puede calcular, como hoy.
     */
    public static Cdc compute(DocumentoElectronico de) throws SifenException {
        // I3-49 (§3.8 ciclo 2): un dato faltante es del documento (JBS-ENT-07, DE_CONTENT, legado i402),
        // no un error interno; se nombran los que faltan. La línea base concatenaba «null» en el CDC en los
        // de texto y el cálculo del DV lanzaba NumberFormatException (I3-62); en los demás daba i402.
        List<String> faltan = missing(de);
        if (!faltan.isEmpty()) {
            throw SifenException.of(ErrorCode.JBS_ENT_07, "faltan para el CDC: " + faltan, null, String.join(", ", faltan));
        }
        // Se intenta la generación del CDC
        String CDC;
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyyMMdd");
            CDC = SifenUtil.leftPad(String.valueOf(de.getgTimb().getiTiDE().getVal()), '0', 2) +
                    SifenUtil.leftPad(de.getgDatGralOpe().getgEmis().getdRucEm(), '0', 8) +
                    de.getgDatGralOpe().getgEmis().getdDVEmi() +
                    de.getgTimb().getdEst() +
                    de.getgTimb().getdPunExp() +
                    de.getgTimb().getdNumDoc() +
                    de.getgDatGralOpe().getgEmis().getiTipCont().getVal() +
                    de.getgDatGralOpe().getdFeEmiDE().format(formatter) +
                    de.getgOpeDE().getiTipEmi().getVal() +
                    de.getgOpeDE().getdCodSeg();
        } catch (Exception e) {
            // no debería ocurrir: missing ya revisó cada dato
            throw SifenException.of(ErrorCode.JBS_ENT_07, "Se produjo un error al generar el CDC: " + e.getClass().getName(),
                    null, "un dato del CDC no se pudo leer");
        }

        String dv = dv(CDC);
        return new Cdc(CDC + dv, dv);
    }

    /** Datos del CDC que faltan, con su nombre del MT, en el orden en que forman el CDC (I3-49). */
    private static List<String> missing(DocumentoElectronico de) {
        List<String> f = new ArrayList<>();
        TgTimb t = de.getgTimb();
        TdDatGralOpe g = de.getgDatGralOpe();
        TgEmis em = g == null ? null : g.getgEmis();
        TgOpeDE o = de.getgOpeDE();
        if (t == null || t.getiTiDE() == null) f.add("iTiDE (tipo de documento)");
        if (em == null || em.getdRucEm() == null) f.add("dRucEm (RUC del emisor)");
        if (em == null || em.getdDVEmi() == null) f.add("dDVEmi (DV del emisor)");
        if (t == null || t.getdEst() == null) f.add("dEst (establecimiento)");
        if (t == null || t.getdPunExp() == null) f.add("dPunExp (punto de expedición)");
        if (t == null || t.getdNumDoc() == null) f.add("dNumDoc (número del documento)");
        if (em == null || em.getiTipCont() == null) f.add("iTipCont (tipo de contribuyente)");
        if (g == null || g.getdFeEmiDE() == null) f.add("dFeEmiDE (fecha de emisión)");
        if (o == null || o.getiTipEmi() == null) f.add("iTipEmi (tipo de emisión)");
        if (o == null || o.getdCodSeg() == null) f.add("dCodSeg (código de seguridad)");
        return f;
    }

    /**
     * Dígito verificador módulo 11: {@code SifenUtil.generateDv}, transversal desde Q57 (3).
     *
     * @param ruc el número, solo dígitos.
     * @return el dígito verificador, el de {@code SifenUtil.generateDv}.
     */
    public static String dv(String ruc) {
        return SifenUtil.generateDv(ruc);
    }
}
