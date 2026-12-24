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
 * Resultado de validar un identificador fiscal.
 *
 * <p>Un dígito verificador que no coincide y no es bloqueante devuelve
 * {@link TaxIdStatus#VALID} con nivel {@link TaxIdLevel#STRUCTURE} y causa
 * {@link TaxIdCause#CHECK_DIGIT}: es una advertencia.</p>
 *
 * <p>{@code canonical} es para comparar y {@code display} para mostrar: ninguno
 * de los dos se graba en lugar de lo que el usuario escribió.</p>
 *
 * @param status estado de la validación.
 * @param level nivel efectivamente comprobado.
 * @param country país, ISO 3166-1 alfa-2; nulo si no se reconoce.
 * @param type tipo evaluado; nulo si no hay regla para el tipo o el país.
 * @param canonical valor sin la puntuación que el tipo admite.
 * @param display valor con la máscara del tipo; si no es válido, lo ingresado
 * sin los espacios de los extremos.
 * @param cause causa del resultado.
 * @param ruleVersion versión de la regla aplicada; nula si no se aplicó ninguna.
 *
 * @author Jorge Enciso
 */
public record TaxIdResult(TaxIdStatus status, TaxIdLevel level, String country, TaxIdType type,
        String canonical, String display, TaxIdCause cause, String ruleVersion) {
}
