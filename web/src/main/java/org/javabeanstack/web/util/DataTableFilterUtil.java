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
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.Locale;
import java.util.function.Function;
import java.util.regex.Pattern;
import org.javabeanstack.taxid.TaxIds;
import org.javabeanstack.util.Fn;
import org.javabeanstack.util.IRegionalFormat;
import org.javabeanstack.util.LocalDates;

/**
 * Utilitario transversal de filtrado en memoria para columnas de grillas
 * PrimeFaces no-lazy ({@code filterFunction}).
 *
 * <p>Corrige el filtrado de celdas {@code null} cuando el filtro no está vacío,
 * evalúa fechas usando el formateador regional suministrado y permite buscar
 * números ({@link BigDecimal} y {@link Number}) por subcadena tanto en su
 * representación plana como en su formato regional con separadores.</p>
 *
 * @author Jorge Enciso
 */
public final class DataTableFilterUtil {

    private DataTableFilterUtil() {
    }

    /**
     * Evalúa si el valor de una celda coincide con el filtro ingresado usando
     * el {@link Locale} indicado y los formatos de respaldo por defecto.
     *
     * @param value valor de la celda (puede ser {@code null}).
     * @param filter valor ingresado en el filtro de la columna.
     * @param locale configuración regional de la vista, o {@code null}.
     * @return {@code true} si la fila debe conservarse; {@code false} si no coincide.
     */
    public static boolean filterBy(Object value, Object filter, Locale locale) {
        return filterBy(value, filter, locale, null, null);
    }

    /**
     * Evalúa si el valor de una celda coincide con el filtro ingresado aplicando
     * el {@link IRegionalFormat} efectivo para fechas y números.
     *
     * @param value valor de la celda (puede ser {@code null}).
     * @param filter valor ingresado en el filtro de la columna.
     * @param locale configuración regional explícita, o {@code null} para usar
     * la de {@code regionalFormat}.
     * @param regionalFormat formato regional efectivo de la sesión/vista, o
     * {@code null}.
     * @return {@code true} si la fila debe conservarse; {@code false} si no coincide.
     */
    public static boolean filterBy(Object value, Object filter, Locale locale,
            IRegionalFormat regionalFormat) {
        Function<Object, String> dateFmt = (regionalFormat != null) ? regionalFormat::formatDate : null;
        return filterBy(value, filter, locale, dateFmt, regionalFormat);
    }

    /**
     * Evalúa si el valor de una celda coincide con el filtro ingresado usando
     * un formateador explícito para columnas temporales.
     *
     * @param value valor de la celda (puede ser {@code null}).
     * @param filter valor ingresado en el filtro de la columna.
     * @param locale configuración regional de la vista, o {@code null}.
     * @param dateFormatter función de formateo para fechas, o {@code null}.
     * @return {@code true} si la fila debe conservarse; {@code false} si no coincide.
     */
    public static boolean filterBy(Object value, Object filter, Locale locale,
            Function<Object, String> dateFormatter) {
        return filterBy(value, filter, locale, dateFormatter, null);
    }

    /**
     * Evalúa si el valor de una celda coincide con el filtro ingresado
     * combinando un formateador explícito de fechas y un
     * {@link IRegionalFormat} opcional para números y {@link Locale}.
     *
     * @param value valor de la celda (puede ser {@code null}).
     * @param filter valor ingresado en el filtro de la columna.
     * @param locale configuración regional explícita, o {@code null}.
     * @param dateFormatter función de formateo para fechas, o {@code null}.
     * @param regionalFormat formato regional efectivo, o {@code null}.
     * @return {@code true} si la fila debe conservarse; {@code false} si no coincide.
     */
    public static boolean filterBy(Object value, Object filter, Locale locale,
            Function<Object, String> dateFormatter, IRegionalFormat regionalFormat) {
        if (filter == null) {
            return true;
        }
        String filterText = filter.toString().trim();
        if (filterText.isEmpty()) {
            return true;
        }
        if (value == null) {
            return false;
        }
        Locale loc = resolveLocale(locale, regionalFormat);
        String filterLower = filterText.toLowerCase(loc);

        if (isDateValue(value)) {
            return matchesDate(value, filterLower, loc, dateFormatter, regionalFormat);
        }
        if (value instanceof Number number) {
            return matchesNumber(number, filterLower, loc, regionalFormat);
        }
        return value.toString().toLowerCase(loc).contains(filterLower);
    }

    /**
     * Evalúa si el identificador fiscal de una celda coincide con el filtro
     * ingresado ignorando los separadores ({@code '-'}, {@code '.'}, {@code '/'}
     * y espacios) y las diferencias entre mayúsculas y minúsculas (incluidas
     * letras no ASCII como {@code ñ}/{@code Ñ}), independientemente del
     * {@link Locale} activo. Si el filtro solo contiene separadores y su forma
     * compacta queda vacía, delega en la comparación literal
     * {@link #filterBy(Object, Object, Locale)}.
     *
     * @param value valor de la celda (puede ser {@code null}).
     * @param filter valor ingresado en el filtro de la columna.
     * @param locale configuración regional de la vista, o {@code null}.
     * @return {@code true} si la fila debe conservarse; {@code false} si no coincide.
     */
    public static boolean filterByTaxId(Object value, Object filter, Locale locale) {
        if (filter == null) {
            return true;
        }
        String filterText = filter.toString().trim();
        if (filterText.isEmpty()) {
            return true;
        }
        if (value == null) {
            return false;
        }
        String compactFilter = TaxIds.compact(filterText);
        if (compactFilter == null || compactFilter.isEmpty()) {
            return filterBy(value, filter, locale);
        }
        String compactValue = TaxIds.compact(value.toString());
        return compactValue != null
                && compactValue.toUpperCase(Locale.ROOT).contains(compactFilter.toUpperCase(Locale.ROOT));
    }

    private static boolean isDateValue(Object value) {
        return value instanceof LocalDateTime
                || value instanceof LocalDate
                || (value instanceof Date && !(value instanceof Time));
    }

    private static Locale resolveLocale(Locale locale, IRegionalFormat regionalFormat) {
        if (locale != null) {
            return locale;
        }
        if (regionalFormat != null && regionalFormat.getLocale() != null) {
            return regionalFormat.getLocale();
        }
        return Locale.getDefault();
    }

    private static boolean matchesDate(Object value, String filterLower, Locale loc,
            Function<Object, String> dateFormatter, IRegionalFormat regionalFormat) {
        if (dateFormatter != null) {
            String formatted = Fn.nvl(dateFormatter.apply(value), "");
            return formatted.toLowerCase(loc).contains(filterLower);
        }
        if (regionalFormat != null) {
            String formatted = Fn.nvl(regionalFormat.formatDate(value), "");
            return formatted.toLowerCase(loc).contains(filterLower);
        }
        String dmy = LocalDates.format(value, LocalDates.formatter("dd/MM/yyyy", loc), false, false);
        if (dmy.toLowerCase(loc).contains(filterLower)) {
            return true;
        }
        String iso = LocalDates.format(value, DateTimeFormatter.ISO_LOCAL_DATE, false, false);
        return iso.toLowerCase(loc).contains(filterLower);
    }

    private static boolean matchesNumber(Number number, String filterLower, Locale loc,
            IRegionalFormat regionalFormat) {
        String plain = (number instanceof BigDecimal bd) ? bd.toPlainString() : number.toString();
        String plainLower = plain.toLowerCase(loc);
        if (plainLower.contains(filterLower)) {
            return true;
        }
        if (number instanceof BigDecimal bd) {
            String strippedPlain = bd.stripTrailingZeros().toPlainString().toLowerCase(loc);
            if (strippedPlain.contains(filterLower)) {
                return true;
            }
        }
        if (regionalFormat != null) {
            String formatted = formatNumberForFilter(number, regionalFormat);
            if (formatted.toLowerCase(loc).contains(filterLower)) {
                return true;
            }
        }
        if (filterLower.matches("^[+-]?\\d{1,3}(?:[.,]\\d{3})+$")) {
            String ungroupedFilter = filterLower.replace(".", "").replace(",", "");
            if (plainLower.contains(ungroupedFilter)) {
                return true;
            }
        }
        return false;
    }

    private static String formatNumberForFilter(Number number, IRegionalFormat regionalFormat) {
        if (number instanceof BigDecimal bd) {
            int scale = Math.max(0, bd.scale());
            String pattern = scale > 0 ? "#,##0." + "0".repeat(scale) : "#,##0";
            return regionalFormat.formatNumber(bd, pattern);
        }
        if (number instanceof Double || number instanceof Float) {
            return regionalFormat.formatNumber(number, "#,##0.######");
        }
        return regionalFormat.formatNumber(number, "#,##0");
    }

    /**
     * Normaliza un texto numérico ingresado en un filtro de columna a notación
     * estándar Java (sin separadores de miles y con punto decimal), respetando
     * los símbolos de {@code regionalFormat} cuando está disponible.
     *
     * @param raw texto numérico ingresado.
     * @param regionalFormat formato regional efectivo, o {@code null}.
     * @param integerOnly {@code true} si la columna destino solo admite enteros.
     * @return texto normalizado apto para {@code Long.valueOf} /
     * {@code new BigDecimal}, o {@code null} si el formato es inválido.
     */
    public static String normalizeNumericText(String raw, IRegionalFormat regionalFormat,
            boolean integerOnly) {
        if (raw == null) {
            return null;
        }
        String text = raw.trim().replace("\u00A0", "").replace("\u202F", "");
        if (text.isEmpty()) {
            return null;
        }
        DecimalFormatSymbols syms = (regionalFormat != null)
                ? regionalFormat.getDecimalFormatSymbols() : null;
        if (syms == null) {
            return text;
        }
        char dec = syms.getDecimalSeparator();
        char grp = syms.getGroupingSeparator();
        int firstDec = text.indexOf(dec);
        if (firstDec >= 0) {
            if (integerOnly || text.indexOf(dec, firstDec + 1) >= 0) {
                return null;
            }
            String intPart = text.substring(0, firstDec);
            String fracPart = text.substring(firstDec + 1);
            if (grp != dec && intPart.indexOf(grp) >= 0) {
                if (!matchesGroupedInteger(intPart, grp)) {
                    return null;
                }
                intPart = intPart.replace(String.valueOf(grp), "");
            }
            return intPart + "." + fracPart;
        }
        if (text.indexOf(grp) >= 0) {
            if (matchesGroupedInteger(text, grp)) {
                return text.replace(String.valueOf(grp), "");
            }
            if (integerOnly || grp != '.') {
                return null;
            }
        }
        return text;
    }

    /**
     * Intenta convertir de forma tolerante un valor de filtro a
     * {@link BigDecimal} respetando los separadores regionales de
     * {@code regionalFormat}, sin lanzar excepción si el texto es parcial o
     * inválido.
     *
     * @param filterValue valor crudo del filtro.
     * @param regionalFormat formato regional efectivo, o {@code null}.
     * @return {@link BigDecimal} resultante, o {@code null} si no es convertible.
     */
    public static BigDecimal tryParseDecimal(Object filterValue, IRegionalFormat regionalFormat) {
        if (filterValue == null) {
            return null;
        }
        if (filterValue instanceof BigDecimal bd) {
            return bd;
        }
        if (filterValue instanceof Number num) {
            return new BigDecimal(num.toString());
        }
        String norm = normalizeNumericText(filterValue.toString(), regionalFormat, false);
        if (norm == null) {
            return null;
        }
        try {
            return new BigDecimal(norm);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static boolean matchesGroupedInteger(String value, char groupingSeparator) {
        String quoted = Pattern.quote(String.valueOf(groupingSeparator));
        return value.matches("^[+-]?\\d{1,3}(?:" + quoted + "\\d{3})+$");
    }
}
