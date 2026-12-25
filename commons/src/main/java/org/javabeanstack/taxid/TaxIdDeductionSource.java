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
 * Criterio con el que se dedujo el tipo de un identificador fiscal, de mayor a
 * menor prioridad.
 *
 * @author Jorge Enciso
 */
public enum TaxIdDeductionSource {
    /** Caracteres, longitud y forma del valor. */
    FORMAT,
    /** El dígito verificador coincide en un solo tipo. */
    CHECK_DIGIT,
    /** Tipo de documento de la persona. */
    DOCUMENT_TYPE,
    /** Persona física o jurídica. */
    SUBJECT,
    /** Marca de contribuyente. */
    TAXPAYER,
    /** Sin un único tipo posible. */
    NONE
}
