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
package org.javabeanstack.check;

/**
 * Resultado de un control. Un control que revisa varios ítems devuelve uno por
 * ítem.
 *
 * @param code código del control que lo produjo ({@link ICheck#getCode()}).
 * @param itemKey clave del ítem revisado, única dentro del control;
 * {@link #NO_ITEM} si el control no tiene ítems (nula o en blanco se toma como tal).
 * @param status estado.
 * @param severity severidad; obligatoria en {@link CheckStatus#ISSUE} y nula en
 * los demás estados.
 * @param message texto para el usuario.
 * @param detail texto complementario; puede ser nulo.
 *
 * @author Jorge Enciso
 */
public record CheckResult(String code, String itemKey, CheckStatus status, CheckSeverity severity,
        String message, String detail) {

    /** Clave de ítem de un control que no tiene ítems. */
    public static final String NO_ITEM = "-";

    /**
     * Valida los datos del resultado.
     *
     * @throws IllegalArgumentException si falta el código, el estado o el mensaje,
     * o si la severidad no corresponde al estado.
     */
    public CheckResult {
        if (code == null || code.isBlank() || status == null || message == null || message.isBlank()) {
            throw new IllegalArgumentException("El resultado de un control necesita código, estado y mensaje");
        }
        if ((status == CheckStatus.ISSUE) != (severity != null)) {
            throw new IllegalArgumentException("Control " + code + ": la severidad va solo, y siempre, en ISSUE");
        }
        if (itemKey == null || itemKey.isBlank()) {
            itemKey = NO_ITEM;
        }
    }

    /**
     * Crea un resultado del control completo, sin ítem, severidad ni detalle.
     *
     * @param code código del control.
     * @param status cualquier estado salvo {@link CheckStatus#ISSUE}.
     * @param message texto para el usuario.
     * @return el resultado.
     */
    public static CheckResult of(String code, CheckStatus status, String message) {
        return new CheckResult(code, NO_ITEM, status, null, message, null);
    }

    /**
     * Crea un resultado {@link CheckStatus#ISSUE}.
     *
     * @param code código del control.
     * @param itemKey clave del ítem; nula si el control no tiene ítems.
     * @param severity severidad.
     * @param message texto para el usuario.
     * @param detail texto complementario; puede ser nulo.
     * @return el resultado.
     */
    public static CheckResult issue(String code, String itemKey, CheckSeverity severity, String message,
            String detail) {
        return new CheckResult(code, itemKey, CheckStatus.ISSUE, severity, message, detail);
    }
}
