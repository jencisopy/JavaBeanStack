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
package org.javabeanstack.sifen.internal.request;

import org.javabeanstack.sifen.core.beans.ValidezFirmaDigital;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.facade.SignatureVerdicts;

/**
 * Apoyo de las pruebas (plan JBSSIF, Fase 7, §7.2.6, renglón 7a; octava excepción a la regla 4, I7-99 e I7-122): la
 * verificación de firma que no lanza, para las pruebas que usaban {@code SignatureHelper.validateSignature(String, String)}.
 * Es el cuerpo de ese método: {@link SignatureVerdicts#verify(String, String)} y, si lanza una {@link SifenException},
 * {@link ValidezFirmaDigital#ofError(SifenException)}. Así una firma que no se puede verificar sigue dando «falla» y no
 * «error» en la prueba.
 *
 * <p>No es una prueba: el nombre no termina en {@code Test}, así que Surefire no la corre.</p>
 */
final class FirmaSinLanzar {

    private FirmaSinLanzar() {
    }

    static ValidezFirmaDigital validateSignature(String xml, String type) {
        try {
            return SignatureVerdicts.verify(xml, type);
        } catch (SifenException e) {
            return ValidezFirmaDigital.ofError(e);
        }
    }
}
