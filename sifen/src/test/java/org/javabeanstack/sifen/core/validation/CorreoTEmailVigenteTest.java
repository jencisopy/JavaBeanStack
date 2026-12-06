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

import java.util.stream.Stream;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.event.TrGesEve;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * I12-28 (plan JBSSIF, §7.3.7): el correo sigue el patrón {@code tEmail} del XSD vigente
 * ({@code DE_Types_v150.xsd}, líneas 7 a 11), en los dos sentidos.
 *
 * <p>Rechaza lo que el patrón anterior aceptaba ({@code #}, {@code $}, {@code %} o {@code '} en la parte local, o un
 * primer carácter que no es letra ni dígito) y acepta lo que rechazaba (etiquetas de dominio de un carácter). El
 * largo de 3 a 80 caracteres, que es de la librería, se conserva. Lo usan JBS-D-29 (emisor), JBS-D-58 (receptor) y
 * JBS-EVENTO-46 (nominación). Base: DE-01 (leído del XML) y EV-05 con sus desvíos corregidos.</p>
 */
public class CorreoTEmailVigenteTest {

    private static final DEValidator VALIDADOR = SoporteValidacion.validador();
    private static final GenerationCtx CTX = SoporteValidacion.contexto(SoporteValidacion.configuracion(false));

    private static DocumentoElectronico de01() {
        return SoporteValidacion.fuentes().stream()
                .filter(f -> f.id().equals("DE-01/xml")).findFirst().orElseThrow().crearCorregido();
    }

    static Stream<Arguments> correos() {
        return Stream.of(
                Arguments.of("a#b@xx.com", true),
                Arguments.of("%a@xx.com", true),
                Arguments.of("a'b@xx.com", true),
                Arguments.of("a@b.co", false),
                Arguments.of("ventas@empresa.com.py", false),
                Arguments.of("no-es-correo", true));
    }

    @ParameterizedTest(name = "{0} rechazado={1}")
    @MethodSource("correos")
    public void receiverEmailFollowsTheCurrentXsd(String correo, boolean rechazado) {
        // Given DE-01 with the receiver's email
        DocumentoElectronico de = de01();
        de.getgDatGralOpe().getgDatRec().setdEmailRec(correo);
        // When it is validated
        ValidationResult r = VALIDADOR.validate(de, CTX);
        // Then JBS-D-58 follows the tEmail pattern of the current XSD
        Assertions.assertEquals(rechazado, r.contains("JBS-D-58"), r::toString);
    }

    @Test
    public void issuerAndNominationUseTheSamePattern() {
        // Given DE-01 with the issuer's email «a#b@xx.com», which the current XSD rejects
        DocumentoElectronico de = de01();
        de.getgDatGralOpe().getgEmis().setdEmailE("a#b@xx.com");
        // When it is validated
        ValidationResult r = VALIDADOR.validate(de, CTX);
        // Then JBS-D-29 rejects it
        Assertions.assertTrue(r.contains("JBS-D-29"), r::toString);

        // Given the nomination EV-05 with the same email
        TrGesEve ev = SoporteValidacion.fuentesEvento().stream()
                .filter(f -> f.id().equals("EV-05")).findFirst().orElseThrow().crear();
        ev.getgGroupTiEvt().getrGeVeNom().setdEmailRec("a#b@xx.com");
        // When it is validated
        ValidationResult re = SoporteValidacion.validadorEventos().validate(ev, CTX);
        // Then JBS-EVENTO-46 rejects it
        Assertions.assertTrue(re.contains("JBS-EVENTO-46"), re::toString);
    }
}
