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
/**
 * Escritura (y, desde §7.2.4, lectura) de los grupos del DE (plan JBSSIF, Fase 7, §7.2.3): una clase por grupo del
 * modelo de {@code core.fields.request.de}, con el nombre del grupo más {@code Xml} ({@code TgTimb} →
 * {@link org.javabeanstack.sifen.internal.xml.de.TgTimbXml}).
 *
 * <p>Cada clase tiene un {@code write} estático que recibe el grupo, el elemento padre, lo que el armado de hoy
 * recibía como parámetro y un {@link org.javabeanstack.sifen.internal.xml.XmlOut}. Lee el grupo por sus getters
 * públicos y escribe exactamente lo que escribía su {@code setupSOAPElements}: mismos elementos, mismo orden, mismas
 * condiciones y el mismo error en el mismo punto. Los grupos hijos se escriben con su clase {@code Xml}, nunca con
 * el {@code setupSOAPElements} viejo. Los nombres de los elementos son constantes de cada clase.</p>
 *
 * <p>Mientras dura §7.2.3, el {@code setupSOAPElements} viejo y la clase nueva conviven: el viejo pasa a delegar
 * recién cuando la prueba diferencial del lote dio cero diferencias (I7-22).</p>
 */
package org.javabeanstack.sifen.internal.xml.de;
