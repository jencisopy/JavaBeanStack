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
package org.javabeanstack.web.util;

import java.math.BigDecimal;
import java.sql.Time;
import java.sql.Timestamp;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.Locale;
import org.javabeanstack.util.IRegionalFormat;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas unitarias de {@link DataTableFilterUtil} para filtrado en memoria de
 * grillas no-lazy (plan {@code ACTFIJ}, §9.1.3, {@code CA9-02}).
 */
class DataTableFilterUtilTest {

    private static IRegionalFormat formatOf(Locale locale, String datePattern, char dec, char grp) {
        DecimalFormatSymbols sym = DecimalFormatSymbols.getInstance(locale);
        sym.setDecimalSeparator(dec);
        sym.setGroupingSeparator(grp);
        return new IRegionalFormat() {
            @Override
            public Locale getLocale() {
                return locale;
            }

            @Override
            public String getDatePattern() {
                return datePattern;
            }

            @Override
            public String getTimePattern() {
                return "HH:mm:ss";
            }

            @Override
            public String getDateTimePattern() {
                return datePattern + " HH:mm:ss";
            }

            @Override
            public DecimalFormatSymbols getDecimalFormatSymbols() {
                return (DecimalFormatSymbols) sym.clone();
            }

            @Override
            public boolean isGroupingUsed() {
                return true;
            }
        };
    }

    @Test
    @DisplayName("CA9-02: filtro nulo o vacío conserva todas las filas; celda nula con filtro no vacío devuelve false")
    void testNullAndBlankHandling() {
        assertTrue(DataTableFilterUtil.filterBy(null, null, Locale.ROOT));
        assertTrue(DataTableFilterUtil.filterBy(null, "", Locale.ROOT));
        assertTrue(DataTableFilterUtil.filterBy(null, "   ", Locale.ROOT));
        assertTrue(DataTableFilterUtil.filterBy("CENTRAL", null, Locale.ROOT));
        assertTrue(DataTableFilterUtil.filterBy("CENTRAL", "  ", Locale.ROOT));

        // Bug corregido: value == null con filtro no vacío debe devolver false
        assertFalse(DataTableFilterUtil.filterBy(null, "CENTRAL", Locale.ROOT));
        assertFalse(DataTableFilterUtil.filterBy(null, "0", Locale.ROOT));
        assertFalse(DataTableFilterUtil.filterBy(null, "2026", Locale.ROOT,
                formatOf(Locale.forLanguageTag("es-PY"), "dd/MM/yyyy", ',', '.')));
    }

    @Test
    @DisplayName("CA9-02: fechas LocalDateTime, LocalDate, Date y Timestamp usan formateador regional; Time se trata como texto")
    void testDateFiltering() {
        IRegionalFormat py = formatOf(Locale.forLanguageTag("es-PY"), "dd/MM/yyyy", ',', '.');
        IRegionalFormat us = formatOf(Locale.US, "MM/dd/yyyy", '.', ',');

        LocalDateTime ldt = LocalDateTime.of(2026, 12, 6, 14, 30);
        LocalDate ld = LocalDate.of(2026, 12, 6);
        Date utilDate = Date.from(ld.atStartOfDay(ZoneId.systemDefault()).toInstant());
        Timestamp ts = Timestamp.valueOf(ldt);

        assertTrue(DataTableFilterUtil.filterBy(ldt, "06/12/2026", null, py));
        assertTrue(DataTableFilterUtil.filterBy(ld, "06/12", null, py));
        assertTrue(DataTableFilterUtil.filterBy(utilDate, "12/2026", null, py));
        assertTrue(DataTableFilterUtil.filterBy(ts, "2026", null, py));
        assertFalse(DataTableFilterUtil.filterBy(ldt, "12/06/2026", null, py));

        assertTrue(DataTableFilterUtil.filterBy(ldt, "12/06/2026", null, us));
        assertTrue(DataTableFilterUtil.filterBy(ldt, "2026-12-06", Locale.ROOT, v -> "2026-12-06"));
        // Respaldo sin formateador: acepta dd/MM/yyyy e ISO
        assertTrue(DataTableFilterUtil.filterBy(ld, "06/12/2026", Locale.ROOT));
        assertTrue(DataTableFilterUtil.filterBy(ld, "2026-12-06", Locale.ROOT));

        // java.sql.Time no pasa por dateFormatter de fecha
        Time sqlTime = Time.valueOf(LocalTime.of(14, 30, 0));
        assertTrue(DataTableFilterUtil.filterBy(sqlTime, "14:30", Locale.ROOT, v -> "NO_USAR"));
    }

    @Test
    @DisplayName("CA9-02: BigDecimal y Number admiten búsqueda contains tanto en representación plana como regional")
    void testNumberFiltering() {
        IRegionalFormat py = formatOf(Locale.forLanguageTag("es-PY"), "dd/MM/yyyy", ',', '.');
        IRegionalFormat us = formatOf(Locale.US, "MM/dd/yyyy", '.', ',');

        BigDecimal monto = new BigDecimal("2500000.00");
        BigDecimal decimal = new BigDecimal("1500.50");

        assertTrue(DataTableFilterUtil.filterBy(monto, "2500000", null, py));
        assertTrue(DataTableFilterUtil.filterBy(monto, "2.500.000", null, py));
        assertTrue(DataTableFilterUtil.filterBy(monto, "500", null, py));
        assertTrue(DataTableFilterUtil.filterBy(decimal, "1500", null, py));
        assertTrue(DataTableFilterUtil.filterBy(decimal, "1.500", null, py));
        assertTrue(DataTableFilterUtil.filterBy(decimal, "1.500,50", null, py));
        assertTrue(DataTableFilterUtil.filterBy(decimal, "1,500.50", null, us));
        assertTrue(DataTableFilterUtil.filterBy(1500L, "1.500", Locale.ROOT));
        assertFalse(DataTableFilterUtil.filterBy(decimal, "999", null, py));
    }

    @Test
    @DisplayName("CA9-02: textos y otros tipos comparan contains case-insensitive con el Locale efectivo")
    void testStringFiltering() {
        Locale es = Locale.forLanguageTag("es-PY");
        assertTrue(DataTableFilterUtil.filterBy("01 DEPÓSITO CENTRAL", "depósito", es));
        assertTrue(DataTableFilterUtil.filterBy("01 DEPÓSITO CENTRAL", "central", es));
        assertFalse(DataTableFilterUtil.filterBy("01 DEPÓSITO CENTRAL", "sucursal 2", es));
    }

    @Test
    @DisplayName("CA9-02: casos borde de DataTableFilterUtil (nulls, BigDecimal negativo/científico, normalizeNumericText y tryParseDecimal)")
    void testEdgeCasesNormalizeAndTryParseDecimal() {
        IRegionalFormat py = formatOf(Locale.forLanguageTag("es-PY"), "dd/MM/yyyy", ',', '.');
        IRegionalFormat us = formatOf(Locale.US, "MM/dd/yyyy", '.', ',');

        // Fallback cuando locale == null y regionalFormat == null o dateFormatter devuelve null
        assertTrue(DataTableFilterUtil.filterBy("Activo", "act", null));
        assertFalse(DataTableFilterUtil.filterBy(LocalDate.of(2026, 5, 10), "2026", Locale.ROOT, v -> null));

        // BigDecimal con notación exponencial, ceros finales, negativo y Double/Float
        BigDecimal cientifico = new BigDecimal("1.200E+3");
        BigDecimal negativo = new BigDecimal("-2500000.50");
        assertTrue(DataTableFilterUtil.filterBy(cientifico, "1200", null, py));
        assertTrue(DataTableFilterUtil.filterBy(cientifico, "1.200", null, py));
        assertTrue(DataTableFilterUtil.filterBy(negativo, "-2.500.000,50", null, py));
        assertTrue(DataTableFilterUtil.filterBy(negativo, "-2500000.5", null, py));
        assertTrue(DataTableFilterUtil.filterBy(Double.valueOf(1234.5d), "1.234,5", null, py));

        // normalizeNumericText: integerOnly=true rechaza decimales y agrupamientos mal formados
        org.junit.jupiter.api.Assertions.assertNull(DataTableFilterUtil.normalizeNumericText(null, py, true));
        org.junit.jupiter.api.Assertions.assertNull(DataTableFilterUtil.normalizeNumericText("   ", py, false));
        org.junit.jupiter.api.Assertions.assertNull(DataTableFilterUtil.normalizeNumericText("12,5", py, true));
        org.junit.jupiter.api.Assertions.assertNull(DataTableFilterUtil.normalizeNumericText("12.34", py, true));
        org.junit.jupiter.api.Assertions.assertNull(DataTableFilterUtil.normalizeNumericText("1,2,3", us, false));
        org.junit.jupiter.api.Assertions.assertEquals("1500",
                DataTableFilterUtil.normalizeNumericText("1.500", py, true));
        org.junit.jupiter.api.Assertions.assertEquals("-2500000.75",
                DataTableFilterUtil.normalizeNumericText(" -2.500.000,75\u00A0", py, false));

        // tryParseDecimal: instancias Number, textos regionales con NBSP/NNBSP e inválidos
        org.junit.jupiter.api.Assertions.assertNull(DataTableFilterUtil.tryParseDecimal(null, py));
        org.junit.jupiter.api.Assertions.assertNull(DataTableFilterUtil.tryParseDecimal("abc", py));
        org.junit.jupiter.api.Assertions.assertNull(DataTableFilterUtil.tryParseDecimal("12,,34", py));
        org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("42"),
                DataTableFilterUtil.tryParseDecimal(42, py));
        org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("1500.25"),
                DataTableFilterUtil.tryParseDecimal("1\u202F.500,25".replace("\u202F.", "."), py));
        org.junit.jupiter.api.Assertions.assertEquals(new BigDecimal("1500.25"),
                DataTableFilterUtil.tryParseDecimal("1,500.25", us));
    }

    @Test
    @DisplayName("TAXFMT D10: filterByTaxId compara sin separadores (- . / espacio), con letras no-ASCII (ñ/Ñ), respalda a literal con solo '-' y es inmune a tr-TR")
    void testFilterByTaxId() {
        Locale es = Locale.forLanguageTag("es-PY");
        Locale tr = Locale.forLanguageTag("tr-TR");

        // Nulos y vacíos
        assertTrue(DataTableFilterUtil.filterByTaxId(null, null, es));
        assertTrue(DataTableFilterUtil.filterByTaxId(null, "", es));
        assertTrue(DataTableFilterUtil.filterByTaxId(null, "   ", es));
        assertTrue(DataTableFilterUtil.filterByTaxId("80012345-6", null, es));
        assertTrue(DataTableFilterUtil.filterByTaxId("80012345-6", "  ", es));
        assertFalse(DataTableFilterUtil.filterByTaxId(null, "80012345", es));
        assertFalse(DataTableFilterUtil.filterByTaxId(null, "-", es));

        // BR CNPJ con máscara buscado corrido, con otra puntuación o parcial cruzando separadores
        String cnpj = "11.222.333/0001-81";
        assertTrue(DataTableFilterUtil.filterByTaxId(cnpj, "11222333000181", es));
        assertTrue(DataTableFilterUtil.filterByTaxId(cnpj, " 11-222-333-0001-81 ", es));
        assertTrue(DataTableFilterUtil.filterByTaxId(cnpj, "2223330001", es));
        assertTrue(DataTableFilterUtil.filterByTaxId(cnpj, "333.0001-81", es));
        assertFalse(DataTableFilterUtil.filterByTaxId(cnpj, "99999", es));

        // AR CUIT y CL RUT con K/k
        assertTrue(DataTableFilterUtil.filterByTaxId("30-50000001-1", "30500000011", es));
        assertTrue(DataTableFilterUtil.filterByTaxId("30-50000001-1", "30.50000001.1", es));
        assertTrue(DataTableFilterUtil.filterByTaxId("30-50000001-1", "500000011", es));
        assertTrue(DataTableFilterUtil.filterByTaxId("12.345.678-K", "12345678k", es));
        assertTrue(DataTableFilterUtil.filterByTaxId("12.345.678-k", "12345678K", es));

        // MX RFC con ñ / Ñ (E5-01)
        assertTrue(DataTableFilterUtil.filterByTaxId("AÑB850101AB6", "añb850101ab6", es));
        assertTrue(DataTableFilterUtil.filterByTaxId("AÑB850101AB6", "añb-850101-ab6", es));
        assertTrue(DataTableFilterUtil.filterByTaxId("añb-850101-ab6", "AÑB850101AB6", es));
        assertTrue(DataTableFilterUtil.filterByTaxId("AÑB850101AB6", "ñb85", es));
        assertFalse(DataTableFilterUtil.filterByTaxId("AÑB850101AB6", "ANB850101AB6", es));

        // Solo separadores -> delega en comparación literal filterBy
        assertTrue(DataTableFilterUtil.filterByTaxId("30-50000001-1", "-", es));
        assertFalse(DataTableFilterUtil.filterByTaxId("30500000011", "-", es));
        assertTrue(DataTableFilterUtil.filterByTaxId(cnpj, "/", es));
        assertFalse(DataTableFilterUtil.filterByTaxId("30-50000001-1", "/", es));

        // Seguridad bajo Locale turco: 'i' pasa a 'I' ASCII (no a 'İ') incluso con Locale.getDefault() = tr-TR
        Locale prev = Locale.getDefault();
        Locale.setDefault(tr);
        try {
            assertTrue(DataTableFilterUtil.filterByTaxId("IT-12345678901", "it12345678901", tr));
            assertTrue(DataTableFilterUtil.filterByTaxId("it.12345678901", "IT12345678901", null));
            assertFalse(DataTableFilterUtil.filterByTaxId("IT-12345678901", "\u0130T12345678901", tr));
        } finally {
            Locale.setDefault(prev);
        }
    }
}
