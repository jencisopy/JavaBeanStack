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
 * Escritura y lectura de los eventos (plan JBSSIF, Fase 7, §7.2.3, lote (d), y §7.2.4): una clase por grupo
 * del modelo de {@code core.fields.request.event}, con el nombre del grupo más {@code Xml} ({@code TrGeVeCan} →
 * {@link org.javabeanstack.sifen.internal.xml.event.TrGeVeCanXml}).
 *
 * <p>Vale lo mismo que en {@code internal.xml.de}: un {@code write} estático que lee el grupo por sus getters públicos
 * y escribe exactamente lo que escribía su {@code setupSOAPElements}, con los grupos hijos escritos por su clase
 * {@code Xml}. Tienen {@code write} los diez grupos que el armado de hoy escribe: {@code rGesEve}, {@code gGroupTiEvt}
 * y los ocho tipos de evento que {@code gGroupTiEvt} escribe. Los otros siete grupos del paquete del modelo no tienen
 * {@code setupSOAPElements}: hoy solo se leen, y su clase, desde el renglón 3 de §7.2.4, tiene solo la lectura
 * (I7-61).</p>
 *
 * <p><b>La firma del evento no está acá.</b> {@link org.javabeanstack.sifen.internal.xml.event.TrGesEveXml} escribe
 * {@code rGesEve} sin firmar y lo devuelve; la firma sigue en {@code TrGesEve.setupSOAPElements} hasta §7.2.6, cuando
 * pasa a {@code EventPipeline}.</p>
 *
 * <p><b>Escritura.</b> Desde que cada lote de §7.2.3 dio cero diferencias en su prueba diferencial (I7-22), el
 * {@code setupSOAPElements} de cada grupo del modelo es una línea que delega en su clase {@code Xml}, y así sigue hasta
 * §7.2.6, cuando los retira o los depreca el pipeline (Q50) (I7-72).</p>
 *
 * <p><b>Lectura (§7.2.4).</b> Cada clase con lectura tiene un {@code read} estático, que crea el grupo con su
 * constructor y le carga los hijos de su elemento, y un {@code readChild}, que era el cuerpo de
 * {@code setValueFromChildNode} del grupo con la misma forma: carga los datos por los setters públicos, los
 * calculados sin setter por la base interna y los grupos hijos con el {@code read} de su clase {@code Xml}. Durante
 * §7.2.4, la lectura vieja ({@code SifenObjectFactory} y los {@code setValueFromChildNode} del modelo) y la nueva
 * convivieron, grupo por grupo: cuando la prueba diferencial de lectura de un grupo dio cero diferencias (I7-22,
 * D62), su redefinición de {@code setValueFromChildNode} se quitó y el grupo pasó a leerse por la base, que despacha a
 * su {@code readChild} por {@link org.javabeanstack.sifen.internal.xml.XmlReaders} (I7-75). Desde el renglón 1 de
 * §7.2.4 se leen así los 39 grupos del lote L1 y, desde el renglón 2, los 11 de la carga cruda: los 7 grupos con un
 * setter que normaliza o que no admite el valor, que lo reciben tal como vino del XML por la base
 * ({@code internalRaw}, I7-73), y sus 4 padres. Desde el renglón 3, los siete eventos que solo se leen,
 * {@code gGroupTiEvt} y {@code rGesEve}: sus datos sin setter se guardan en la base del grupo (paso (r0), I7-74).
 * Con ellos, los 17 grupos de este paquete se leen por la base.</p>
 */
package org.javabeanstack.sifen.internal.xml.event;
