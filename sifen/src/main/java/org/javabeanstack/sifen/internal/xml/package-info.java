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
 * <p><b>Regla de §7.2: «mueve, no corrige».</b> Cada escritura es la del {@code setupSOAPElements} del grupo, con
 * las mismas llamadas de SAAJ, el mismo orden de los elementos, las mismas condiciones y el mismo trato de los
 * nulos: donde hoy sale el texto {@code null}, un elemento vacío o un {@code NullPointerException}, sigue saliendo.
 * Las correcciones (obligatorio u opcional por campo: E3-02, E3-03 y E3-06) van en §7.3.</p>
 *
 * <p>Dependencias (R3 y R3-util de {@code LayerRulesTest}): el modelo, {@code internal.calc}, lo transversal y,
 * para la lectura, {@code internal.response.UnconvertibleFieldException}. De {@code SifenUtil}, solo los seis
 * métodos transversales.</p>
 */
package org.javabeanstack.sifen.internal.xml;
