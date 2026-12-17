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

import java.sql.Time;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoField;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.UnsupportedTemporalTypeException;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;


/**
 * Funciones wrapper que facilitan el manejo de variables Date
 *
 * @author Jorge Enciso
 */
public class LocalDates {

    private static final int MAX_FORMATTER_CACHE = 256;
    private static final Pattern SPANISH_AMPM_SPACE = Pattern.compile("(?i)\\b([ap])\\.[\\u0020\\u202F]+m\\.");

    private record FormatterKey(String pattern, Locale locale) {
    }

    private static final ConcurrentHashMap<FormatterKey, DateTimeFormatter> FORMATTER_CACHE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<FormatterKey, DateTimeFormatter> FLEXIBLE_PARSER_CACHE = new ConcurrentHashMap<>();

    private LocalDates() {
    }

    /**
     * Obtiene un {@link DateTimeFormatter} inmutable y thread-safe para el
     * patrón y el {@link Locale} indicados, reutilizando instancias cacheadas.
     *
     * @param pattern patrón de {@link DateTimeFormatter}.
     * @param locale locale efectivo (si es {@code null}, usa {@link Locale#getDefault()}).
     * @return instancia de {@link DateTimeFormatter}.
     */
    public static DateTimeFormatter formatter(String pattern, Locale locale) {
        Locale loc = (locale != null) ? locale : Locale.getDefault();
        FormatterKey key = new FormatterKey(pattern, loc);
        DateTimeFormatter cached = FORMATTER_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        DateTimeFormatter created = DateTimeFormatter.ofPattern(pattern, loc);
        if (FORMATTER_CACHE.size() < MAX_FORMATTER_CACHE) {
            DateTimeFormatter prev = FORMATTER_CACHE.putIfAbsent(key, created);
            return prev != null ? prev : created;
        }
        return created;
    }

    /**
     * Obtiene un {@link DateTimeFormatter} flexible (case-insensitive, con
     * valores por omisión para segundos y era, {@link ResolverStyle#SMART})
     * para parsear entradas regionales de fecha y hora (24h o 12h AM/PM).
     *
     * @param pattern patrón de fecha u hora.
     * @param locale locale efectivo (si es {@code null}, usa {@link Locale#getDefault()}).
     * @return instancia de {@link DateTimeFormatter}.
     */
    public static DateTimeFormatter flexibleParser(String pattern, Locale locale) {
        Locale loc = (locale != null) ? locale : Locale.getDefault();
        FormatterKey key = new FormatterKey(pattern, loc);
        DateTimeFormatter cached = FLEXIBLE_PARSER_CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        DateTimeFormatter created = new DateTimeFormatterBuilder()
                .parseCaseInsensitive()
                .appendPattern(pattern)
                .parseDefaulting(ChronoField.SECOND_OF_MINUTE, 0)
                .parseDefaulting(ChronoField.ERA, 1)
                .toFormatter(loc)
                .withResolverStyle(ResolverStyle.SMART);
        if (FLEXIBLE_PARSER_CACHE.size() < MAX_FORMATTER_CACHE) {
            DateTimeFormatter prev = FLEXIBLE_PARSER_CACHE.putIfAbsent(key, created);
            return prev != null ? prev : created;
        }
        return created;
    }

    /**
     * Convierte una cadena a una fecha
     *
     * @param dateString
     * @return un dato fecha resultante de los parámetros introducidos.
     */
    public static LocalDate toDate(String dateString) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        return toDate(dateString, formatter);
    }

    
    
    /**
     * Convierte una cadena a una fecha
     *
     * @param dateString
     * @param format ejemplo dd/MM/yyyy
     * @return un dato fecha resultante de los parámetros introducidos.
     */
    public static LocalDate toDate(String dateString, String format) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(format);
        return toDate(dateString, formatter);
    }

    /**
     * Convierte una fecha hora a una fecha
     *
     * @param dateTime
     * @return un dato fecha resultante de los parámetros introducidos.
     */
    public static LocalDate toDate(LocalDateTime dateTime) {
        LocalDate result = dateTime.toLocalDate();
        return result;
    }

    /**
     * Convierte una cadena a una fecha
     *
     * @param dateString
     * @param formatter
     * @return un dato fecha resultante de los parámetros introducidos.
     */
    public static LocalDate toDate(String dateString, DateTimeFormatter formatter) {
        return LocalDate.parse(dateString, formatter);
    }

    /**
     * Convierte una cadena a una fecha y hora
     *
     * @param dateString
     * @return un dato fecha resultante de los parámetros introducidos.
     */
    public static LocalDateTime toDateTime(String dateString) {
        if (dateString.length() <= 10){
            dateString += " 00:00:00";
        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        return toDateTime(dateString, formatter);
    }

    /**
     * Convierte una cadena a una fecha y hora
     *
     * @param dateString
     * @param format
     * @return un dato fecha resultante de los parámetros introducidos.
     */
    public static LocalDateTime toDateTime(String dateString, String format) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(format);
        return toDateTime(dateString, formatter);
    }
    
    /**
     * Convierte una cadena a una fecha
     *
     * @param dateString
     * @param formatter
     * @return un dato fecha resultante de los parámetros introducidos.
     */
    public static LocalDateTime toDateTime(String dateString, DateTimeFormatter formatter) {
        return LocalDateTime.parse(dateString, formatter);
    }

    /**
     * Convierte un {@link Date} a {@link LocalDateTime}.
     *
     * @param date fecha a convertir.
     * @return fecha y hora equivalente.
     */
    public static LocalDateTime toDateTime(Date date) {
        return LocalDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault());
    }
    
    
    /**
     * Convierte una fecha a variable de cadena, según formato deseado.
     * Devuelve {@code ""} si {@code date} o {@code formatter} es nulo.
     *
     * @param date fecha a formatear, o nula.
     * @param formatter formateador.
     * @return string con el formato deseado, o cadena vacía.
     */
    public static String toString(LocalDate date, DateTimeFormatter formatter) {
        if (date == null || formatter == null) {
            return "";
        }
        return date.format(formatter);
    }

    /**
     * Convierte una fecha y hora a variable de cadena, según formato deseado.
     * Devuelve {@code ""} si {@code dateTime} o {@code formatter} es nulo.
     *
     * @param dateTime fecha y hora a formatear, o nula.
     * @param formatter formateador.
     * @return string con el formato deseado, o cadena vacía.
     */
    public static String toString(LocalDateTime dateTime, DateTimeFormatter formatter) {
        if (dateTime == null || formatter == null) {
            return "";
        }
        return dateTime.format(formatter);
    }

    /**
     * Convierte una hora a variable de cadena, según formato deseado.
     * Devuelve {@code ""} si {@code time} o {@code formatter} es nulo.
     *
     * @param time hora a formatear, o nula.
     * @param formatter formateador.
     * @return string con el formato deseado, o cadena vacía.
     */
    public static String toString(LocalTime time, DateTimeFormatter formatter) {
        if (time == null || formatter == null) {
            return "";
        }
        return time.format(formatter);
    }

    /**
     * Convierte una fecha a variable de cadena, según formato deseado.
     * Devuelve {@code ""} si {@code date} o {@code format} es nulo o vacío.
     *
     * @param date fecha a formatear, o nula.
     * @param format ejemplo {@code dd/MM/yyyy}.
     * @return string con el formato deseado, o cadena vacía.
     */
    public static String toString(LocalDate date, String format) {
        return toString(date, format, null);
    }

    /**
     * Convierte una fecha a variable de cadena con el patrón y {@link Locale}
     * indicados. Devuelve {@code ""} si {@code date} o {@code format} es nulo o vacío.
     *
     * @param date fecha a formatear, o nula.
     * @param format patrón de formato.
     * @param locale locale efectivo, o {@code null} para el predeterminado.
     * @return string con el formato deseado, o cadena vacía.
     */
    public static String toString(LocalDate date, String format, Locale locale) {
        if (date == null || format == null || format.isBlank()) {
            return "";
        }
        return date.format(formatter(format, locale));
    }

    /**
     * Convierte una fecha y hora a variable de cadena, según formato deseado.
     * Devuelve {@code ""} si {@code dateTime} o {@code format} es nulo o vacío.
     *
     * @param dateTime fecha y hora a formatear, o nula.
     * @param format ejemplo {@code dd/MM/yyyy}.
     * @return string con el formato deseado, o cadena vacía.
     */
    public static String toString(LocalDateTime dateTime, String format) {
        return toString(dateTime, format, null);
    }

    /**
     * Convierte una fecha y hora a variable de cadena con el patrón y
     * {@link Locale} indicados. Devuelve {@code ""} si {@code dateTime} o
     * {@code format} es nulo o vacío.
     *
     * @param dateTime fecha y hora a formatear, o nula.
     * @param format patrón de formato.
     * @param locale locale efectivo, o {@code null} para el predeterminado.
     * @return string con el formato deseado, o cadena vacía.
     */
    public static String toString(LocalDateTime dateTime, String format, Locale locale) {
        if (dateTime == null || format == null || format.isBlank()) {
            return "";
        }
        return dateTime.format(formatter(format, locale));
    }

    /**
     * Formatea cualquier objeto temporal ({@link LocalDateTime},
     * {@link LocalDate}, {@link LocalTime}, {@link java.sql.Date},
     * {@link Time}, {@link Timestamp}, {@link Date} o {@link TemporalAccessor})
     * con el patrón y {@link Locale} indicados. Devuelve {@code ""} si
     * {@code temporal} o {@code pattern} es nulo o blanco.
     *
     * @param temporal objeto temporal, texto o nulo.
     * @param pattern patrón de {@link DateTimeFormatter}.
     * @param locale locale efectivo, o {@code null} para el predeterminado.
     * @return texto formateado, o cadena vacía.
     */
    public static String format(Object temporal, String pattern, Locale locale) {
        if (temporal == null || pattern == null || pattern.isBlank()) {
            return "";
        }
        boolean requiresTime = hasTimeToken(pattern);
        boolean timeOnly = requiresTime && !hasDateToken(pattern);
        return format(temporal, formatter(pattern, locale), requiresTime, timeOnly);
    }

    /**
     * Formatea cualquier objeto temporal con el {@link DateTimeFormatter}
     * indicado, resolviendo automáticamente objetos sin componente horario o de
     * fecha cuando el formateador lo requiere. Devuelve {@code ""} si
     * {@code temporal} o {@code formatter} es nulo.
     *
     * @param temporal objeto temporal, texto o nulo.
     * @param formatter formateador.
     * @return texto formateado, o cadena vacía.
     */
    public static String format(Object temporal, DateTimeFormatter formatter) {
        if (temporal == null || formatter == null) {
            return "";
        }
        if (temporal instanceof LocalDate ld) {
            try {
                return formatter.format(ld);
            } catch (UnsupportedTemporalTypeException ex) {
                return formatter.format(ld.atStartOfDay());
            }
        }
        if (temporal instanceof java.sql.Date sqlDate) {
            LocalDate ld = sqlDate.toLocalDate();
            try {
                return formatter.format(ld);
            } catch (UnsupportedTemporalTypeException ex) {
                return formatter.format(ld.atStartOfDay());
            }
        }
        if (temporal instanceof LocalTime lt) {
            try {
                return formatter.format(lt);
            } catch (UnsupportedTemporalTypeException ex) {
                return formatter.format(LocalDate.ofEpochDay(0).atTime(lt));
            }
        }
        if (temporal instanceof Time sqlTime) {
            LocalTime lt = sqlTime.toLocalTime();
            try {
                return formatter.format(lt);
            } catch (UnsupportedTemporalTypeException ex) {
                return formatter.format(LocalDate.ofEpochDay(0).atTime(lt));
            }
        }
        return format(temporal, formatter, false, false);
    }

    /**
     * Formatea cualquier objeto temporal ({@link LocalDateTime},
     * {@link LocalDate}, {@link LocalTime}, {@link java.sql.Date},
     * {@link Time}, {@link Timestamp}, {@link Date}, {@link TemporalAccessor}
     * o {@link String} ya formateado) en un único punto común.
     *
     * @param value valor temporal, texto o nulo.
     * @param formatter formateador a aplicar.
     * @param requiresTime {@code true} si el patrón incluye campos de hora.
     * @param timeOnly {@code true} si el patrón es exclusivamente de hora.
     * @return texto formateado, o cadena vacía si {@code value} es nulo o blanco.
     * @throws IllegalArgumentException si {@code value} no es un tipo temporal soportado.
     */
    public static String format(Object value, DateTimeFormatter formatter,
            boolean requiresTime, boolean timeOnly) {
        if (value == null || formatter == null) {
            return "";
        }
        if (value instanceof String text) {
            return text.isBlank() ? "" : text;
        }
        if (value instanceof LocalDateTime ldt) {
            return formatter.format(ldt);
        }
        if (value instanceof LocalDate ld) {
            return requiresTime ? formatter.format(ld.atStartOfDay()) : formatter.format(ld);
        }
        if (value instanceof LocalTime lt) {
            return timeOnly ? formatter.format(lt) : formatter.format(LocalDate.ofEpochDay(0).atTime(lt));
        }
        if (value instanceof java.sql.Date sqlDate) {
            // java.sql.Date.toInstant() lanza UnsupportedOperationException
            LocalDate ld = sqlDate.toLocalDate();
            return requiresTime ? formatter.format(ld.atStartOfDay()) : formatter.format(ld);
        }
        if (value instanceof Timestamp ts) {
            return formatter.format(ts.toLocalDateTime());
        }
        if (value instanceof Time sqlTime) {
            // java.sql.Time.toInstant() lanza UnsupportedOperationException
            LocalTime lt = sqlTime.toLocalTime();
            return timeOnly ? formatter.format(lt) : formatter.format(LocalDate.ofEpochDay(0).atTime(lt));
        }
        if (value instanceof Date utilDate) {
            LocalDateTime ldt = Instant.ofEpochMilli(utilDate.getTime())
                    .atZone(ZoneId.systemDefault())
                    .toLocalDateTime();
            return formatter.format(ldt);
        }
        if (value instanceof TemporalAccessor ta) {
            return formatter.format(ta);
        }
        throw new IllegalArgumentException("Tipo temporal no soportado: " + value.getClass().getName());
    }

    /**
     * Parsea una cadena de fecha o fecha-hora según {@code pattern} y
     * {@code locale} de forma flexible (case-insensitive, normalizando espacios
     * {@code a. m.}/{@code p. m.} de CLDR en español y completando las 00:00:00
     * cuando el patrón es solo de fecha).
     *
     * @param text texto a parsear.
     * @param pattern patrón de fecha o fecha-hora.
     * @param locale locale efectivo, o {@code null} para el predeterminado.
     * @return {@link LocalDateTime} resultante, o {@code null} si {@code text} es nulo/blanco.
     */
    public static LocalDateTime parseFlexible(String text, String pattern, Locale locale) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        String pat = (pattern == null || pattern.isBlank()) ? "dd/MM/yyyy" : pattern.trim();
        Locale loc = (locale != null) ? locale : Locale.getDefault();
        String normalized = normalizeSpanishAmPm(text.trim(), pat, loc);
        DateTimeFormatter fmt = flexibleParser(pat, loc);
        if (hasTimeToken(pat)) {
            return LocalDateTime.parse(normalized, fmt);
        }
        return LocalDate.parse(normalized, fmt).atStartOfDay();
    }

    /**
     * Variante tolerante de {@link #parseFlexible(String, String, Locale)} que
     * devuelve {@code null} si el texto o el patrón no coinciden en lugar de
     * lanzar excepción.
     *
     * @param text texto a parsear.
     * @param pattern patrón de fecha o fecha-hora.
     * @param locale locale efectivo, o {@code null}.
     * @return {@link LocalDateTime} parseado, o {@code null} si no coincide.
     */
    public static LocalDateTime tryParseFlexible(String text, String pattern, Locale locale) {
        if (text == null || text.trim().isEmpty() || pattern == null || pattern.isBlank()) {
            return null;
        }
        try {
            return parseFlexible(text, pattern, locale);
        } catch (DateTimeParseException | IllegalArgumentException ex) {
            return null;
        }
    }

    /**
     * Normaliza espacios ASCII ({@code U+0020}) o finos ({@code U+202F}) en los
     * marcadores españoles {@code "a. m."} / {@code "p. m."} hacia {@code U+00A0},
     * que es el espacio emitido por CLDR en JDK 25 para locales {@code es*}.
     *
     * @param text texto de entrada.
     * @param pattern patrón de fecha/hora.
     * @param locale locale efectivo.
     * @return texto normalizado.
     */
    public static String normalizeSpanishAmPm(String text, String pattern, Locale locale) {
        if (text == null || locale == null || !"es".equalsIgnoreCase(locale.getLanguage()) || !hasAmPmToken(pattern)) {
            return text;
        }
        return SPANISH_AMPM_SPACE.matcher(text).replaceAll("$1.\u00A0m.");
    }

    /**
     * Indica si {@code pattern} contiene algún símbolo de hora fuera de
     * literales entre comillas simples ({@code H, h, K, k, m, s, a}).
     *
     * @param pattern patrón a inspeccionar.
     * @return {@code true} si contiene tokens de hora.
     */
    public static boolean hasTimeToken(String pattern) {
        if (pattern == null) {
            return false;
        }
        boolean enLiteral = false;
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c == '\'') {
                enLiteral = !enLiteral;
            } else if (!enLiteral
                    && (c == 'H' || c == 'h' || c == 'K' || c == 'k' || c == 'm' || c == 's' || c == 'a')) {
                return true;
            }
        }
        return false;
    }

    /**
     * Indica si {@code pattern} contiene algún símbolo de fecha fuera de
     * literales entre comillas simples.
     *
     * @param pattern patrón a inspeccionar.
     * @return {@code true} si contiene tokens de fecha.
     */
    public static boolean hasDateToken(String pattern) {
        if (pattern == null) {
            return false;
        }
        boolean enLiteral = false;
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c == '\'') {
                enLiteral = !enLiteral;
            } else if (!enLiteral
                    && (c == 'y' || c == 'u' || c == 'Y' || c == 'M' || c == 'L'
                    || c == 'd' || c == 'D' || c == 'E' || c == 'e' || c == 'c')) {
                return true;
            }
        }
        return false;
    }

    /**
     * Indica si {@code pattern} contiene el marcador AM/PM ({@code 'a'}) fuera
     * de literales entre comillas simples.
     *
     * @param pattern patrón a inspeccionar.
     * @return {@code true} si contiene el símbolo {@code a}.
     */
    public static boolean hasAmPmToken(String pattern) {
        if (pattern == null) {
            return false;
        }
        boolean enLiteral = false;
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c == '\'') {
                enLiteral = !enLiteral;
            } else if (!enLiteral && c == 'a') {
                return true;
            }
        }
        return false;
    }
    
    /**
     * Devuelve una variable Date con la fecha y hora del momento
     *
     * @return fecha y hora de ahora.
     */
    public static LocalDateTime now() {
        return LocalDateTime.now();
    }

    /**
     * Devuelve una variable Date con el valor de la fecha del día
     *
     * @return fecha de hoy
     */
    public static LocalDateTime today() {
        return LocalDate.now().atStartOfDay();
    }


    /**
     * Devuelve el ultimo momento de una fecha
     *
     * @param dateTime fecha
     * @return ultimo momento de una fecha ejemplo 31/12/2017 23:59:59
     */
    public static LocalDateTime getLastTimeOfDay(LocalDateTime dateTime) {
        dateTime = dateTime.truncatedTo(ChronoUnit.DAYS);
        dateTime = dateTime.plusDays(1).minusSeconds(1);
        return dateTime;
    }

    /**
     * Devuelve el primer día de la semana actual.
     *
     * @return fecha del primer día de la semana actual.
     */
    public static LocalDateTime getFirstDayOfWeek(){
        return today().with(DayOfWeek.MONDAY);
    }

    /**
     * Devuelve el primer día de la semana anterior.
     *
     * @return fecha del primer día de la semana anterior.
     */
    public static LocalDateTime getFirstDayOfPreviousWeek(){
        return today().minusDays(7L).with(DayOfWeek.MONDAY);
    }

    /**
     * Devuelve el último día de la semana anterior.
     *
     * @return fecha del último día de la semana anterior.
     */
    public static LocalDateTime getLastDayOfPreviousWeek(){
        LocalDateTime retornar = today().minusDays(7L).with(DayOfWeek.MONDAY);
        retornar = retornar.plusDays(6L);
        return retornar;
    }
    
    /**
     * Devuelve el primer día del mes actual.
     *
     * @return fecha del primer día del mes actual.
     */
    public static LocalDateTime getFirstDayOfMonth(){
        return YearMonth.now().atDay(1).atStartOfDay();
    }

    /**
     * Devuelve el último día del mes actual.
     *
     * @return fecha del último día del mes actual.
     */
    public static LocalDateTime getLastDayOfMonth(){
        return YearMonth.now().atEndOfMonth().atStartOfDay();
    }
    
    /**
     * Devuelve el primer día del mes anterior.
     *
     * @return fecha del primer día del mes anterior.
     */
    public static LocalDateTime getFirstDayOfPreviousMonth(){
        return YearMonth.now().minusMonths(1L).atDay(1).atStartOfDay();
    }

    /**
     * Devuelve el último día del mes anterior.
     *
     * @return fecha del último día del mes anterior.
     */
    public static LocalDateTime getLastDayOfPreviousMonth(){
        return YearMonth.now().minusMonths(1L).atEndOfMonth().atStartOfDay();
    }
    
    /**
     * Devuelve el primer día del mes de la fecha indicada.
     *
     * @param dateTime fecha de referencia.
     * @return fecha del primer día del mes.
     */
    public static LocalDateTime getFirstDayOfMonth(LocalDateTime dateTime){
        YearMonth yearMonth = YearMonth.of(dateTime.getYear(), dateTime.getMonth());
        return yearMonth.atDay(1).atStartOfDay();
    }

    /**
     * Devuelve el último día del mes de la fecha indicada.
     *
     * @param dateTime fecha de referencia.
     * @return fecha del último día del mes.
     */
    public static LocalDateTime getLastDayOfMonth(LocalDateTime dateTime){
        YearMonth yearMonth = YearMonth.of(dateTime.getYear(), dateTime.getMonth());
        return yearMonth.atEndOfMonth().atStartOfDay();
    }

    /**
     * Devuelve el primer día del año actual.
     *
     * @return fecha del primer día del año actual.
     */
    public static LocalDateTime getFirstDayOfYear() {
        return LocalDate.of(LocalDate.now().getYear(), 1, 1).atStartOfDay();
    }

    /**
     * Devuelve el último día del año actual.
     *
     * @return fecha del último día del año actual.
     */
    public static LocalDateTime getLastDayOfYear() {
        return LocalDate.of(LocalDate.now().getYear(), 12, 31).atStartOfDay();
    }

    /**
     * Devuelve el primer día del año anterior.
     *
     * @return fecha del primer día del año anterior.
     */
    public static LocalDateTime getFirstDayOfPreviousYear() {
        return LocalDate.of(LocalDate.now().getYear() - 1, 1, 1).atStartOfDay();
    }

    /**
     * Devuelve el último día del año anterior.
     *
     * @return fecha del último día del año anterior.
     */
    public static LocalDateTime getLastDayOfPreviousYear() {
        return LocalDate.of(LocalDate.now().getYear() - 1, 12, 31).atStartOfDay();
    }
    
    /**
     * Devuelve el primer día del año de la fecha indicada.
     *
     * @param dateTime fecha de referencia.
     * @return fecha del primer día del año.
     */
    public static LocalDateTime getFirstDayOfYear(LocalDateTime dateTime) {
        return LocalDate.of(dateTime.getYear(), 1, 1).atStartOfDay();
    }

    /**
     * Devuelve el último día del año de la fecha indicada.
     *
     * @param dateTime fecha de referencia.
     * @return fecha del último día del año.
     */
    public static LocalDateTime getLastDayOfYear(LocalDateTime dateTime) {
        return LocalDate.of(dateTime.getYear(), 12, 31).atStartOfDay();
    }
    
    /**
     * Dias entre dos fechas
     * @param start fecha inicial
     * @param end fecha final
     * @return cantidad de dias entre las fechas dadas
     */
    public static Long daysInterval(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null){
            return null;
        }
        return Duration.between(start, end).toDays();
    }
    
    /**
     * Horas entre dos fechas
     * @param start fecha inicial
     * @param end fecha final
     * @return cantidad de dias entre las fechas dadas
     */
    public static Long hoursInterval(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null){
            return null;
        }
        return Duration.between(start, end).toHours();
    }
    
    /**
     * Minutos entre dos fechas
     * @param start fecha inicial
     * @param end fecha final
     * @return cantidad de dias entre las fechas dadas
     */
    public static Long minutesInterval(LocalDateTime start, LocalDateTime end) {
        if (start == null || end == null){
            return null;
        }
        return Duration.between(start, end).toMinutes();
    }
}
