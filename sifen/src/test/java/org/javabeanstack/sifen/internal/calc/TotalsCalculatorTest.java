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
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgValorRestaItem;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TdCondTiCam;
import org.javabeanstack.sifen.core.types.TiAfecIVA;
import org.javabeanstack.sifen.internal.calc.PreviousCode.Outcome;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * {@link TotalsCalculator} (plan JBSSIF, §7.2.2, encargo 6): los 24 totales contra el recorrido de antes de
 * {@code TgTotSub} ({@link PreviousCode#totals}), la lectura de a un ítem dentro del recorrido, E7-01 (un
 * {@code dBasExe} de 3 decimales lanza antes que el ítem siguiente sin {@code gValorItem}) y el redondeo con
 * {@code redondeo} nulo.
 *
 * <p>Desde §7.8 (tanda de defectos) el oráculo de la grilla es {@code PreviousCode.totals} con el descuento nulo como 0
 * (E2-03), y donde el código anterior lanzaba {@code ArithmeticException} (E7-01, E7-02) el actual lanza
 * {@link FieldRuleException}. {@code PreviousCode} no se edita.</p>
 */
public class TotalsCalculatorTest {

    private static final BigDecimal[] TOTALES_ITEM = {BigDecimal.ZERO, new BigDecimal("1100"), new BigDecimal("47790"),
        new BigDecimal("30.8625"), new BigDecimal("107437"), new BigDecimal("12.5"), new BigDecimal("-1000")};
    private static final BigDecimal[] MONTOS_NO_NULOS = {BigDecimal.ZERO, new BigDecimal("10"), new BigDecimal("0.5"),
        new BigDecimal("100.00"), new BigDecimal("3.333")};
    private static final BigDecimal[] MONTOS = {null, BigDecimal.ZERO, new BigDecimal("10"), new BigDecimal("0.5"),
        new BigDecimal("100.00"), new BigDecimal("3.333")};
    private static final BigDecimal[] CANTIDADES = {BigDecimal.ONE, new BigDecimal("2.5"), new BigDecimal("3")};
    private static final BigDecimal[] TASAS = {BigDecimal.ZERO, new BigDecimal("5"), new BigDecimal("10"),
        new BigDecimal("10.00"), new BigDecimal("5.0"), new BigDecimal("7")};
    private static final BigDecimal[] BASES_EXENTAS = {BigDecimal.ZERO, BigDecimal.valueOf(0), new BigDecimal("500.00"),
        new BigDecimal("12.3"), new BigDecimal("0.120")};
    private static final List<TTiDE> TIPOS = List.of(TTiDE.FACTURA_ELECTRONICA, TTiDE.AUTOFACTURA_ELECTRONICA,
            TTiDE.NOTA_DE_CREDITO_ELECTRONICA, TTiDE.FACTURA_ELECTRONICA_EXPORTACION);
    private static final List<TTImp> IMPUESTOS = Arrays.asList(TTImp.IVA, TTImp.ISC, TTImp.RENTA, TTImp.NINGUNO, TTImp.IVA_RENTA, null);
    private static final List<CMondT> MONEDAS = Arrays.asList(CMondT.PYG, CMondT.USD, null);
    private static final List<TdCondTiCam> CONDICIONES = Arrays.asList(TdCondTiCam.GLOBAL, TdCondTiCam.POR_ITEM, null);
    private static final List<Boolean> REDONDEOS = Arrays.asList(Boolean.TRUE, Boolean.FALSE, null);
    private static final BigDecimal[] COMISIONES = {BigDecimal.ZERO, new BigDecimal("110000"), new BigDecimal("1.23"), null};
    private static final BigDecimal[] CAMBIOS = {new BigDecimal("7300"), new BigDecimal("7312.55"), null};

    private static <T> T pick(Random r, T[] a) {
        return a[r.nextInt(a.length)];
    }

    private static <T> T pick(Random r, List<T> a) {
        return a.get(r.nextInt(a.size()));
    }

    /** Un ítem sintético con los importes y el IVA ya cargados en el modelo, como los dejan los grupos anteriores. */
    private static TgCamItem randomItem(Random r) {
        int k = r.nextInt(150);
        if (k == 0) {
            TgCamItem sinValor = new TgCamItem();
            sinValor.setdCantProSer(BigDecimal.ONE);
            return sinValor;
        }
        TgCamItem item = CalcFixtures.item(new BigDecimal("1000"), r.nextInt(150) == 0 ? null : pick(r, CANTIDADES), null,
                // el descuento nulo valía NPE en el producto (E2-03; desde §7.8 vale 0): que aparezca poco
                r.nextInt(150) == 0 ? null : pick(r, MONTOS_NO_NULOS), r.nextInt(150) == 0 ? null : pick(r, MONTOS_NO_NULOS),
                pick(r, MONTOS), pick(r, MONTOS), null, r.nextInt(150) == 0 ? null : pick(r, TOTALES_ITEM),
                r.nextInt(150) == 0 ? null : pick(r, TOTALES_ITEM));
        if (r.nextInt(6) != 0) {
            TiAfecIVA afec = TiAfecIVA.getByVal((short) (1 + r.nextInt(4)));
            item.setgCamIVA(CalcFixtures.iva(afec, new BigDecimal("100"), pick(r, TASAS), pick(r, MONTOS), pick(r, MONTOS),
                    r.nextInt(20) == 0 ? new BigDecimal("0.125") : pick(r, BASES_EXENTAS)));
        }
        return item;
    }

    @Test
    public void computeMatchesPreviousTgTotSubOnSeededGrid() {
        Random r = new Random(20261126L);
        Map<String, Integer> salidas = new TreeMap<>();
        for (int i = 0; i < 30000; i++) {
            int n = 1 + r.nextInt(4);
            List<TgCamItem> items = new ArrayList<>();
            for (int j = 0; j < n; j++) {
                items.add(randomItem(r));
            }
            TTiDE tipo = pick(r, TIPOS);
            TTImp imp = r.nextInt(50) == 0 ? null : pick(r, IMPUESTOS.subList(0, 5));
            CMondT moneda = r.nextInt(20) == 0 ? null : pick(r, MONEDAS);
            TdCondTiCam cond = r.nextInt(20) == 0 ? null : pick(r, CONDICIONES);
            BigDecimal cambio = pick(r, CAMBIOS);
            Boolean redondeo = pick(r, REDONDEOS);
            BigDecimal comi = pick(r, COMISIONES);
            Outcome calc = Outcome.of(() -> TotalsCalculator.compute(tipo, imp, moneda, cond, cambio, redondeo, comi, items,
                    TotalsCalculator.Line::of));
            // §7.8: el oráculo, con el descuento nulo como 0 (E2-03) y FieldRuleException por ArithmeticException (E7-01/02)
            descuentosNulosACero(items);
            Outcome previous = esperado(Outcome.of(() -> PreviousCode.totals(tipo, imp, moneda, cond, cambio, redondeo, comi, items)));
            Assertions.assertEquals(previous, calc, "caso " + i + ": " + tipo + " " + imp + " " + moneda + " " + cond
                    + " redondeo=" + redondeo + " comi=" + comi + " ítems=" + n);
            salidas.merge(calc.ok() ? "OK" : calc.error().getSimpleName(), 1, Integer::sum);
        }
        System.out.println("TotalsCalculatorTest: 30000 casos iguales al TgTotSub anterior; " + salidas);
        Assertions.assertTrue(salidas.getOrDefault("OK", 0) > 5000, salidas.toString());
        Assertions.assertTrue(salidas.containsKey("FieldRuleException"), "la grilla toca E7-01: " + salidas);
        Assertions.assertTrue(salidas.containsKey("NullPointerException"), salidas.toString());
    }

    /** El descuento nulo como 0 en el modelo (E2-03, §7.8): lo que el código actual hace por su cuenta. */
    private static void descuentosNulosACero(List<TgCamItem> items) {
        for (TgCamItem it : items) {
            if (it.getgValorItem() == null || it.getgValorItem().getgValorRestaItem() == null) {
                continue;
            }
            TgValorRestaItem r = it.getgValorItem().getgValorRestaItem();
            if (r.getdDescItem() == null) {
                r.setdDescItem(BigDecimal.ZERO);
            }
            if (r.getdDescGloItem() == null) {
                r.setdDescGloItem(BigDecimal.ZERO);
            }
        }
    }

    /** Lo esperado del código actual: donde el anterior lanzaba {@code ArithmeticException}, {@code FieldRuleException}. */
    private static Outcome esperado(Outcome previous) {
        return previous.error() == ArithmeticException.class ? new Outcome(null, FieldRuleException.class) : previous;
    }

    private static TgCamItem gravado10(String totOpeItem, String basExe) {
        TgCamItem item = CalcFixtures.item(new BigDecimal("1000"), BigDecimal.ONE, null, BigDecimal.ZERO, BigDecimal.ZERO,
                null, null, null, new BigDecimal(totOpeItem), null);
        item.setgCamIVA(CalcFixtures.iva(TiAfecIVA.GRAVADO, new BigDecimal("100"), new BigDecimal("10"),
                new BigDecimal("909.09"), new BigDecimal("90.91"), new BigDecimal(basExe)));
        return item;
    }

    private static TgCamItem sinValorItem() {
        TgCamItem item = new TgCamItem();
        item.setdCantProSer(BigDecimal.ONE);
        return item;
    }

    private static DETotals compute(TTiDE tipo, List<TgCamItem> items) {
        return TotalsCalculator.compute(tipo, TTImp.IVA, CMondT.PYG, null, null, Boolean.TRUE, BigDecimal.ZERO, items,
                TotalsCalculator.Line::of);
    }

    /**
     * E7-01 (§7.2 lo fijó con {@code ArithmeticException}; §7.8 lo corrige): el ítem 1 con {@code dBasExe} de 3
     * decimales lanza {@link FieldRuleException} en el {@code setScale(2)} sin redondeo —con la causa
     * {@code ArithmeticException}—, antes de leer el ítem 2, que no tiene {@code gValorItem}: el error no es la
     * {@code NullPointerException} del ítem 2. En la autofactura la regla es {@code E730a}; en los demás tipos,
     * {@code JBS-D-03} (el armado recalcula el IVA salvo con ISC). El código anterior lanzaba {@code ArithmeticException}.
     */
    @Test
    public void e7_01_threeDecimalExemptBaseThrowsArithmeticExceptionBeforeTheNextItem() {
        List<TgCamItem> items = List.of(gravado10("1000", "0.125"), sinValorItem());
        FieldRuleException fe = Assertions.assertThrows(FieldRuleException.class, () -> compute(TTiDE.FACTURA_ELECTRONICA, items));
        Assertions.assertEquals("JBS-D-03", fe.getRule());
        Assertions.assertEquals("gDatGralOpe.gOpeCom.iTImp", fe.getPath());
        Assertions.assertInstanceOf(ArithmeticException.class, fe.getCause());
        Assertions.assertThrows(ArithmeticException.class, () -> PreviousCode.totals(TTiDE.FACTURA_ELECTRONICA,
                TTImp.IVA, CMondT.PYG, null, null, Boolean.TRUE, BigDecimal.ZERO, items));
        // también en la autofactura, donde el IVA del ítem no se recalcula y el dBasExe es el que cargó el consumidor
        FieldRuleException af = Assertions.assertThrows(FieldRuleException.class, () -> compute(TTiDE.AUTOFACTURA_ELECTRONICA, items));
        Assertions.assertEquals("E730a", af.getRule());
        Assertions.assertEquals("gDtipDE.gCamItem[].gCamIVA", af.getPath());
        // con 3 decimales que caben en 2 (0.120) no lanza en el ítem 1, y entonces sale la NPE del ítem 2
        List<TgCamItem> caben = List.of(gravado10("1000", "0.120"), sinValorItem());
        Assertions.assertThrows(NullPointerException.class, () -> compute(TTiDE.FACTURA_ELECTRONICA, caben));
        // solo el ítem 1: FieldRuleException; con 0.120, el subtotal exento queda 0.12
        Assertions.assertThrows(FieldRuleException.class, () -> compute(TTiDE.FACTURA_ELECTRONICA, List.of(gravado10("1000", "0.125"))));
        DETotals t = compute(TTiDE.FACTURA_ELECTRONICA, List.of(gravado10("1000", "0.120")));
        Assertions.assertEquals(new BigDecimal("0.12"), t.dSubExe());
        Assertions.assertEquals(new BigDecimal("999.88"), t.dSub10());
    }

    /** Cada ítem se lee una vez, en orden y dentro del recorrido: un error del ítem 2 sale después del ítem 1. */
    @Test
    public void linesAreReadOneAtATimeInsideTheLoop() {
        List<TgCamItem> items = List.of(gravado10("1000", "0"), gravado10("2000", "0"), gravado10("3000", "0"));
        List<Integer> leidos = new ArrayList<>();
        TotalsCalculator.compute(TTiDE.FACTURA_ELECTRONICA, TTImp.IVA, CMondT.PYG, null, null, Boolean.TRUE,
                BigDecimal.ZERO, items, it -> {
                    leidos.add(items.indexOf(it));
                    return TotalsCalculator.Line.of(it);
                });
        Assertions.assertEquals(List.of(0, 1, 2), leidos);

        // la lectura del ítem 2 lanza: el ítem 1 ya se recorrió (y su E7-01 habría salido antes)
        List<Integer> leidos2 = new ArrayList<>();
        IllegalStateException e = Assertions.assertThrows(IllegalStateException.class, () -> TotalsCalculator.compute(
                TTiDE.FACTURA_ELECTRONICA, TTImp.IVA, CMondT.PYG, null, null, Boolean.TRUE, BigDecimal.ZERO, items, it -> {
                    leidos2.add(items.indexOf(it));
                    if (items.indexOf(it) == 1) {
                        throw new IllegalStateException("ítem 2");
                    }
                    return TotalsCalculator.Line.of(it);
                }));
        Assertions.assertEquals("ítem 2", e.getMessage());
        Assertions.assertEquals(List.of(0, 1), leidos2);

        List<Integer> leidos3 = new ArrayList<>();
        List<TgCamItem> conE701 = List.of(gravado10("1000", "0.125"), gravado10("2000", "0"));
        Assertions.assertThrows(FieldRuleException.class, () -> TotalsCalculator.compute(TTiDE.FACTURA_ELECTRONICA,
                TTImp.IVA, CMondT.PYG, null, null, Boolean.TRUE, BigDecimal.ZERO, conE701, it -> {
                    leidos3.add(conE701.indexOf(it));
                    return TotalsCalculator.Line.of(it);
                }));
        Assertions.assertEquals(List.of(0), leidos3, "el ítem 2 no se lee después de la falla del ítem 1");
    }

    private static TgCamItem exento(String total) {
        TgCamItem item = CalcFixtures.item(new BigDecimal(total), BigDecimal.ONE, null, BigDecimal.ZERO, BigDecimal.ZERO,
                null, null, null, new BigDecimal(total), null);
        item.setgCamIVA(CalcFixtures.iva(TiAfecIVA.EXENTO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO));
        return item;
    }

    @Test
    public void nullRedondeoRoundsLikeTrue() {
        List<TgCamItem> items = List.of(exento("107437"));
        DETotals conNulo = TotalsCalculator.compute(TTiDE.FACTURA_ELECTRONICA, TTImp.IVA, CMondT.PYG, null, null, null,
                BigDecimal.ZERO, items, TotalsCalculator.Line::of);
        DETotals conTrue = TotalsCalculator.compute(TTiDE.FACTURA_ELECTRONICA, TTImp.IVA, CMondT.PYG, null, null, Boolean.TRUE,
                BigDecimal.ZERO, items, TotalsCalculator.Line::of);
        DETotals sin = TotalsCalculator.compute(TTiDE.FACTURA_ELECTRONICA, TTImp.IVA, CMondT.PYG, null, null, Boolean.FALSE,
                BigDecimal.ZERO, items, TotalsCalculator.Line::of);
        Assertions.assertEquals(conTrue, conNulo);
        Assertions.assertEquals(new BigDecimal("107437"), conNulo.dTotOpe());
        Assertions.assertEquals(new BigDecimal("37"), conNulo.dRedon());
        Assertions.assertEquals(new BigDecimal("107400"), conNulo.dTotGralOpe());
        Assertions.assertEquals(BigDecimal.ZERO, sin.dRedon());
        Assertions.assertEquals(new BigDecimal("107437"), sin.dTotGralOpe());
        Assertions.assertEquals(PreviousCode.totals(TTiDE.FACTURA_ELECTRONICA, TTImp.IVA, CMondT.PYG, null, null, null,
                BigDecimal.ZERO, items), conNulo);
    }

    @Test
    public void commissionAndTotalGs() {
        Assertions.assertEquals(BigDecimal.ZERO, TotalsCalculator.commission(4, new BigDecimal("110000")));
        Assertions.assertEquals(new BigDecimal("110000"), TotalsCalculator.commission(1, new BigDecimal("110000")));
        Assertions.assertEquals(BigDecimal.ZERO, TotalsCalculator.commission(1, null));
        Assertions.assertEquals(new BigDecimal("7300.00"), TotalsCalculator.totalGs(new BigDecimal("1.00"), new BigDecimal("7300")));
        Assertions.assertThrows(NullPointerException.class, () -> TotalsCalculator.totalGs(BigDecimal.ONE, null));
        // la comisión con IVA incluido: 110000 → dIVAComi 10000.00, que suma a dTotIVA (I3-20)
        DETotals t = TotalsCalculator.compute(TTiDE.FACTURA_ELECTRONICA, TTImp.IVA, CMondT.PYG, null, null, Boolean.TRUE,
                new BigDecimal("110000"), List.of(exento("1000")), TotalsCalculator.Line::of);
        Assertions.assertEquals(new BigDecimal("10000.00"), t.dIVAComi());
        Assertions.assertEquals(new BigDecimal("10000.00"), t.dTotIVA());
        Assertions.assertEquals(new BigDecimal("111000"), t.dTotGralOpe());
    }
}
