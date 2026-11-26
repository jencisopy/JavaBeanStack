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

import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TgCamIVA;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgTotSub;
import org.javabeanstack.sifen.core.fields.request.de.TgValorItem;
import org.javabeanstack.sifen.core.fields.request.de.TgValorRestaItem;

/**
 * Los importes de un DE leídos <b>por los getters públicos</b> del modelo (plan JBSSIF, §7.2.2, encargo 7), en la
 * forma de {@link DEAmounts}: lo que {@link DECalculator#compute} tiene que dar después de {@code generarXml}. Los
 * totales se leen por reflexión, un getter {@code get<componente>} de {@code TgTotSub} por cada componente de
 * {@link DETotals}, para que no se pueda olvidar uno.
 */
public final class ModelAmounts {

    private ModelAmounts() {
    }

    /** Cantidad de totales de {@link DETotals}: los 24 de {@code gTotSub}. */
    public static final int TOTALS = DETotals.class.getRecordComponents().length;

    /**
     * Los importes que el modelo tiene ahora.
     *
     * @param de documento (después de {@code generarXml}).
     * @return los importes; {@code totals} nulo en la nota de remisión, que no tiene {@code gTotSub}.
     */
    public static DEAmounts of(DocumentoElectronico de) {
        List<ItemAmounts> items = new ArrayList<>();
        List<Optional<VatAmounts>> vat = new ArrayList<>();
        for (TgCamItem item : de.getgDtipDE().getgCamItemList()) {
            TgValorItem v = item.getgValorItem();
            TgValorRestaItem r = v == null ? null : v.getgValorRestaItem();
            items.add(new ItemAmounts(v == null ? null : v.getdTotBruOpeItem(), r == null ? null : r.getdPorcDesIt(),
                    r == null ? null : r.getdTotOpeItem(), r == null ? null : r.getdTotOpeGs()));
            TgCamIVA g = item.getgCamIVA();
            vat.add(g == null ? Optional.empty() : Optional.of(new VatAmounts(g.getdBasGravIVA(), g.getdLiqIVAItem(), g.getdBasExe())));
        }
        DETotals totals = de.getgTimb().getiTiDE().getVal() == 7 ? null : totals(de.getgTotSub());
        return new DEAmounts(items, vat, totals);
    }

    /** Los 24 totales de {@code gTotSub} por sus getters. */
    public static DETotals totals(TgTotSub t) {
        try {
            RecordComponent[] c = DETotals.class.getRecordComponents();
            Object[] valores = new Object[c.length];
            Class<?>[] tipos = new Class<?>[c.length];
            for (int i = 0; i < c.length; i++) {
                valores[i] = TgTotSub.class.getMethod("get" + c[i].getName()).invoke(t);
                tipos[i] = BigDecimal.class;
            }
            return DETotals.class.getDeclaredConstructor(tipos).newInstance(valores);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Las diferencias entre dos juegos de importes, campo por campo y con {@code equals} (mira la escala); vacío si
     * son iguales. Los importes son de los casos de prueba (ficticios).
     */
    public static List<String> differences(DEAmounts expected, DEAmounts actual) {
        List<String> d = new ArrayList<>();
        if (expected.items().size() != actual.items().size()) {
            d.add("ítems: " + expected.items().size() + " ≠ " + actual.items().size());
            return d;
        }
        for (int i = 0; i < expected.items().size(); i++) {
            compare(d, "item[" + i + "].", expected.items().get(i), actual.items().get(i));
            Optional<VatAmounts> ev = expected.vat().get(i);
            Optional<VatAmounts> av = actual.vat().get(i);
            if (ev.isPresent() != av.isPresent()) {
                d.add("vat[" + i + "]: " + ev + " ≠ " + av);
            } else if (ev.isPresent()) {
                compare(d, "vat[" + i + "].", ev.get(), av.get());
            }
        }
        if ((expected.totals() == null) != (actual.totals() == null)) {
            d.add("totals: " + expected.totals() + " ≠ " + actual.totals());
        } else if (expected.totals() != null) {
            compare(d, "totals.", expected.totals(), actual.totals());
        }
        return d;
    }

    private static void compare(List<String> d, String prefijo, Record e, Record a) {
        try {
            for (RecordComponent c : e.getClass().getRecordComponents()) {
                Object x = c.getAccessor().invoke(e);
                Object y = c.getAccessor().invoke(a);
                if (!java.util.Objects.equals(x, y)) {
                    d.add(prefijo + c.getName() + ": " + x + " ≠ " + y);
                }
            }
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
