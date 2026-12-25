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
package org.javabeanstack.taxid;

/**
 * Causa del resultado de una validación.
 *
 * @author Jorge Enciso
 */
public enum TaxIdCause {
    /** Sin observaciones. */
    NONE,
    /** El valor está vacío. */
    EMPTY,
    /** Tiene caracteres que el tipo no admite. */
    CHARSET,
    /** No tiene la longitud del tipo. */
    LENGTH,
    /** No tiene la forma del tipo. */
    STRUCTURE,
    /** El dígito verificador no coincide. */
    CHECK_DIGIT,
    /** El país falta o no es un código ISO 3166-1. */
    COUNTRY_UNKNOWN,
    /** El país es ISO pero no tiene reglas en esta versión. */
    COUNTRY_UNSUPPORTED,
    /** El tipo no es un identificador fiscal del país. */
    TYPE_UNKNOWN,
    /** El país tiene reglas y falta indicar el tipo. */
    TYPE_REQUIRED
}
