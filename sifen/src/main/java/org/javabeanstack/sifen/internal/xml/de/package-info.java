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
 * Escritura y lectura de los grupos del DE (plan JBSSIF, Fase 7, §7.2.3 y §7.2.4): una clase por grupo del
 * modelo de {@code core.fields.request.de}, con el nombre del grupo más {@code Xml} ({@code TgTimb} →
 * {@link org.javabeanstack.sifen.internal.xml.de.TgTimbXml}). {@code TgActEcoXml} solo lee: {@code gActEco} se escribe
 * dentro de {@code TgEmisXml}, como hoy.
 *
 * <p>Cada clase tiene un {@code write} estático que recibe el grupo, el elemento padre, lo que el armado de hoy
 * recibía como parámetro y un {@link org.javabeanstack.sifen.internal.xml.XmlOut}. Lee el grupo por sus getters
 * públicos y escribe exactamente lo que escribía su {@code setupSOAPElements}: mismos elementos, mismo orden, mismas
 * condiciones y el mismo error en el mismo punto. Los grupos hijos se escriben con su clase {@code Xml}, nunca con
 * el {@code setupSOAPElements} viejo. Los nombres de los elementos son constantes de cada clase.</p>
 *
 * <p><b>Escritura.</b> Desde que cada lote de §7.2.3 dio cero diferencias en su prueba diferencial (I7-22), el
 * {@code setupSOAPElements} de cada grupo del modelo fue una línea que delegaba en su clase {@code Xml}, hasta que
 * §7.2.6 los retiró (Q50) (I7-72): cada grupo se escribe solo con su clase {@code Xml}.</p>
 *
 * <p><b>Lectura (§7.2.4).</b> Cada clase con lectura tiene un {@code read} estático, que crea el grupo con su
 * constructor y le carga los hijos de su elemento, y un {@code readChild}, que era el cuerpo de
 * {@code setValueFromChildNode} del grupo con la misma forma: carga los datos por los setters públicos, los
 * calculados sin setter por la base interna y los grupos hijos con el {@code read} de su clase {@code Xml}. Durante
 * §7.2.4, la lectura vieja ({@code SifenObjectFactory} y los {@code setValueFromChildNode} del modelo) y la nueva
 * convivieron, grupo por grupo: cuando la prueba diferencial de lectura de un grupo dio cero diferencias (I7-22,
 * D62), su redefinición de {@code setValueFromChildNode} se quitó y el grupo pasó a leerse por la base, que despacha a
 * su {@code readChild} por {@link org.javabeanstack.sifen.internal.xml.XmlReaders} (I7-75). Desde el renglón 1 se
 * leen así los 39 grupos del lote L1 que son de este paquete y, desde el renglón 2, los de la carga cruda: los grupos
 * con un setter que normaliza o que no admite el valor, que lo reciben tal como vino del XML por la base
 * ({@code internalRaw}, I7-73), y sus padres. Desde el renglón 2, los 42 grupos de este paquete tienen {@code read} y
 * se leen por la base; ninguno redefine {@code setValueFromChildNode}.</p>
 */
package org.javabeanstack.sifen.internal.xml.de;
