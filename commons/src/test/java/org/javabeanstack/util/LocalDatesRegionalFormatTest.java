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
import java.sql.Time;
import java.sql.Timestamp;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Locale;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas unitarias de las utilidades regionales comunes en {@link LocalDates},
 * {@link Dates}, {@link Fn} e {@link IRegionalFormat}.
 */
class LocalDatesRegionalFormatTest {

    @Test
    @DisplayName("LocalDates.toString y Dates.toString son null-safe y respetan Locale")
    void nullSafeToStringYLocale() {
        assertEquals("", LocalDates.toString((LocalDate) null, "dd/MM/yyyy"));
        assertEquals("", LocalDates.toString((LocalDateTime) null, "dd/MM/yyyy HH:mm:ss"));
        assertEquals("", LocalDates.toString((LocalDate) null, DateTimeFormatter.ISO_LOCAL_DATE));
        assertEquals("", LocalDates.toString((LocalDateTime) null, DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        assertEquals("", LocalDates.toString((LocalTime) null, DateTimeFormatter.ISO_LOCAL_TIME));
        assertEquals("", LocalDates.toString(LocalDate.of(2026, 12, 25), ""));
        assertEquals("", Dates.toString((Date) null, "dd/MM/yyyy"));
        assertEquals("", Dates.toString((Object) null, "dd/MM/yyyy", Locale.US));

        LocalDateTime ldt = LocalDateTime.of(2026, 12, 25, 14, 35, 9);
        assertEquals("12/25/2026 02:35 PM", LocalDates.toString(ldt, "MM/dd/yyyy hh:mm a", Locale.US));
    }

    @Test
    @DisplayName("LocalDates.formatter reutiliza instancia inmutable cacheada para (pattern, locale)")
    void formatterCacheaInstancias() {
        DateTimeFormatter f1 = LocalDates.formatter("dd/MM/yyyy", Locale.US);
        DateTimeFormatter f2 = LocalDates.formatter("dd/MM/yyyy", Locale.US);
        assertSame(f1, f2);
    }

    @Test
    @DisplayName("LocalDates.format formatea polimórficamente todos los tipos temporales de Java y JDBC")
    void formatPolimorficoTemporal() {
        LocalDate ld = LocalDate.of(2026, 12, 25);
        LocalDateTime ldt = LocalDateTime.of(2026, 12, 25, 14, 35, 9);
        LocalTime lt = LocalTime.of(14, 35, 9);
        java.sql.Date sqlDate = java.sql.Date.valueOf(ld);
        Time sqlTime = Time.valueOf(lt);
        Timestamp ts = Timestamp.valueOf(ldt);
        Date utilDate = Date.from(ldt.atZone(ZoneId.systemDefault()).toInstant());

        assertEquals("", LocalDates.format(null, "dd/MM/yyyy", Locale.US));
        assertEquals("", LocalDates.format("   ", "dd/MM/yyyy", Locale.US));
        assertEquals("ya formateado", LocalDates.format("ya formateado", "dd/MM/yyyy", Locale.US));
        assertEquals("12/25/2026", LocalDates.format(ld, "MM/dd/yyyy", Locale.US));
        assertEquals("12/25/2026 12:00 AM", LocalDates.format(sqlDate, "MM/dd/yyyy hh:mm a", Locale.US));
        assertEquals("02:35 PM", LocalDates.format(lt, "hh:mm a", Locale.US));
        assertEquals("14:35:09", LocalDates.format(sqlTime, "HH:mm:ss", Locale.US));
        assertEquals("2026-12-25 14:35", LocalDates.format(ts, "yyyy-MM-dd HH:mm", Locale.US));
        assertEquals("25/12/2026 14:35:09", LocalDates.format(utilDate, "dd/MM/yyyy HH:mm:ss", Locale.of("es", "PY")));
        assertThrows(IllegalArgumentException.class, () -> LocalDates.format(42, "dd/MM/yyyy", Locale.US));
    }

    @Test
    @DisplayName("LocalDates.parseFlexible y tryParseFlexible soportan 24h, 12h AM/PM y espacios CLDR español")
    void parseFlexible24h12hEspanol() {
        Locale esPy = Locale.of("es", "PY");
        assertNull(LocalDates.parseFlexible("  ", "dd/MM/yyyy", esPy));
        assertEquals(LocalDateTime.of(2026, 12, 25, 0, 0),
                LocalDates.parseFlexible("12/25/2026", "MM/dd/yyyy", Locale.US));
        assertEquals(LocalDateTime.of(2026, 12, 25, 14, 35, 0),
                LocalDates.parseFlexible("12/25/2026 02:35 pm", "MM/dd/yyyy hh:mm a", Locale.US));
        assertEquals(LocalDateTime.of(2026, 12, 25, 14, 35, 9),
                LocalDates.parseFlexible("25/12/2026 02:35:09 p. m.", "dd/MM/yyyy hh:mm:ss a", esPy));
        assertNull(LocalDates.tryParseFlexible("fecha-invalida", "dd/MM/yyyy", esPy));

        assertTrue(LocalDates.hasTimeToken("HH:mm"));
        assertFalse(LocalDates.hasTimeToken("dd/MM/yyyy 'hora'"));
        assertTrue(LocalDates.hasDateToken("dd/MM/yyyy"));
        assertFalse(LocalDates.hasDateToken("HH:mm:ss"));
    }

    @Test
    @DisplayName("Fn.formatByteSize y Fn.formatStringMask respetan símbolos, agrupación y decimales")
    void formatByteSizeYStringMask() {
        DecimalFormatSymbols py = new DecimalFormatSymbols();
        py.setDecimalSeparator(',');
        py.setGroupingSeparator('.');
        DecimalFormatSymbols bo = new DecimalFormatSymbols();
        bo.setDecimalSeparator('.');
        bo.setGroupingSeparator('\'');

        assertEquals("", Fn.formatByteSize(null, py, 2));
        assertEquals("", Fn.formatByteSize(-1L, py, 2));
        assertEquals("512 B", Fn.formatByteSize(512L, py, 2));
        assertEquals("1,5 KB", Fn.formatByteSize(1536L, py, 2));
        assertEquals("1,50 MB", Fn.formatByteSize(1536L * 1024L, py, 2));
        assertEquals("1.5 MB", Fn.formatByteSize(1536L * 1024L, bo, 1));
        assertEquals("1'024.0 KB", Fn.formatByteSize(1024L * 1024L - 1L, bo, true, 1, 1));
        assertEquals("340 KB", Fn.formatByteSize(340L * 1024L, bo, true, 0, 1));

        assertEquals("001-002-0000123", Fn.formatStringMask("0010020000123", "###-###-#######"));
        assertEquals("", Fn.formatStringMask("", "###-###"));
    }

    @Test
    @DisplayName("IRegionalFormat provee formateadores por defecto coherentes")
    void contratoIRegionalFormat() {
        IRegionalFormat fmt = new IRegionalFormat() {
            @Override
            public Locale getLocale() {
                return Locale.US;
            }

            @Override
            public String getDatePattern() {
                return "MM/dd/yyyy";
            }

            @Override
            public String getTimePattern() {
                return "hh:mm a";
            }

            @Override
            public String getDateTimePattern() {
                return "MM/dd/yyyy hh:mm a";
            }

            @Override
            public DecimalFormatSymbols getDecimalFormatSymbols() {
                return DecimalFormatSymbols.getInstance(Locale.US);
            }

            @Override
            public boolean isGroupingUsed() {
                return true;
            }
        };

        LocalDateTime dt = LocalDateTime.of(2026, 12, 25, 14, 35, 0);
        assertEquals("12/25/2026", fmt.formatDate(dt));
        assertEquals("02:35 PM", fmt.formatTime(dt));
        assertEquals("12/25/2026 02:35 PM", fmt.formatDateTime(dt));
        assertEquals("12,345.50", fmt.formatNumber(new BigDecimal("12345.5"), "#,##0.00"));
    }
}
