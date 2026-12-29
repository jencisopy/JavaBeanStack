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

import java.util.List;

/**
 * Control que revisa un aspecto de la configuración, sin modificarla.
 *
 * @param <C> tipo del contexto con los datos que el control necesita.
 *
 * @author Jorge Enciso
 */
public interface ICheck<C> {

    /**
     * Devuelve el código que identifica al control.
     *
     * @return código estable, no nulo.
     */
    String getCode();

    /**
     * Ejecuta el control.
     *
     * @param context datos para la revisión.
     * @return los resultados, no nulo; vacío si el control no tiene nada que
     * informar.
     * @throws Exception si no se pudo verificar; {@link CheckRunner} lo convierte en
     * un resultado {@link CheckStatus#UNVERIFIED}.
     */
    List<CheckResult> run(C context) throws Exception;
}
