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
package org.javabeanstack.sifen.core.validation;

import org.javabeanstack.sifen.core.fields.request.event.TrGesEve;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * I6-10 (plan JBSSIF, §7.3.7): la ciudad del receptor de la nominación sin dirección.
 *
 * <p>La NT 014 hace a GENFE021 ({@code cCiuRec}) independiente de la dirección, pero el armado de la librería solo
 * escribe la ciudad junto con la dirección. JBS-EVENTO-57 avisa que el dato cargado no llega a SIFEN. Base: EV-05
 * (nominación con dirección, departamento, distrito y ciudad) con sus desvíos corregidos.</p>
 */
public class NominacionCiudadSinDireccionTest {

    private static final GenerationCtx CTX = SoporteValidacion.contexto(SoporteValidacion.configuracion(false));

    private static TrGesEve ev05() {
        return SoporteValidacion.fuentesEvento().stream()
                .filter(f -> f.id().equals("EV-05")).findFirst().orElseThrow().crear();
    }

    @Test
    public void cityWithoutAddressWarns() {
        // Given the nomination EV-05 with its city and without address
        TrGesEve ev = ev05();
        Assertions.assertTrue(ev.getgGroupTiEvt().getrGeVeNom().getcCiuRec() > 0, "EV-05 trae la ciudad");
        ev.getgGroupTiEvt().getrGeVeNom().setdDirRec(null);
        // When it is validated
        ValidationResult r = SoporteValidacion.validadorEventos().validate(ev, CTX);
        // Then JBS-EVENTO-57 warns on the city
        Assertions.assertEquals(1, r.find("JBS-EVENTO-57").size(), r::toString);
        ValidationError e = r.find("JBS-EVENTO-57").get(0);
        Assertions.assertEquals(Severity.WARNING, e.getSeverity());
        Assertions.assertEquals("rEve.gGroupTiEvt.rGEveNom.cCiuRec", e.getPath());
    }

    @Test
    public void cityWithAddressDoesNotWarn() {
        // Given the nomination EV-05 as it is, with address and city
        TrGesEve ev = ev05();
        // When it is validated
        ValidationResult r = SoporteValidacion.validadorEventos().validate(ev, CTX);
        // Then there is no JBS-EVENTO-57
        Assertions.assertFalse(r.contains("JBS-EVENTO-57"), r::toString);
    }
}
