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
 * Lectura de las respuestas de SIFEN (plan JBSSIF, Fase 7, §7.2.4, renglón 4; ADR {@code Jbs_sifen_arquitectura.md},
 * «I7-75 — Despacho de la base y las 76 redefiniciones»): una clase por tipo de respuesta, con el nombre del tipo más
 * {@code Xml} ({@code TxProtDe} →
 * {@link org.javabeanstack.sifen.internal.xml.response.TxProtDeXml}). Son los ocho tipos de
 * {@code core.fields.response.**}, los seis {@code Respuesta*} de {@code core.beans.response} y
 * {@link org.javabeanstack.sifen.internal.xml.response.BaseResponseXml}, la parte común de {@code BaseResponse}.
 *
 * <p>Cada clase tiene un {@code read} estático, que crea la respuesta con su constructor y le carga los hijos de su
 * elemento con {@link org.javabeanstack.sifen.internal.xml.XmlIn}, y un {@code readChild}, que era el cuerpo de
 * {@code setValueFromChildNode} del tipo con la misma forma y el mismo orden. Los datos con setter se cargan por el
 * setter ({@code dCodRes} y {@code dMsgRes} de {@code BaseResponse}); los que no tienen setter se guardan en la base
 * del tipo ({@code internalStore}, paso (r0) de I7-74), con la clave que lee su getter; las listas {@code final} se
 * cargan por su getter, y los tipos hijos con el {@code read} de su clase {@code Xml}. {@code BaseResponseXml} no
 * tiene {@code read}, porque {@code BaseResponse} es abstracta: los {@code Respuesta*} que hoy llaman a
 * {@code super.setValueFromChildNode} llaman a su {@code readChild} en la misma rama; los tres que no lo llamaban lo
 * llaman desde §7.2.8 (punto 8 del ADR) y cargan {@code dCodRes} y {@code dMsgRes}.</p>
 *
 * <p><b>Regla de §7.2: «mueve, no corrige».</b> Un hijo que no reconoce se ignora, como hoy; un elemento sin espacio
 * de nombres da el mismo {@code NullPointerException}; y los recorridos que hoy no saltean los nodos que no son
 * elementos ({@code rDE} y {@code gCamFuFD} en {@code TxContenDE}, {@code rResEnviEventoDe} en {@code TrContEv})
 * siguen sin saltearlos.</p>
 *
 * <p>Desde el renglón 4 de §7.2.4, cuando la prueba diferencial de lectura dio cero diferencias (I7-22, D62), estas
 * clases son la lectura de las respuestas: los {@code Req*} de {@code internal.request} leen con su {@code read}, las
 * redefiniciones de {@code setValueFromChildNode} de las respuestas se quitaron (salvo las de {@code TgResProc} y
 * {@code TxContRuc}, que delegan por la base, G5) y los quince tipos están registrados en
 * {@link org.javabeanstack.sifen.internal.xml.XmlReaders}, {@code BaseResponse} entre ellos (I7-88).</p>
 *
 * <p>Desde §7.2.8 (E3-13, I7-196) el contenido de {@code xContenDE} lo entrega {@link
 * org.javabeanstack.sifen.internal.xml.response.EmbeddedContentXml}: en línea, tal cual; escapado, leído aparte. El
 * resto de la respuesta ya no se desescapa.</p>
 */
package org.javabeanstack.sifen.internal.xml.response;
