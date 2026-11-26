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
 * Escritura (y, desde §7.2.4, lectura) de los eventos (plan JBSSIF, Fase 7, §7.2.3, lote (d)): una clase por grupo
 * del modelo de {@code core.fields.request.event}, con el nombre del grupo más {@code Xml} ({@code TrGeVeCan} →
 * {@link org.javabeanstack.sifen.internal.xml.event.TrGeVeCanXml}).
 *
 * <p>Vale lo mismo que en {@code internal.xml.de}: un {@code write} estático que lee el grupo por sus getters públicos
 * y escribe exactamente lo que escribía su {@code setupSOAPElements}, con los grupos hijos escritos por su clase
 * {@code Xml}. Hay clase solo para los diez grupos que el armado de hoy escribe: {@code rGesEve}, {@code gGroupTiEvt}
 * y los ocho tipos de evento que {@code gGroupTiEvt} escribe. Los otros siete grupos del paquete del modelo no tienen
 * {@code setupSOAPElements}: hoy solo se leen, y su clase llega con la lectura, en §7.2.4.</p>
 *
 * <p><b>La firma del evento no está acá.</b> {@link org.javabeanstack.sifen.internal.xml.event.TrGesEveXml} escribe
 * {@code rGesEve} sin firmar y lo devuelve; la firma sigue en {@code TrGesEve.setupSOAPElements} hasta §7.2.6, cuando
 * pasa a {@code EventPipeline}.</p>
 *
 * <p>Mientras dura §7.2.3, el {@code setupSOAPElements} viejo y la clase nueva conviven: el viejo pasa a delegar
 * recién cuando la prueba diferencial del lote dio cero diferencias (I7-22).</p>
 */
package org.javabeanstack.sifen.internal.xml.event;
