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
 * Capa {@code signature} de {@code jbs-sifen} (plan JBSSIF, Fase 7, §7.2.5; D59 del ADR
 * {@code Jbs_sifen_arquitectura.md}): firmar un {@code rDE} o un evento y verificar la firma de un DE.
 *
 * <p>{@link org.javabeanstack.sifen.internal.signature.XmlSigner} firma un elemento que ya existe con el material que le
 * entrega una {@link org.javabeanstack.sifen.internal.signature.XmlSigner.MaterialSource}. La llama una sola vez, en el
 * mismo punto que hoy: después de armar el {@code SignedInfo} y antes del {@code KeyInfo}, así que el orden de los
 * errores no cambia (I7-98). No recibe la configuración ni busca el material en un estático.
 * {@link org.javabeanstack.sifen.internal.signature.SignatureVerifier} verifica la firma de un texto, de una ruta o de un
 * archivo y devuelve un {@link org.javabeanstack.sifen.internal.signature.SignatureResult}, con los sujetos del
 * certificado como vienen. El veredicto público, {@code ValidezFirmaDigital}, lo arma la fachada desde ese resultado
 * ({@code internal.facade.SignatureVerdicts}, I7-24).</p>
 *
 * <p><b>Regla de §7.2: «mueve, no corrige».</b> Las dos clases son la copia de {@code SignatureHelper.signDocument} y de
 * su verificación: los mismos algoritmos (RSA-SHA256, digest SHA-256, {@code ENVELOPED} y C14N exclusiva), los mismos
 * códigos, mensajes y causas, y los mismos textos de los veredictos. Lo que hoy se pierde o falla sigue igual: el
 * veredicto de una firma que no se puede interpretar no lleva los sujetos, y una firma sin {@code KeyInfo} termina en
 * una {@code NullPointerException} (E7-05). Las correcciones van en §7.3. Lo único que cambia, desde que
 * {@code SignatureHelper} delega, es la categoría de sus dos registros, que pasa a ser la de cada clase (sexta excepción
 * a la regla 1, I7-98).</p>
 *
 * <p>Sin estáticos mutables ni fábricas en caché (I10-14): la fábrica de firma y las transformaciones se crean en cada
 * firma o verificación. Solo el {@code Logger} es estático.</p>
 *
 * <p>Dependencias (R3 y R3-util de {@code LayerRulesTest}): {@code internal.xml}, {@code internal.cert} y lo
 * transversal. No usa el modelo, la configuración ni la fachada. De {@code SifenUtil}, solo {@code coalesce}.</p>
 */
package org.javabeanstack.sifen.internal.signature;
