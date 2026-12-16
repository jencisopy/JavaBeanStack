/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2018 - 2027 Jorge Enciso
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
package org.javabeanstack.web.jsf.converters;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.component.UIComponent;
import jakarta.faces.context.FacesContext;
import jakarta.faces.convert.Converter;
import jakarta.faces.convert.ConverterException;
import jakarta.faces.convert.FacesConverter;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoField;
import java.time.temporal.TemporalAccessor;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Pattern;
import org.primefaces.component.api.UICalendar;

/**
 * Converter JSF entre la representación textual de la vista y
 * {@link java.time.LocalDateTime}.
 *
 * <p>Resuelve el patrón efectivo y el {@link Locale} desde el componente
 * {@link UICalendar} (p. ej. {@code p:datePicker} o {@code p:calendar}) o la
 * vista JSF, soportando fechas solas y fechas con hora en formato 24h o 12h
 * AM/PM, con cualquier orden y separador regional.</p>
 *
 * @author Jorge Enciso
 */
@ApplicationScoped
@FacesConverter("localDateTimeConverter")
public class LocalDateTimeConverter implements Converter<Object> {

    private static final String PATRON_DEFAULT = "dd/MM/yyyy";
    /**
     * Normaliza espacios ASCII ({@code U+0020}) o finos ({@code U+202F}) en los
     * marcadores españoles {@code "a. m."} / {@code "p. m."} hacia {@code U+00A0},
     * que es el espacio que emite CLDR en JDK 25 para locales {@code es*}
     * (hallazgo {@code M1-01}).
     */
    private static final Pattern ESPACIO_AMPM_ES = Pattern.compile("(?i)\\b([ap])\\.[\\u0020\\u202F]+m\\.");

    /**
     * Convierte de un valor string a objeto {@link LocalDateTime}.
     *
     * @param context contexto JSF.
     * @param component componente asociado.
     * @param value valor textual a convertir.
     * @return instancia de {@link LocalDateTime}, o {@code null} si el texto está vacío.
     */
    @Override
    public Object getAsObject(FacesContext context, UIComponent component, String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        String patron = resolvePattern(component);
        Locale locale = resolveLocale(context, component);
        String texto = normalizarTextoFecha(value.trim(), patron, locale);
        try {
            DateTimeFormatter formatter = buildFormatter(patron, locale);
            if (tieneHora(patron)) {
                return LocalDateTime.parse(texto, formatter);
            }
            return LocalDate.parse(texto, formatter).atStartOfDay();
        } catch (Exception e) {
            throw new ConverterException(
                new FacesMessage(FacesMessage.SEVERITY_ERROR,
                        "Fecha inválida",
                        "El valor '" + value + "' no tiene un formato de fecha válido (" + patron + ")"),
                    e);
        }
    }

    /**
     * Convierte un valor temporal ({@link LocalDateTime}, {@link LocalDate},
     * {@link java.sql.Date}, {@link Timestamp} o {@link Date}) a texto según el
     * patrón y el {@link Locale} del componente/vista.
     *
     * @param context contexto JSF.
     * @param component componente asociado.
     * @param value instancia del objeto.
     * @return representación textual formateada, o cadena vacía si es nulo o blanco.
     */
    @Override
    public String getAsString(FacesContext context, UIComponent component, Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof String texto) {
            return texto.trim().isEmpty() ? "" : texto;
        }
        String patron = resolvePattern(component);
        Locale locale = resolveLocale(context, component);
        try {
            DateTimeFormatter formatter = buildFormatter(patron, locale);
            boolean conHora = tieneHora(patron);
            if (value instanceof LocalDateTime ldt) {
                return formatter.format(ldt);
            }
            if (value instanceof LocalDate ld) {
                return conHora ? formatter.format(ld.atStartOfDay()) : formatter.format(ld);
            }
            if (value instanceof java.sql.Date sqlDate) {
                LocalDate ld = sqlDate.toLocalDate();
                return conHora ? formatter.format(ld.atStartOfDay()) : formatter.format(ld);
            }
            if (value instanceof Timestamp ts) {
                return formatter.format(ts.toLocalDateTime());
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
            throw new ConverterException(
                new FacesMessage(FacesMessage.SEVERITY_ERROR,
                        "Fecha inválida",
                        "Tipo no soportado para conversión de fecha: " + value.getClass().getName()));
        } catch (ConverterException ce) {
            throw ce;
        } catch (Exception e) {
            throw new ConverterException(
                new FacesMessage(FacesMessage.SEVERITY_ERROR,
                        "Fecha inválida",
                        "No se pudo formatear la fecha con el patrón (" + patron + ")"),
                    e);
        }
    }

    private String resolvePattern(UIComponent component) {
        String patron = null;
        if (component instanceof UICalendar cal) {
            try {
                patron = cal.calculatePattern();
            } catch (RuntimeException ignored) {
                // Fallback si el componente no tiene FacesContext activo
            }
            if (patron == null || patron.isBlank()) {
                patron = cal.getPattern();
            }
        }
        return (patron == null || patron.isBlank()) ? PATRON_DEFAULT : patron.trim();
    }

    private Locale resolveLocale(FacesContext context, UIComponent component) {
        if (component instanceof UICalendar cal && context != null) {
            try {
                Locale loc = cal.calculateLocale(context);
                if (loc != null) {
                    return loc;
                }
            } catch (RuntimeException ignored) {
                // Fallback a la vista o default
            }
        }
        if (context != null && context.getViewRoot() != null && context.getViewRoot().getLocale() != null) {
            return context.getViewRoot().getLocale();
        }
        return Locale.getDefault();
    }

    private static DateTimeFormatter buildFormatter(String patron, Locale locale) {
        return new DateTimeFormatterBuilder()
                .parseCaseInsensitive()
                .appendPattern(patron)
                .parseDefaulting(ChronoField.SECOND_OF_MINUTE, 0)
                .parseDefaulting(ChronoField.ERA, 1)
                .toFormatter(locale)
                .withResolverStyle(ResolverStyle.SMART);
    }

    static boolean tieneHora(String patron) {
        if (patron == null) {
            return false;
        }
        boolean enLiteral = false;
        for (int i = 0; i < patron.length(); i++) {
            char c = patron.charAt(i);
            if (c == '\'') {
                enLiteral = !enLiteral;
            } else if (!enLiteral
                    && (c == 'H' || c == 'h' || c == 'K' || c == 'k' || c == 'm' || c == 's' || c == 'a')) {
                return true;
            }
        }
        return false;
    }

    private static boolean tieneAmPm(String patron) {
        if (patron == null) {
            return false;
        }
        boolean enLiteral = false;
        for (int i = 0; i < patron.length(); i++) {
            char c = patron.charAt(i);
            if (c == '\'') {
                enLiteral = !enLiteral;
            } else if (!enLiteral && c == 'a') {
                return true;
            }
        }
        return false;
    }

    private static String normalizarTextoFecha(String texto, String patron, Locale locale) {
        if (texto == null || locale == null || !"es".equalsIgnoreCase(locale.getLanguage()) || !tieneAmPm(patron)) {
            return texto;
        }
        return ESPACIO_AMPM_ES.matcher(texto).replaceAll("$1.\u00A0m.");
    }
}
