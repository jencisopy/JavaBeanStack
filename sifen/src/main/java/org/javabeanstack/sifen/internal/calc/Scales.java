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
import org.javabeanstack.sifen.core.types.CMondT;

/**
 * Cantidad de decimales de cada importe del DE (plan JBSSIF, §7.2.2): el único lugar donde se dice.
 *
 * <p>En §7.2 reproduce las escalas de hoy tal cual, también las mezcladas (M4-01: {@code dTotOpe} con 0 en
 * guaraníes y los subtotales con 2; M12-06), y el trato de una moneda nula de cada lugar de origen: los métodos que
 * hoy se escriben {@code cMoneOpe.name().equals("PYG")} lanzan {@code NullPointerException} con la moneda nula, y
 * el que se escribía {@code cMoneOpe == CMondT.PYG} no. Unificarlos cambiaría el error de un documento inválido con
 * la validación previa apagada. Las correcciones de escala van acá en §7.3.</p>
 *
 * <p>Desde E7-11 guarda también el tope de los importes con los que se calcula ({@link #calculable}).</p>
 */
public final class Scales {

    /**
     * Tope de la escala y de las cifras enteras de un importe con el que la validación previa calcula (plan JBSSIF,
     * E7-11): muy por encima de cualquier campo del MT (15 enteros, 8 decimales), así que no cambia ningún resultado
     * razonable. No es una regla de formato (esas las juzga {@code ValueChecks.decimal}): solo evita que una suma o
     * una resta alinee escalas con un exponente enorme ({@code 1E+100000000}) y no termine.
     */
    public static final long MAX_CALC_DIGITS = 1000;

    private Scales() {
    }

    /**
     * {@code true} si los importes se pueden usar en un cálculo (plan JBSSIF, E7-11): cada uno es nulo (vale cero o lo
     * comprueba el llamador) o tiene escala y cifras enteras dentro de {@link #MAX_CALC_DIGITS}. Se mira con
     * {@code scale()} y {@code precision()}, sin materializar el número; también en el cero, porque
     * {@code 0E-100000000} lleva su escala a la suma.
     *
     * @param values importes; cualquiera puede ser {@code null}.
     * @return {@code true} si todos están dentro del tope.
     */
    public static boolean calculable(BigDecimal... values) {
        for (BigDecimal v : values) {
            if (v != null && (Math.abs((long) v.scale()) > MAX_CALC_DIGITS || v.precision() - (long) v.scale() > MAX_CALC_DIGITS)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Subtotales, IVA y comisión de {@code gTotSub} ({@code dSubExe}, {@code dSub5}, {@code dSub10}, el
     * {@code dTotOpeItem} que suman y {@code dIVAComi}): 2 decimales en todas las monedas (D38 a, I3-41; antes
     * {@code TgTotSub.setupSOAPElements}, {@code int scale = 2}).
     *
     * @return 2.
     */
    public static int subtotals() {
        return 2;
    }

    /**
     * {@code dTotOpe} (F008) cuando se suma de los subtotales: 0 en guaraníes y 2 en otra moneda (M4-01). Con la
     * moneda nula da 2, sin lanzar (antes {@code cMoneOpe == CMondT.PYG ? 0 : 2}).
     *
     * @param cMoneOpe moneda de la operación; puede ser {@code null}.
     * @return la escala.
     */
    public static int totOpe(CMondT cMoneOpe) {
        return cMoneOpe == CMondT.PYG ? 0 : 2;
    }

    /**
     * {@code dPorcDescTotal} (F010): 8 decimales.
     *
     * @return 8.
     */
    public static int porcDescTotal() {
        return 8;
    }

    /**
     * IVA del ítem ({@code dBasGravIVA}, {@code dLiqIVAItem}, {@code dBasExe}) y el {@code dTotOpeItem} sobre el
     * que se calcula: 2 decimales en todas las monedas (D38 a, I3-41, M3-41; antes {@code TgCamIVA}).
     *
     * @return 2.
     */
    public static int vat() {
        return 2;
    }

    /**
     * Proporción gravada y tasa del IVA divididas por 100 al armar el factor del IVA: 3 decimales (antes
     * {@code TgCamIVA}).
     *
     * @return 3.
     */
    public static int vatFactor() {
        return 3;
    }

    /**
     * {@code dTotBruOpeItem} (E727): 0 decimales en guaraníes y 2 en otra moneda (antes {@code TgValorItem}).
     *
     * @param cMoneOpe moneda de la operación.
     * @return la escala.
     * @throws NullPointerException con la moneda nula, como hoy.
     */
    public static int totBruOpeItem(CMondT cMoneOpe) {
        return cMoneOpe.name().equals("PYG") ? 0 : 2;
    }

    /**
     * {@code dTotOpeItem} (EA008) al escribirlo: 2 decimales en todas las monedas (E0-13). La expresión de origen
     * es {@code cMoneOpe.name().equals("PYG") ? 2 : 2} y se conserva por su efecto con la moneda nula (antes
     * {@code TgValorRestaItem}).
     *
     * @param cMoneOpe moneda de la operación.
     * @return 2.
     * @throws NullPointerException con la moneda nula, como hoy.
     */
    public static int totOpeItem(CMondT cMoneOpe) {
        return cMoneOpe.name().equals("PYG") ? 2 : 2;
    }

    /**
     * {@code dPorcDesIt} (EA003): 2 decimales (antes {@code TgValorRestaItem}).
     *
     * @return 2.
     */
    public static int porcDesIt() {
        return 2;
    }

    /**
     * Redondeo SEDECO en moneda extranjera ({@code dRedon}): 2 decimales (§4.3, E0-03; antes
     * {@code RedondeoUtil.redondeoOficialOtrasMonedas}).
     *
     * @return 2.
     */
    public static int sedecoOtherCurrencies() {
        return 2;
    }
}
