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
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TdCondTiCam;
import org.javabeanstack.sifen.internal.calc.PreviousCode.Outcome;
import org.javabeanstack.sifen.test.caracterizacion.Caracterizacion;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * {@link ItemCalculator} (plan JBSSIF, §7.2.2, encargo 5): los importes del ítem contra el cálculo de antes de
 * {@code TgValorItem} y {@code TgValorRestaItem} ({@link PreviousCode#item}), con {@code equals} de {@code BigDecimal}
 * (mira la escala) y, si lanza, el mismo tipo de excepción.
 */
public class ItemCalculatorTest {

    private static final BigDecimal[] PRECIOS = {null, BigDecimal.ZERO, new BigDecimal("1000"), new BigDecimal("47790"),
        new BigDecimal("12.345"), new BigDecimal("0.01"), new BigDecimal("-5"), new BigDecimal("150000.50")};
    private static final BigDecimal[] CANTIDADES = {null, BigDecimal.ONE, new BigDecimal("2.5"), new BigDecimal("0.001"),
        new BigDecimal("3"), new BigDecimal("1.0000")};
    private static final BigDecimal[] DESCUENTOS = {null, BigDecimal.ZERO, new BigDecimal("10"), new BigDecimal("0.5"),
        new BigDecimal("1000"), new BigDecimal("3.333")};
    private static final BigDecimal[] CAMBIOS = {null, new BigDecimal("7300"), new BigDecimal("7312.55")};
    private static final BigDecimal[] PREVIOS = {null, new BigDecimal("99"), new BigDecimal("1.234")};
    private static final List<TTImp> IMPUESTOS = Arrays.asList(null, TTImp.IVA, TTImp.ISC, TTImp.RENTA, TTImp.NINGUNO, TTImp.IVA_RENTA);
    private static final List<TdCondTiCam> CONDICIONES = Arrays.asList(null, TdCondTiCam.GLOBAL, TdCondTiCam.POR_ITEM);
    private static final List<CMondT> MONEDAS = Arrays.asList(CMondT.PYG, CMondT.USD, null);
    private static final List<TTiDE> TIPOS;

    static {
        java.util.ArrayList<TTiDE> t = new java.util.ArrayList<>(Arrays.asList(TTiDE.values()));
        t.add(null);
        TIPOS = t;
    }

    private static <T> T pick(Random r, T[] a) {
        return a[r.nextInt(a.length)];
    }

    private static <T> T pick(Random r, List<T> a) {
        return a.get(r.nextInt(a.size()));
    }

    /** Los cuatro importes del ítem en una grilla con semilla fija: el mismo resultado que el código anterior. */
    @Test
    public void computeMatchesPreviousCodeOnSeededGrid() {
        Random r = new Random(20261126L);
        int ok = 0;
        int errors = 0;
        for (int i = 0; i < 20000; i++) {
            BigDecimal precio = pick(r, PRECIOS);
            BigDecimal cant = pick(r, CANTIDADES);
            BigDecimal cambio = pick(r, CAMBIOS);
            BigDecimal desc = pick(r, DESCUENTOS);
            BigDecimal descGlo = pick(r, DESCUENTOS);
            BigDecimal ant = pick(r, DESCUENTOS);
            BigDecimal antGlo = pick(r, DESCUENTOS);
            BigDecimal porcPrevio = pick(r, PREVIOS);
            BigDecimal totPrevio = pick(r, PREVIOS);
            BigDecimal gsPrevio = pick(r, PREVIOS);
            TTiDE tipo = pick(r, TIPOS);
            TTImp imp = pick(r, IMPUESTOS);
            TdCondTiCam cond = pick(r, CONDICIONES);
            CMondT moneda = pick(r, MONEDAS);
            TgCamItem a = CalcFixtures.item(precio, cant, cambio, desc, descGlo, ant, antGlo, porcPrevio, totPrevio, gsPrevio);
            TgCamItem b = CalcFixtures.item(precio, cant, cambio, desc, descGlo, ant, antGlo, porcPrevio, totPrevio, gsPrevio);
            List<String> before = Caracterizacion.volcar(a);
            Outcome previous = Outcome.of(() -> PreviousCode.item(b, tipo, cond, imp, moneda));
            Outcome calc = Outcome.of(() -> ItemCalculator.compute(a, tipo, cond, imp, moneda));
            Assertions.assertEquals(previous, calc, "caso " + i + ": " + tipo + " " + imp + " " + cond + " " + moneda
                    + " precio=" + precio + " cant=" + cant + " desc=" + desc + "/" + descGlo + "/" + ant + "/" + antGlo);
            Assertions.assertEquals(before, Caracterizacion.volcar(a), "caso " + i + ": compute modificó el ítem");
            if (calc.ok()) {
                ok++;
            } else {
                errors++;
            }
        }
        System.out.println("ItemCalculatorTest: 20000 casos, " + ok + " con importes y " + errors + " con excepción, iguales al código anterior");
        Assertions.assertTrue(ok > 1000 && errors > 1000, "la grilla cubre las dos salidas: " + ok + "/" + errors);
    }

    @Test
    public void totOpeItemIsEmptyWhenTheBuildDoesNotComputeIt() {
        BigDecimal p = new BigDecimal("1000");
        BigDecimal c = new BigDecimal("2");
        for (TTiDE t : TTiDE.values()) {
            if (t.getVal() == 4) {
                continue;
            }
            Assertions.assertEquals(Optional.empty(), ItemCalculator.totOpeItem(t, null, p, c, null, null, null, null), t.name());
            Assertions.assertEquals(Optional.empty(), ItemCalculator.totOpeItem(t, TTImp.ISC, p, c, null, null, null, null), t.name());
            // sin rama no se leen ni el precio ni la cantidad
            Assertions.assertEquals(Optional.empty(), ItemCalculator.totOpeItem(t, TTImp.ISC, null, null, null, null, null, null), t.name());
            for (TTImp i : List.of(TTImp.IVA, TTImp.RENTA, TTImp.NINGUNO, TTImp.IVA_RENTA)) {
                Assertions.assertEquals(Optional.of(new BigDecimal("2000")), ItemCalculator.totOpeItem(t, i, p, c, null, null, null, null), t + " " + i);
            }
        }
        // en la autofactura siempre: precio × cantidad sin descuentos, también con iTImp nulo o 2
        Assertions.assertEquals(Optional.of(new BigDecimal("2000")),
                ItemCalculator.totOpeItem(TTiDE.AUTOFACTURA_ELECTRONICA, null, p, c, BigDecimal.TEN, BigDecimal.TEN, null, null));
        Assertions.assertEquals(Optional.of(new BigDecimal("2000")),
                ItemCalculator.totOpeItem(TTiDE.AUTOFACTURA_ELECTRONICA, TTImp.ISC, p, c, BigDecimal.TEN, null, null, null));
        // sin rama, compute conserva el valor del modelo
        TgCamItem item = CalcFixtures.item(p, c, null, null, null, null, null, null, new BigDecimal("1.234"), null);
        Assertions.assertEquals(new BigDecimal("1.234"),
                ItemCalculator.compute(item, TTiDE.FACTURA_ELECTRONICA, null, TTImp.ISC, CMondT.PYG).dTotOpeItem());
    }

    @Test
    public void netTotalAndUndiscountedTotalKeepNoScale() {
        BigDecimal p = new BigDecimal("12.345");
        BigDecimal c = new BigDecimal("2.5");
        Assertions.assertEquals(new BigDecimal("30.8625"), ItemCalculator.undiscountedTotal(p, c));
        Assertions.assertEquals(new BigDecimal("5.8625"), ItemCalculator.netTotal(p, c, BigDecimal.TEN, null, null, null));
        Assertions.assertEquals(new BigDecimal("-19.1375"),
                ItemCalculator.netTotal(p, c, BigDecimal.TEN, BigDecimal.ONE, new BigDecimal("8"), new BigDecimal("1")));
        Assertions.assertEquals(new BigDecimal("219348.02500"), ItemCalculator.totOpeGs(new BigDecimal("30.0625"), new BigDecimal("7296.4")));
    }

    @Test
    public void porcDesItWithZeroPriceIsZeroWithTwoDecimals() {
        Assertions.assertEquals(new BigDecimal("0.00"), ItemCalculator.porcDesIt(BigDecimal.TEN, BigDecimal.ZERO));
        Assertions.assertEquals(new BigDecimal("0.00"), ItemCalculator.porcDesIt(BigDecimal.TEN, new BigDecimal("0.000")));
        Assertions.assertEquals(new BigDecimal("0.00"), ItemCalculator.porcDesIt(null, BigDecimal.ZERO));
        Assertions.assertEquals(new BigDecimal("33.33"), ItemCalculator.porcDesIt(BigDecimal.ONE, new BigDecimal("3")));
        Assertions.assertEquals(new BigDecimal("1.00"), ItemCalculator.porcDesIt(new BigDecimal("477.90"), new BigDecimal("47790")));
    }

    @Test
    public void totBruOpeItemScaleDependsOnCurrency() {
        Assertions.assertEquals(new BigDecimal("31"), ItemCalculator.totBruOpeItem(new BigDecimal("12.345"), new BigDecimal("2.5"), CMondT.PYG));
        Assertions.assertEquals(new BigDecimal("30.86"), ItemCalculator.totBruOpeItem(new BigDecimal("12.345"), new BigDecimal("2.5"), CMondT.USD));
    }

    /** Las {@code NullPointerException} de hoy siguen ahí. */
    @Test
    public void throwsNullPointerExceptionWhereTheBuildDoes() {
        BigDecimal p = BigDecimal.TEN;
        Assertions.assertThrows(NullPointerException.class, () -> ItemCalculator.totBruOpeItem(null, p, CMondT.PYG));
        Assertions.assertThrows(NullPointerException.class, () -> ItemCalculator.totBruOpeItem(p, null, CMondT.PYG));
        Assertions.assertThrows(NullPointerException.class, () -> ItemCalculator.totBruOpeItem(p, p, null));
        Assertions.assertThrows(NullPointerException.class, () -> ItemCalculator.porcDesIt(BigDecimal.ONE, null));
        Assertions.assertThrows(NullPointerException.class, () -> ItemCalculator.porcDesIt(null, p));
        Assertions.assertThrows(NullPointerException.class, () -> ItemCalculator.totOpeItem(null, TTImp.IVA, p, p, null, null, null, null));
        Assertions.assertThrows(NullPointerException.class, () -> ItemCalculator.totOpeItem(TTiDE.FACTURA_ELECTRONICA, TTImp.IVA, null, p, null, null, null, null));
        Assertions.assertThrows(NullPointerException.class, () -> ItemCalculator.totOpeItem(TTiDE.FACTURA_ELECTRONICA, TTImp.IVA, p, null, null, null, null, null));
        Assertions.assertThrows(NullPointerException.class, () -> ItemCalculator.totOpeItem(TTiDE.AUTOFACTURA_ELECTRONICA, null, null, p, null, null, null, null));
        Assertions.assertThrows(NullPointerException.class, () -> ItemCalculator.totOpeGs(null, p));
        Assertions.assertThrows(NullPointerException.class, () -> ItemCalculator.totOpeGs(p, null));
        TgCamItem sinValor = new TgCamItem();
        sinValor.setdCantProSer(BigDecimal.ONE);
        Assertions.assertThrows(NullPointerException.class,
                () -> ItemCalculator.compute(sinValor, TTiDE.FACTURA_ELECTRONICA, null, TTImp.IVA, CMondT.PYG));
        // tipo de cambio por ítem nulo con dCondTiCam 2
        TgCamItem sinCambio = CalcFixtures.item(p, p, null, null, null, null, null, null, null, null);
        Assertions.assertThrows(NullPointerException.class,
                () -> ItemCalculator.compute(sinCambio, TTiDE.FACTURA_ELECTRONICA, TdCondTiCam.POR_ITEM, TTImp.IVA, CMondT.USD));
    }

    /**
     * Sin rama que lo calcule y con el modelo en {@code null}, {@code compute} devuelve {@code dTotOpeItem} nulo; el
     * armado de antes lanzaba {@code NullPointerException} al escribirlo ({@code setScale}). La diferencia es de la
     * escritura, que §7.2.2 no movió; ver I7-31.
     */
    @Test
    public void computeLeavesNullTotOpeItemWhereTheWriteThrows() {
        TgCamItem item = CalcFixtures.item(BigDecimal.TEN, BigDecimal.ONE, null, null, null, null, null, null, null, null);
        ItemAmounts a = ItemCalculator.compute(item, TTiDE.FACTURA_ELECTRONICA, null, TTImp.ISC, CMondT.PYG);
        Assertions.assertNull(a.dTotOpeItem());
        Assertions.assertThrows(NullPointerException.class, () -> PreviousCode.writeTotOpeItem(a.dTotOpeItem(), CMondT.PYG));
    }
}
