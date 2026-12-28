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
/**
 * Contrato mínimo para revisar una configuración con una lista de controles.
 *
 * <p>La aplicación escribe sus controles ({@link org.javabeanstack.check.ICheck}),
 * los ejecuta con {@link org.javabeanstack.check.CheckRunner} y cuenta los
 * resultados con {@link org.javabeanstack.check.CheckSummary}. Qué controles hay,
 * a quién se le muestran y dónde se guardan los resultados es de la aplicación.</p>
 */
package org.javabeanstack.check;
