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
package org.javabeanstack.sifen;

import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.ComprobanteValidado;
import org.javabeanstack.sifen.api.extended.ErrorComprobante;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.simulator.SifenSimulator;
import org.javabeanstack.sifen.test.casos.CasosEntrada;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * El contrato de {@link ApiContractTest} para los dos métodos {@code default} de la entrada neutra:
 * contra un cliente del simulador, sin red; nunca devuelven {@code null}, nunca lanzan otra cosa que
 * {@link SifenException} y el resultado no tiene getters nulos donde el javadoc no los admite.
 */
public class ApiContractEntradaTest {
    private static SifenSimulator sim;

    @BeforeAll
    public static void levantar() throws Exception {
        sim = SifenSimulator.start();
    }

    @AfterAll
    public static void bajar() {
        if (sim != null) {
            sim.close();
        }
    }

    @Test
    public void toDocumentYValidateSinNulos() throws Exception {
        try (ISifenClient cliente = SifenClient.create(sim.config(""))) {
            Comprobante comprobante = CasosEntrada.de01().moneda("XYZ").build();
            DocumentoElectronico de = cliente.toDocument(comprobante);
            Assertions.assertNotNull(de);
            ComprobanteValidado v = cliente.validate(comprobante);
            ApiContractTest.sinNulos(v);
            Assertions.assertFalse(v.getErrores().isEmpty());
            for (ErrorComprobante e : v.getErrores()) {
                Assertions.assertNotNull(e.getRuta());
                Assertions.assertNotNull(e.getMensaje());
                Assertions.assertEquals(e.isValorNoAdmitido(), e.getError() == null);
                Assertions.assertEquals(e.isValorNoAdmitido(), e.getValor() != null);
            }
            Assertions.assertTrue(sim.requests().isEmpty(), "ni toDocument ni validate contactan a SIFEN");
        }
    }

    @Test
    public void conEntradaNulaSoloLanzanSifenException() throws Exception {
        try (ISifenClient cliente = SifenClient.create(sim.config(""))) {
            Assertions.assertEquals("JBS-VAL-01", Assertions.assertThrows(SifenException.class, () -> cliente.toDocument(null)).getCode());
            Assertions.assertEquals("JBS-VAL-01", Assertions.assertThrows(SifenException.class, () -> cliente.validate(null)).getCode());
        }
    }
}
