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
 * {@link org.javabeanstack.sifen.internal.signature.SignatureVerifier} verifica la integridad de la firma de un texto,
 * de una ruta o de un archivo, con la lista de controles de su javadoc, y devuelve un
 * {@link org.javabeanstack.sifen.internal.signature.SignatureResult}, con los sujetos del certificado como vienen. El
 * veredicto público, {@code ValidezFirmaDigital}, lo arma la fachada desde ese resultado
 * ({@code internal.facade.SignatureVerdicts}, I7-24).</p>
 *
 * <p>La firma usa RSA-SHA256, digest SHA-256, {@code ENVELOPED} y C14N exclusiva. La verificación admite además
 * RSA-SHA384 y RSA-SHA512 con clave RSA de 2048 bits o más, los digest SHA-384 y SHA-512, la C14N 1.0 y una
 * {@code Reference} con una sola de las dos transformaciones; lo que admite lo dice {@code SignaturePolicy}, sin estado.
 * Una firma sin certificado es un veredicto con {@code JBS-FIRMA-06}, y una firma o una referencia que no son las
 * esperadas, uno con {@code JBS-FIRMA-07}. La verificación comprueba la integridad, no la confianza en el certificado
 * (plan JBSSIF, §7.3.2; E3-08). Los registros de las dos clases salen con la categoría de cada una (I7-98).</p>
 *
 * <p>Sin estáticos mutables ni fábricas en caché (I10-14): la fábrica de firma y las transformaciones se crean en cada
 * firma o verificación. Solo el {@code Logger} es estático.</p>
 *
 * <p>Dependencias (R3 y R3-util de {@code LayerRulesTest}): {@code internal.xml}, {@code internal.cert} y lo
 * transversal. No usa el modelo, la configuración, la fachada ni {@code SifenUtil}.</p>
 */
package org.javabeanstack.sifen.internal.signature;
