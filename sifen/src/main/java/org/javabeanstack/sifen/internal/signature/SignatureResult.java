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
package org.javabeanstack.sifen.internal.signature;

import java.util.List;
import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.internal.cert.CertificateSubjects;

/**
 * Veredicto de la verificación de una firma (plan JBSSIF, §7.2.5; I7-24): lo que devuelve
 * {@link SignatureVerifier}, sin depender del modelo. La fachada arma desde acá el
 * {@code ValidezFirmaDigital} de siempre ({@code internal.facade.SignatureVerdicts}).
 *
 * <p>Lleva lo mismo que hoy llega a ese veredicto, sin normalizar nada:</p>
 * <ul>
 *   <li>si la firma es válida;</li>
 *   <li>el motivo, o {@code null} si la firma es válida. Si el veredicto lleva código, es el mensaje del
 *       código;</li>
 *   <li>el código, o {@code null}. Lo llevan solo {@code JBS-FIRMA-05}, {@code JBS-FIRMA-06} y
 *       {@code JBS-FIRMA-07};</li>
 *   <li>los sujetos del certificado <b>como vienen</b>: el {@code SERIALNUMBER} con su prefijo ({@code RUC} o
 *       {@code CI}) y el nombre, primero el del sujeto y después los del SAN. El número se normaliza recién al armar el
 *       veredicto público, con la misma función que usa el verificador para compararlo con el emisor.</li>
 * </ul>
 *
 * <p>La lista de sujetos viene vacía si el veredicto se decide antes de leer el certificado de la firma. Es inmutable:
 * quien arma el veredicto público la copia en una lista nueva.</p>
 *
 * @param valid    si la firma es válida y el certificado coincide con el emisor.
 * @param reason   el motivo de invalidez, o {@code null}.
 * @param code     el código del veredicto, o {@code null}.
 * @param subjects los sujetos del certificado, en el orden en que se leyeron; nunca {@code null}.
 */
public record SignatureResult(boolean valid, String reason, ErrorCode code,
        List<CertificateSubjects.CertificateSubject> subjects) {

    /**
     * Crea el veredicto con una copia inmutable de los sujetos.
     *
     * @param valid    si la firma es válida.
     * @param reason   el motivo, o {@code null}.
     * @param code     el código, o {@code null}.
     * @param subjects los sujetos; {@code null} se toma como ninguno.
     */
    public SignatureResult {
        subjects = subjects == null ? List.of() : List.copyOf(subjects);
    }
}
