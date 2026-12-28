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
 * Estado de un resultado de control.
 *
 * @author Jorge Enciso
 */
public enum CheckStatus {
    /** Lo revisado está en orden. */
    OK,
    /** Hay algo que atender. Es el único estado que lleva severidad. */
    ISSUE,
    /** El control no corresponde en este contexto. */
    NOT_APPLICABLE,
    /** No se pudo verificar: no se sabe si está en orden. */
    UNVERIFIED,
    /** El sistema no lo comprueba: solo da las instrucciones para hacerlo a mano. */
    MANUAL
}
