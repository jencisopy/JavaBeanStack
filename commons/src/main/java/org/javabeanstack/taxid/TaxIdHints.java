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
 * Datos del registro que ayudan a deducir el tipo de un identificador fiscal
 * cuando el formato no alcanza. Todos son opcionales.
 *
 * @param documentType tipo de documento de la persona. Quien llama lo informa
 * <b>solo si el documento de la persona es el mismo número</b> que el
 * identificador fiscal; si no, nulo.
 * @param subject persona física o jurídica.
 * @param taxpayer verdadero si está marcado como contribuyente.
 * @param countryDefaultType sigla del identificador fiscal habitual del país.
 *
 * @author Jorge Enciso
 */
public record TaxIdHints(String documentType, TaxIdSubject subject, Boolean taxpayer,
        String countryDefaultType) {
}
