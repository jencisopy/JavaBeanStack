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
 * Capa {@code calc} de {@code jbs-sifen} (plan JBSSIF, Fase 7, §7.2.2; D59 y D60 del ADR
 * {@code Jbs_sifen_arquitectura.md}): importes de los ítems, IVA, totales, redondeo SEDECO, escalas, CDC con su
 * dígito verificador y enlace del QR.
 *
 * <p>Son funciones puras: reciben valores (o el modelo, que solo leen) y devuelven un valor o un resultado
 * inmutable ({@link org.javabeanstack.sifen.internal.calc.ItemAmounts},
 * {@link org.javabeanstack.sifen.internal.calc.VatAmounts}, {@link org.javabeanstack.sifen.internal.calc.DETotals},
 * {@link org.javabeanstack.sifen.internal.calc.DEAmounts}). No modifican el documento, no escriben XML y no leen
 * la configuración: lo que necesitan de {@code SifenConfig} (el CSC, su identificador y la URL del QR) se lo pasa
 * quien llama.</p>
 *
 * <p><b>Regla de §7.2: «mueve, no corrige».</b> Cada fórmula es la que estaba en el modelo
 * ({@code TgValorItem}, {@code TgValorRestaItem}, {@code TgCamIVA}, {@code TgTotSub}, {@code DocumentoElectronico})
 * o en {@code SifenUtil}, con sus mismas escalas —también las mezcladas de M4-01—, su mismo trato de los nulos
 * (un {@code NullPointerException} donde lo había) y el mismo orden de las operaciones, para que el XML y los
 * errores no cambien. Las correcciones van en §7.3, en {@link org.javabeanstack.sifen.internal.calc.Scales} y en
 * cada calculadora.</p>
 *
 * <p>Dependencias (R2 y R3 de {@code LayerRulesTest}): solo el modelo, lo transversal y el JDK; nada de XML, de
 * firma ni de transporte.</p>
 */
package org.javabeanstack.sifen.internal.calc;
