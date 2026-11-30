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
 * Capa {@code xml} de {@code jbs-sifen} (plan JBSSIF, Fase 7, §7.2.3 y §7.2.4; D59 del ADR
 * {@code Jbs_sifen_arquitectura.md}): escribir y leer el XML del DE, de los eventos y de las respuestas.
 *
 * <p>{@link org.javabeanstack.sifen.internal.xml.XmlOut} es el único lugar que crea elementos, da formato a los
 * valores y decide qué pasa con un nulo. Las clases de {@code internal.xml.de} y {@code internal.xml.event}, una por
 * grupo del modelo, escriben su grupo con él.</p>
 *
 * <p>Para la lectura (§7.2.4), {@link org.javabeanstack.sifen.internal.xml.XmlIn} recorre los hijos de un elemento y
 * convierte sus textos, y {@link org.javabeanstack.sifen.internal.xml.XmlSecurity} es el parser endurecido. {@link org.javabeanstack.sifen.internal.xml.XmlReaders}
 * es la tabla por la que la base del modelo despacha cada {@code setValueFromChildNode} al {@code readChild} de su
 * clase (I7-75). Desde el renglón 4 de §7.2.4 la tabla tiene todo el modelo: los grupos de entrada, las respuestas de
 * SIFEN ({@code internal.xml.response}) y las dos raíces ({@link org.javabeanstack.sifen.internal.xml.DEXml} y
 * {@link org.javabeanstack.sifen.internal.xml.EventsXml}). Ninguna clase de la librería redefine
 * {@code setValueFromChildNode}, salvo {@code TgResProc} y {@code TxContRuc}, que delegan en la base (G5). Desde el
 * renglón 5 (I7-76), {@link org.javabeanstack.sifen.internal.xml.XmlText} lee el {@code rDE} de un texto y serializa
 * un elemento, y {@link org.javabeanstack.sifen.internal.xml.SignedRDEReader} lee un {@code rDE} firmado
 * ({@link org.javabeanstack.sifen.internal.xml.SignedRDE}). Los cinco lugares que parsean XML lo hacen con
 * {@code XmlSecurity}; {@code SifenUtil.newSecureDocumentBuilder}, {@code parseRDE}, {@code serialize} y
 * {@code readSignedRDE} quedan delegando en estas clases hasta §7.2.9.</p>
 *
 * <p><b>Regla de §7.2: «mueve, no corrige».</b> Cada escritura era la del {@code setupSOAPElements} del grupo, con
 * las mismas llamadas de SAAJ, el mismo orden de los elementos, las mismas condiciones y el mismo trato de los
 * nulos: donde hoy sale el texto {@code null}, un elemento vacío o un {@code NullPointerException}, sigue saliendo.
 * Las correcciones (obligatorio u opcional por campo: E3-02, E3-03 y E3-06) van en §7.3.</p>
 *
 * <p>Dependencias (R3 y R3-util de {@code LayerRulesTest}): el modelo, {@code internal.calc}, lo transversal y,
 * para la lectura, {@code internal.response.UnconvertibleFieldException}. De {@code SifenUtil}, solo los seis
 * métodos transversales.</p>
 */
package org.javabeanstack.sifen.internal.xml;
