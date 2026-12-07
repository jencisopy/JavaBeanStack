/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso
* Email: jorge.enciso.r@gmail.com
*        jenciso@javabeanstack.org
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
package org.javabeanstack.sifen.api.extended;

import org.javabeanstack.sifen.Provisional;

/**
 * Qué pasó con un campo que el gestor de eventos de la entrada escribió o quiso escribir ({@link Ajuste}, D46). Es
 * un enum propio de la API, no un código del MT (D4).
 */
@Provisional
public enum ResultadoAjuste {
    /** El campo estaba sin cargar y quedó con un valor. */
    ASIGNADO,
    /** El campo tenía un valor y quedó con otro. */
    MODIFICADO,
    /** El campo tenía un valor y quedó sin cargar. */
    VACIADO,
    /** El gestor quiso escribir y no se pudo: el dato quedó como estaba; {@link Ajuste#getMotivo()} dice por qué. */
    IGNORADO_NO_PERMITIDO,
    /** El gestor lanzó una excepción: se descartó todo lo que había escrito (D47). */
    GESTOR_FALLIDO
}
