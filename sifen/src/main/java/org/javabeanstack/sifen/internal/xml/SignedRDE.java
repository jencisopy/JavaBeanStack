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
package org.javabeanstack.sifen.internal.xml;

import org.javabeanstack.sifen.core.types.TTiDE;

import java.time.LocalDateTime;

/**
 * Datos de un {@code rDE} firmado leídos de su XML (plan JBSSIF, §4.1, §4.4): lo que necesita
 * {@code ISifenClient.sign}/{@code readSigned} para armar el {@code SignedDocument} sin volver a firmar.
 * Interno: no es contrato.
 *
 * <p>Plan JBSSIF, Fase 7, §7.2.4, renglón 5 (ADR {@code Jbs_sifen_arquitectura.md}, «I7-76 — {@code XmlText},
 * {@code SignedRDE} y {@code SignedRDEReader}»): es {@code SifenUtil.SignedRDE}, movido una sola vez y sin cambios. No
 * queda un tipo con el nombre viejo ni una conversión entre los dos; {@code SifenUtil.readSignedRDE} devuelve este
 * tipo hasta §7.2.9. Lo arma {@link SignedRDEReader#readSignedRDE}.</p>
 *
 * @param xml           el {@code rDE} firmado; si el XML recibido tenía el {@code rDE} como raíz, es ese
 *                      texto sin tocar, y si venía dentro de otro (el sobre de {@code generarXml}), el
 *                      {@code rDE} serializado solo.
 * @param cdc           el {@code Id} del {@code DE}.
 * @param qrLink        el {@code dCarQR} de {@code gCamFuFD}.
 * @param digestValue   el {@code DigestValue} de la firma (Base64).
 * @param signatureDate el {@code dFecFirma}.
 * @param documentType  el {@code iTiDE}.
 * @param number        {@code EST-PTO-NUMERO}.
 * @param issuerRuc     RUC del emisor con DV ({@code dRucEm-dDVEmi}).
 */
public record SignedRDE(String xml, String cdc, String qrLink, String digestValue, LocalDateTime signatureDate,
                        TTiDE documentType, String number, String issuerRuc) {
}
