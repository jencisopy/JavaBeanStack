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
package org.javabeanstack.web.model;

import java.io.Serializable;

/**
 * Manejador funcional de eventos de clic sobre tarjetas de indicadores clave
 * ({@link IKpiCardModel}) para controladores operativos o analíticos que usan
 * el componente estándar de tarjetas sin requerir un {@code IDatatable}.
 *
 * @author Jorge Enciso
 */
@FunctionalInterface
public interface IKpiCardHandler extends Serializable {

    /**
     * Procesa la selección por clic sobre la tarjeta KPI identificada por {@code cardId}.
     *
     * @param cardId identificador de la tarjeta pulsada.
     */
    void onKpiCardClick(String cardId);
}
