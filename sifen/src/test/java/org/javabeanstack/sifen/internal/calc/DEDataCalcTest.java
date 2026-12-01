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
import java.util.function.Consumer;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgValorItem;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TdCondTiCam;
import org.javabeanstack.sifen.core.validation.support.DEData;
import org.javabeanstack.sifen.internal.calc.PreviousCode.Outcome;
import org.javabeanstack.sifen.test.casos.FixturesSifen;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * {@code DEData} con la aritmética de {@code calc} (plan JBSSIF, §7.2.2, encargo 8; I7-02): {@code itemTotal},
 * {@code operationTotal} y {@code totalInGuaranies} dan lo mismo que la fórmula anterior al cambio, escrita aparte en
 * {@link PreviousCode} desde el lado {@code -} del parche. Se compara el valor con {@code equals} (mira la escala) o
 * el tipo de la excepción.
 *
 * <p>No prueba que {@code DEData} y {@code TgTotSub} calculen el mismo total: no lo hacen y no lo hacían (I7-28).</p>
 */
public class DEDataCalcTest {

    /** Variantes que tocan las guardas de nulos y las ramas de moneda y tipo de cambio. */
    static Map<String, Consumer<DocumentoElectronico>> variants() {
        Map<String, Consumer<DocumentoElectronico>> m = new LinkedHashMap<>();
        m.put("", de -> { });
        m.put("+autofactura", de -> de.getgTimb().setiTiDE(TTiDE.AUTOFACTURA_ELECTRONICA));
        m.put("+USD global", de -> moneda(de, CMondT.USD, TdCondTiCam.GLOBAL, new BigDecimal("7300.5")));
        m.put("+USD global sin cambio", de -> moneda(de, CMondT.USD, TdCondTiCam.GLOBAL, null));
        m.put("+USD por ítem", de -> {
            moneda(de, CMondT.USD, TdCondTiCam.POR_ITEM, null);
            for (TgCamItem i : DEData.items(de)) {
                if (i.getgValorItem() != null) {
                    i.getgValorItem().setdTiCamIt(new BigDecimal("7299.25"));
                }
            }
        });
        m.put("+USD por ítem sin cambio", de -> moneda(de, CMondT.USD, TdCondTiCam.POR_ITEM, null));
        m.put("+USD sin condición", de -> moneda(de, CMondT.USD, null, null));
        m.put("+moneda nula", de -> moneda(de, null, TdCondTiCam.GLOBAL, BigDecimal.TEN));
        m.put("+comisión", de -> de.getgTotSub().setdComi(new BigDecimal("110000.5")));
        m.put("+comisión nula", de -> de.getgTotSub().setdComi(null));
        m.put("+sin gTotSub", de -> de.setgTotSub(null));
        m.put("+descuentos nulos", de -> {
            for (TgCamItem i : DEData.items(de)) {
                if (i.getgValorItem() != null && i.getgValorItem().getgValorRestaItem() != null) {
                    i.getgValorItem().getgValorRestaItem().setdDescItem(null);
                    i.getgValorItem().getgValorRestaItem().setdDescGloItem(new BigDecimal("1.5"));
                    i.getgValorItem().getgValorRestaItem().setdAntPreUniIt(null);
                    i.getgValorItem().getgValorRestaItem().setdAntGloPreUniIt(new BigDecimal("0.25"));
                }
            }
        });
        m.put("+sin gValorRestaItem", de -> {
            for (TgCamItem i : DEData.items(de)) {
                if (i.getgValorItem() != null) {
                    i.getgValorItem().setgValorRestaItem(null);
                }
            }
        });
        m.put("+ítem sin precio", de -> DEData.items(de).get(0).getgValorItem().setdPUniProSer(null));
        m.put("+ítem sin cantidad", de -> DEData.items(de).get(0).setdCantProSer(null));
        m.put("+ítem sin gValorItem", de -> DEData.items(de).get(0).setgValorItem(null));
        m.put("+ítem nulo", de -> DEData.items(de).add(null));
        m.put("+sin ítems", de -> de.getgDtipDE().setgCamItemList(null));
        m.put("+sin gOpeCom", de -> de.getgDatGralOpe().setgOpeCom(null));
        return m;
    }

    private static void moneda(DocumentoElectronico de, CMondT m, TdCondTiCam c, BigDecimal cambio) {
        if (de.getgDatGralOpe().getgOpeCom() != null) {
            de.getgDatGralOpe().getgOpeCom().setcMoneOpe(m);
            de.getgDatGralOpe().getgOpeCom().setdCondTiCam(c);
            de.getgDatGralOpe().getgOpeCom().setdTiCam(cambio);
        }
    }

    @Test
    public void formulasMatchThePreviousCodeInEverySourceAndVariant() throws Exception {
        SifenConfig cfg = FixturesSifen.configuracion();
        List<String> fallas = new ArrayList<>();
        Map<String, Integer> salidas = new java.util.TreeMap<>();
        int compared = 0;
        for (CalcFixtures.Source s : CalcFixtures.sources()) {
            for (Map.Entry<String, Consumer<DocumentoElectronico>> v : variants().entrySet()) {
                for (boolean generado : new boolean[] {false, true}) {
                    DocumentoElectronico de = s.create().get();
                    if (generado) {
                        // después de generar, con los calculados ya en el modelo (lo que ve la validación de sign)
                        try {
                            de.generarXml(FixturesSifen.contexto(cfg), cfg);
                        } catch (Exception e) {
                            fallas.add(s.key() + ": no genera");
                            continue;
                        }
                    }
                    try {
                        v.getValue().accept(de);
                    } catch (RuntimeException e) {
                        salidas.merge("variante no aplica", 1, Integer::sum);
                        continue;
                    }
                    String clave = s.key() + v.getKey() + (generado ? " (generado)" : "");
                    compare(fallas, clave + " itemTotal", PreviousCode.perItemOrError(de, PreviousCode::itemTotal),
                            PreviousCode.perItemOrError(de, DEData::itemTotal));
                    Outcome po = Outcome.of(() -> PreviousCode.operationTotal(de));
                    Outcome no = Outcome.of(() -> DEData.operationTotal(de));
                    compare(fallas, clave + " operationTotal", po, no);
                    Outcome pg = Outcome.of(() -> PreviousCode.totalInGuaranies(de));
                    Outcome ng = Outcome.of(() -> DEData.totalInGuaranies(de));
                    compare(fallas, clave + " totalInGuaranies", pg, ng);
                    salidas.merge("operationTotal " + (no.ok() ? (no.value() == null ? "null" : "valor") : "excepción"), 1, Integer::sum);
                    salidas.merge("totalInGuaranies " + (ng.ok() ? (ng.value() == null ? "null" : "valor") : "excepción"), 1, Integer::sum);
                    compared++;
                }
            }
        }
        System.out.println("DEDataCalcTest: " + compared + " DE comparados con la fórmula anterior; " + salidas);
        Assertions.assertTrue(fallas.isEmpty(), fallas.size() + " diferencias:\n" + String.join("\n", fallas));
        Assertions.assertTrue(compared > 136 * variants().size(), "compared " + compared);
        for (String r : List.of("operationTotal valor", "operationTotal null", "totalInGuaranies valor", "totalInGuaranies null")) {
            Assertions.assertTrue(salidas.getOrDefault(r, 0) > 0, "ninguna variante da «" + r + "»: " + salidas);
        }
    }

    private static void compare(List<String> fallas, String donde, Object previous, Object now) {
        if (!previous.equals(now)) {
            fallas.add(donde + ": antes " + previous + ", ahora " + now);
        }
    }

    /** Casos sueltos: el ítem nulo, sin {@code gValorItem}, sin precio o sin cantidad dan {@code null}, como antes. */
    @Test
    public void itemTotalNullGuardsAreKept() {
        DocumentoElectronico de = CalcFixtures.sources().get(0).create().get();
        Assertions.assertNull(DEData.itemTotal(de, null));
        Assertions.assertNull(DEData.itemTotal(de, new TgCamItem()));
        TgCamItem sinPrecio = new TgCamItem();
        sinPrecio.setgValorItem(new TgValorItem());
        sinPrecio.setdCantProSer(BigDecimal.ONE);
        Assertions.assertNull(DEData.itemTotal(de, sinPrecio));
        TgCamItem item = CalcFixtures.item(new BigDecimal("12.345"), new BigDecimal("2.5"), null, BigDecimal.TEN, null,
                null, null, null, null, null);
        Assertions.assertEquals(PreviousCode.itemTotal(de, item), DEData.itemTotal(de, item));
        Assertions.assertEquals(new BigDecimal("5.8625"), DEData.itemTotal(de, item));
        item.getgValorItem().setgValorRestaItem(null);
        Assertions.assertEquals(new BigDecimal("30.8625"), DEData.itemTotal(de, item));
        Assertions.assertEquals(PreviousCode.itemTotal(de, item), DEData.itemTotal(de, item));
    }
}
