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
package org.javabeanstack.util;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pruebas unitarias de la firma aditiva
 * {@link Fn#numberToString(Object, String, DecimalFormatSymbols, boolean)} y de
 * la compatibilidad de {@link Fn#numberToString(Object, String)} (plan
 * {@code REGSES}, §4.1.1, {@code D11}, {@code RNF5}).
 *
 * @author Jorge Enciso
 */
public class FnNumberToStringTest {

    private static DecimalFormatSymbols simbolos(Locale locale, char decimal, Character miles) {
        DecimalFormatSymbols dfs = DecimalFormatSymbols.getInstance(locale);
        dfs.setDecimalSeparator(decimal);
        dfs.setMonetaryDecimalSeparator(decimal);
        if (miles != null) {
            dfs.setGroupingSeparator(miles);
            dfs.setMonetaryGroupingSeparator(miles);
        }
        return dfs;
    }

    @Test
    @DisplayName("REGSES §4.1.1: C1 (es-PY), C5 (en-US) y C6 (es-BO con apóstrofo)")
    void formateaSegunSimbolosDeLaTabla() {
        BigDecimal valor = new BigDecimal("1234567.89");

        DecimalFormatSymbols c1 = simbolos(Locale.forLanguageTag("es-PY"), ',', '.');
        DecimalFormatSymbols c5 = simbolos(Locale.forLanguageTag("en-US"), '.', ',');
        DecimalFormatSymbols c6 = simbolos(Locale.forLanguageTag("es-BO"), '.', '\'');

        assertEquals("1.234.567,89", Fn.numberToString(valor, "#,##0.00", c1, true));
        assertEquals("1,234,567.89", Fn.numberToString(valor, "#,##0.00", c5, true));
        assertEquals("1'234'567.89", Fn.numberToString(valor, "#,##0.00", c6, true));
    }

    @Test
    @DisplayName("REGSES §4.1.1: agrupa=false suprime separador de miles incluso con máscara con comas")
    void sinAgrupacionDeMiles() {
        BigDecimal valor = new BigDecimal("1234567.89");
        DecimalFormatSymbols c1 = simbolos(Locale.forLanguageTag("es-PY"), ',', '.');

        assertEquals("1234567,89", Fn.numberToString(valor, "#,##0.00", c1, false));
        assertEquals("1234568", Fn.numberToString(valor, "#,##0", c1, false));
    }

    @Test
    @DisplayName("REGSES §4.1.1: separadores de miles con espacio U+0020 y U+202F")
    void separadorMilesEspaciosUnicode() {
        BigDecimal valor = new BigDecimal("9876543.21");
        DecimalFormatSymbols espacioNormal = simbolos(Locale.forLanguageTag("fr-FR"), ',', '\u0020');
        DecimalFormatSymbols espacioFino = simbolos(Locale.forLanguageTag("fr-FR"), ',', '\u202F');

        assertEquals("9 876 543,21", Fn.numberToString(valor, "#,##0.00", espacioNormal, true));
        assertEquals("9\u202F876\u202F543,21", Fn.numberToString(valor, "#,##0.00", espacioFino, true));
    }

    @Test
    @DisplayName("REGSES §4.1.1: valor nulo devuelve vacío; máscara nula/vacía usa ###; negativos")
    void valorNuloMascaraVaciaYNegativos() {
        DecimalFormatSymbols c1 = simbolos(Locale.forLanguageTag("es-PY"), ',', '.');
        DecimalFormatSymbols c6 = simbolos(Locale.forLanguageTag("es-BO"), '.', '\'');

        assertEquals("", Fn.numberToString(null, "#,##0.00", c1, true));
        assertEquals("", Fn.numberToString(null, null, c1, false));

        assertEquals("1235", Fn.numberToString(new BigDecimal("1234.6"), "", c1, true));
        assertEquals("1235", Fn.numberToString(new BigDecimal("1234.6"), null, c1, true));

        assertEquals("-1.234.567,50", Fn.numberToString(new BigDecimal("-1234567.5"), "#,##0.00", c1, true));
        assertEquals("-1'234'567.50", Fn.numberToString(new BigDecimal("-1234567.5"), "#,##0.00", c6, true));
    }

    @Test
    @DisplayName("REGSES RNF5: compatibilidad de la firma existente de 2 argumentos y símbolos nulos")
    void compatibilidadFirmaDeDosArgumentos() {
        BigDecimal valor = new BigDecimal("1234567.89");
        String esperado = new DecimalFormat("#,##0.00").format(valor);

        assertEquals("", Fn.numberToString(null, "#,##0.00"));
        assertEquals(esperado, Fn.numberToString(valor, "#,##0.00"));
        assertEquals(esperado, Fn.numberToString(valor, "#,##0.00", null, true));
        assertEquals(new DecimalFormat("###").format(valor), Fn.numberToString(valor, ""));
    }
}
