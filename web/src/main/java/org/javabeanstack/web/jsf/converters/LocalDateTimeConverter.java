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
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.javabeanstack.util.LocalDates;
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
        try {
            return LocalDates.parseFlexible(value, patron, locale);
        } catch (Exception e) {
            throw new ConverterException(
                new FacesMessage(FacesMessage.SEVERITY_ERROR,
                        "Fecha inválida",
                        "El valor '" + value + "' no tiene un formato de fecha válido (" + patron + ")"),
                    e);
        }
    }

    /**
     * Convierte un valor temporal ({@link LocalDateTime}, {@link java.time.LocalDate},
     * {@link java.sql.Date}, {@link java.sql.Timestamp} o {@link java.util.Date}) a texto según el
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
            DateTimeFormatter formatter = LocalDates.flexibleParser(patron, locale);
            boolean conHora = LocalDates.hasTimeToken(patron);
            boolean soloHora = conHora && !LocalDates.hasDateToken(patron);
            return LocalDates.format(value, formatter, conHora, soloHora);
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

    static boolean tieneHora(String patron) {
        return LocalDates.hasTimeToken(patron);
    }
}
