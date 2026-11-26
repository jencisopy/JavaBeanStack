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
import java.util.List;
import java.util.Optional;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TgCamIVA;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgOpeCom;
import org.javabeanstack.sifen.core.fields.request.de.TgTotSub;
import org.javabeanstack.sifen.core.fields.request.de.TgValorItem;
import org.javabeanstack.sifen.core.fields.request.de.TgValorRestaItem;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TdCondTiCam;

/**
 * Importes de un DE completo (plan JBSSIF, §7.2.2; ADR, «Cálculo»): los de cada ítem, su IVA y los totales, sin
 * modificar el documento ni escribir XML.
 *
 * <p>Reproduce lo que el armado deja en el modelo, con sus mismas guardas: los importes del ítem se calculan fuera
 * de la nota de remisión ({@code iTiDE} 7); el IVA del ítem, con {@code iTImp} 1, 3, 4 o 5 y fuera de la
 * autofactura y de la remisión; los totales, fuera de la remisión, con la comisión nula tomada como 0, como hace
 * {@code TgTotSub}. Lo que el armado no recalcula vale lo que tiene el modelo.</p>
 *
 * <p><b>En §7.2.2 el armado no lo usa</b>: los {@code setupSOAPElements} piden cada importe a
 * {@link ItemCalculator}, {@link VatCalculator} y {@link TotalsCalculator} en el mismo punto en que lo calculaban,
 * para que un documento inválido lance lo mismo y en el mismo momento. Calcular todo al principio cambiaría el
 * error que se ve con la validación previa apagada. Lo usa el pipeline de §7.2.6.</p>
 */
public final class DECalculator {

    private DECalculator() {
    }

    /**
     * Calcula los importes del DE.
     *
     * @param de documento electrónico; no se modifica.
     * @return los importes.
     * @throws NullPointerException     con un dato que el armado necesita y falta, como el armado.
     * @throws ArithmeticException      en los mismos casos que el armado.
     */
    public static DEAmounts compute(DocumentoElectronico de) {
        TTiDE iTiDE = de.getgTimb().getiTiDE();
        TgOpeCom gOpeCom = de.getgDatGralOpe().getgOpeCom();
        TdCondTiCam dCondTiCam = null;
        TTImp iTImp = null;
        CMondT cMoneOpe = null;
        if (gOpeCom != null) {
            dCondTiCam = gOpeCom.getdCondTiCam();
            iTImp = gOpeCom.getiTImp();
            cMoneOpe = gOpeCom.getcMoneOpe();
        }

        List<ItemAmounts> items = new ArrayList<>();
        List<Optional<VatAmounts>> vat = new ArrayList<>();
        List<TotalsCalculator.Line> lines = new ArrayList<>();
        for (TgCamItem item : de.getgDtipDE().getgCamItemList()) {
            ItemAmounts a = iTiDE.getVal() != 7
                    ? ItemCalculator.compute(item, iTiDE, dCondTiCam, iTImp, cMoneOpe)
                    : fromModel(item);
            VatAmounts v;
            if (iTImp != null && (iTImp.getVal() == 1 || iTImp.getVal() == 3 || iTImp.getVal() == 4 || iTImp.getVal() == 5)
                    && iTiDE.getVal() != 4 && iTiDE.getVal() != 7) {
                TgCamIVA g = item.getgCamIVA();
                v = VatCalculator.compute(g.getiAfecIVA(), g.getdPropIVA(), g.getdTasaIVA(), a.dTotOpeItem());
            } else {
                v = fromModel(item.getgCamIVA());
            }
            items.add(a);
            vat.add(Optional.ofNullable(v));
            if (iTiDE.getVal() != 7) {
                lines.add(TotalsCalculator.Line.of(item, a, v));
            }
        }

        DETotals totals = null;
        if (iTiDE.getVal() != 7) {
            TgTotSub gTotSub = de.getgTotSub();
            // como TgTotSub.resetValues: la comisión nula se toma como 0
            BigDecimal dComi = gTotSub.getdComi() == null ? BigDecimal.ZERO : gTotSub.getdComi();
            totals = TotalsCalculator.compute(iTiDE, gOpeCom.getiTImp(), gOpeCom.getcMoneOpe(),
                    gOpeCom.getdCondTiCam(), gOpeCom.getdTiCam(), gTotSub.getRedondeo(), dComi, lines, l -> l);
        }
        return new DEAmounts(items, vat, totals);
    }

    /** Importes del ítem tal como están en el modelo (la remisión no los recalcula). */
    private static ItemAmounts fromModel(TgCamItem item) {
        TgValorItem v = item.getgValorItem();
        TgValorRestaItem r = v == null ? null : v.getgValorRestaItem();
        return new ItemAmounts(v == null ? null : v.getdTotBruOpeItem(),
                r == null ? null : r.getdPorcDesIt(),
                r == null ? null : r.getdTotOpeItem(),
                r == null ? null : r.getdTotOpeGs());
    }

    /** IVA del ítem tal como está en el modelo, o {@code null} sin {@code gCamIVA}. */
    private static VatAmounts fromModel(TgCamIVA g) {
        return g == null ? null : new VatAmounts(g.getdBasGravIVA(), g.getdLiqIVAItem(), g.getdBasExe());
    }
}
