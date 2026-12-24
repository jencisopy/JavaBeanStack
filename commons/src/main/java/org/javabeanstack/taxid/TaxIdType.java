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
 * Tipo de identificador fiscal de un país.
 *
 * @param country país, ISO 3166-1 alfa-2.
 * @param code sigla del tipo, de hasta 5 caracteres ({@code RUC}, {@code CNPJ}).
 * @param label nombre para mostrar.
 * @param subject clase de sujeto a la que corresponde.
 * @param mask forma con la que se muestra ({@code X} un carácter, {@code D} un
 * dígito verificador); vacía si el tipo no tiene una de largo fijo.
 * @param hint ayuda breve para quien lo carga.
 * @param level nivel máximo de control que admite el tipo.
 * @param checkDigitBlocking verdadero si un dígito verificador que no coincide
 * invalida el valor; falso si solo se advierte.
 * @param ruleVersion fecha (aaaa-mm-dd) del cotejo de la regla con sus fuentes.
 *
 * @author Jorge Enciso
 */
public record TaxIdType(String country, String code, String label, TaxIdSubject subject,
        String mask, String hint, TaxIdLevel level, boolean checkDigitBlocking, String ruleVersion) {
}
