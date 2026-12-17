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

import java.io.Serializable;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Contrato liviano de formato regional ({@link Locale}, patrones de fecha y
 * hora, símbolos numéricos y agrupación de miles) compartido entre utilidades,
 * modelo y controladores web sin acoplarlos a servicios de negocio.
 *
 * @author Jorge Enciso
 */
public interface IRegionalFormat extends Serializable {

    /**
     * Devuelve el {@link Locale} efectivo para textos y formas localizadas.
     *
     * @return locale efectivo; nunca nulo.
     */
    Locale getLocale();

    /**
     * Patrón de fecha (por ejemplo {@code "dd/MM/yyyy"}).
     *
     * @return patrón de fecha.
     */
    String getDatePattern();

    /**
     * Patrón de hora (por ejemplo {@code "HH:mm:ss"}).
     *
     * @return patrón de hora.
     */
    String getTimePattern();

    /**
     * Patrón de fecha y hora (por ejemplo {@code "dd/MM/yyyy HH:mm:ss"}).
     *
     * @return patrón de fecha y hora.
     */
    String getDateTimePattern();

    /**
     * Devuelve una instancia nueva (o clonada) de {@link DecimalFormatSymbols}
     * con los separadores decimal y de miles efectivos.
     *
     * @return símbolos numéricos efectivos; nunca nulos.
     */
    DecimalFormatSymbols getDecimalFormatSymbols();

    /**
     * Indica si el formato agrupa miles.
     *
     * @return {@code true} si se agrupan miles.
     */
    boolean isGroupingUsed();

    /**
     * Formateador inmutable para {@link #getDatePattern()} con {@link #getLocale()}.
     *
     * @return instancia de {@link DateTimeFormatter}.
     */
    default DateTimeFormatter dateFormatter() {
        return LocalDates.formatter(getDatePattern(), getLocale());
    }

    /**
     * Formateador inmutable para {@link #getTimePattern()} con {@link #getLocale()}.
     *
     * @return instancia de {@link DateTimeFormatter}.
     */
    default DateTimeFormatter timeFormatter() {
        return LocalDates.formatter(getTimePattern(), getLocale());
    }

    /**
     * Formateador inmutable para {@link #getDateTimePattern()} con {@link #getLocale()}.
     *
     * @return instancia de {@link DateTimeFormatter}.
     */
    default DateTimeFormatter dateTimeFormatter() {
        return LocalDates.formatter(getDateTimePattern(), getLocale());
    }

    /**
     * Formatea una fecha temporal; devuelve {@code ""} si {@code value} es nulo.
     *
     * @param value valor temporal o nulo.
     * @return texto formateado, o cadena vacía.
     */
    default String formatDate(Object value) {
        return LocalDates.format(value, dateFormatter(), false, false);
    }

    /**
     * Formatea una hora temporal; devuelve {@code ""} si {@code value} es nulo.
     *
     * @param value valor temporal o nulo.
     * @return texto formateado, o cadena vacía.
     */
    default String formatTime(Object value) {
        return LocalDates.format(value, timeFormatter(), true, true);
    }

    /**
     * Formatea fecha y hora; devuelve {@code ""} si {@code value} es nulo.
     *
     * @param value valor temporal o nulo.
     * @return texto formateado, o cadena vacía.
     */
    default String formatDateTime(Object value) {
        return LocalDates.format(value, dateTimeFormatter(), true, false);
    }

    /**
     * Formatea un número con el patrón y los símbolos de este formato regional.
     *
     * @param value número a formatear, o nulo.
     * @param pattern patrón de {@code DecimalFormat}, o nulo/vacío.
     * @return texto formateado, o cadena vacía si {@code value} es nulo.
     */
    default String formatNumber(Number value, String pattern) {
        return Fn.numberToString(value, pattern, getDecimalFormatSymbols(), isGroupingUsed());
    }
}
