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

import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.beans.EventosDE;
import org.javabeanstack.sifen.core.exceptions.ErrorCategory;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.simulator.SifenSimulator;
import org.javabeanstack.sifen.test.casos.CasosDePrueba;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * El dato que no permite armar el documento, por la fachada (plan JBSSIF, §7.8, tanda de defectos): con la validación
 * previa apagada, {@code sign} y {@code sendEvents} dan el código de la regla con la ruta del campo, sin contactar a
 * SIFEN y sin marcar el resultado como desconocido ({@code isOutcomeUnknown()} falso): el armado falla antes de
 * transmitir, así que no hay nada que resolver. Antes: {@code JBS-INT-00} (DE sin {@code dTiCam}) o un XML con
 * {@code 0} que SIFEN rechazaba (inutilización sin timbrado). Sin red: el simulador escucha en {@code 127.0.0.1}.
 */
public class ArmadoSinValidacionFachadaTest {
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

    @BeforeEach
    public void limpiar() {
        sim.reset();
    }

    private static ISifenClient cliente() throws SifenException {
        SifenConfig cfg = sim.config();
        cfg.setPreValidationEnabled(false);
        return SifenClient.create(cfg);
    }

    private static void rechazoLocal(SifenException e, String codigo, String ruta) {
        Assertions.assertEquals(codigo, e.getCode(), e.getUserMessage());
        Assertions.assertEquals(ErrorCategory.DE_CONTENT, e.getCategory());
        Assertions.assertTrue(e.getUserMessage().startsWith(ruta + ": "), e.getUserMessage());
        Assertions.assertFalse(e.isOutcomeUnknown(), "el armado falla antes de transmitir: no salió nada");
        Assertions.assertTrue(sim.requests().isEmpty(), "ningún pedido al simulador: " + sim.requests());
    }

    /** E3-03 por {@code sign}: moneda extranjera con tipo de cambio global y sin {@code dTiCam} da {@code D018}. */
    @Test
    public void signDeUnDocumentoSinTipoDeCambioDaD018() throws Exception {
        DocumentoElectronico de = CasosDePrueba.documentos().stream().filter(c -> c.getId().equals("DE-07")).findFirst()
                .orElseThrow().construir();
        de.getgDatGralOpe().getgOpeCom().setdTiCam(null);
        try (ISifenClient c = cliente()) {
            rechazoLocal(Assertions.assertThrows(SifenException.class, () -> c.sign(de)), "D018", "gDatGralOpe.gOpeCom.dTiCam");
        }
    }

    /** E3-04 por {@code sendEvents}: una inutilización sin timbrado da {@code JBS-EVENTO-05} y no se marca enviada. */
    @Test
    public void sendEventsDeUnaInutilizacionSinTimbradoDaJbsEvento05() throws Exception {
        EventosDE ev = CasosDePrueba.eventos().get(1).construir();
        Assertions.assertNotNull(ev.getrGesEveList().get(0).getgGroupTiEvt().getrGeVeInu(), "EV-02 es la inutilización");
        ev.getrGesEveList().get(0).getgGroupTiEvt().getrGeVeInu().setdNumTim(0);
        try (ISifenClient c = cliente()) {
            rechazoLocal(Assertions.assertThrows(SifenException.class, () -> c.sendEvents(ev)), "JBS-EVENTO-05",
                    "rEve.gGroupTiEvt.rGeVeInu.dNumTim");
        }
    }
}
