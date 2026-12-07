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
package org.javabeanstack.sifen.test.casos;

import java.util.Set;
import java.util.TreeSet;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TgCamNRE;
import org.javabeanstack.sifen.core.fields.request.de.TgTransp;
import org.javabeanstack.sifen.core.types.TiMotivTras;
import org.javabeanstack.sifen.core.validation.DEValidator;
import org.javabeanstack.sifen.core.validation.ValidationError;
import org.javabeanstack.sifen.core.validation.ValidationResult;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Un {@code gCamNRE} ajeno en una factura (plan JBSSIF, E7-17 e I7-279; aviso de {@code JBSENT}, M4-05 de ese plan): el
 * grupo es de la nota de remisión y no se escribe en otro tipo de DE (E500a lo rechaza, como error por M3-42).
 *
 * <ul>
 * <li><b>E7-17</b>: el armado le pasaba su {@code iMotEmiNR} al transporte sin mirar el tipo, y con el motivo 5
 * (importación) escribía {@code dNuDespImp} en el {@code gTransp} de la factura.</li>
 * <li><b>I7-279</b>: además de E500a, la validación pedía completar el grupo que no se debe cargar (JBS-E-27, JBS-E-28) y,
 * con transporte y motivo 5, el despacho de importación (JBS-E-150).</li>
 * </ul>
 *
 * <p>Los casos salen de las fichas: DE-6 de la batería (factura) con un {@code gCamNRE} que solo trae el motivo, y con el
 * transporte de DE-23 (la remisión de la batería).</p>
 */
public class RemisionAjenaEnFacturaTest {

    private static final SifenConfig SIN_VALIDACION = FixturesSifen.configuracion();
    private static final SifenConfig CON_VALIDACION = FixturesSifen.configuracionConValidacion();
    private static final String DESPACHO = "1234567890123456";

    /** DE-6 con un {@code gCamNRE} que solo trae el motivo y, si se pide, el transporte de la remisión con un despacho. */
    private static DocumentoElectronico factura(TiMotivTras motivo, boolean conTransporte) {
        DocumentoElectronico de = CasosDePrueba.facturaPygB2cSinRedondeo();
        de.getgDatGralOpe().getgEmis().setdNomEmi(CasosFase12.LEYENDA_EMISOR);
        TgCamNRE nre = new TgCamNRE();
        nre.setiMotEmiNR(motivo);
        de.getgDtipDE().setgCamNRE(nre);
        if (conTransporte) {
            TgTransp tr = CasosDePrueba.notaRemision().getgDtipDE().getgTransp();
            tr.setdNuDespImp(DESPACHO);
            de.getgDtipDE().setgTransp(tr);
        }
        return de;
    }

    private static Set<String> errores(DocumentoElectronico de) {
        ValidationResult r = DEValidator.standard().validate(de, FixturesSifen.contexto(CON_VALIDACION));
        Set<String> codigos = new TreeSet<>();
        for (ValidationError e : r.getErrors()) {
            if (e.isError()) {
                codigos.add(e.getCode());
            }
        }
        return codigos;
    }

    /** E7-17: armada con la validación apagada, la factura con transporte y un {@code gCamNRE} de motivo 5 no escribe {@code dNuDespImp}. */
    @Test
    public void laFacturaNoEscribeElDespachoDeUnaRemisionAjena() throws Exception {
        String xml = factura(TiMotivTras.IMPORTACION, true).generarXml(FixturesSifen.contexto(SIN_VALIDACION), SIN_VALIDACION);
        Assertions.assertNotNull(XmlCanonico.texto(xml, "iModTrans"), "premisa: la factura escribe su gTransp");
        Assertions.assertNull(XmlCanonico.texto(xml, "dNuDespImp"), "dNuDespImp no se escribe fuera de la remisión");
        Assertions.assertNull(XmlCanonico.texto(xml, "iMotEmiNR"), "premisa: gCamNRE no se escribe en la factura");
    }

    /** E7-17, lo que no cambia: en la remisión con motivo 5, {@code dNuDespImp} se sigue escribiendo. */
    @Test
    public void laRemisionConMotivo5SigueEscribiendoElDespacho() throws Exception {
        DocumentoElectronico nr = CasosDePrueba.notaRemision();
        nr.getgDtipDE().getgCamNRE().setiMotEmiNR(TiMotivTras.IMPORTACION);
        nr.getgDtipDE().getgTransp().setdNuDespImp(DESPACHO);
        String xml = nr.generarXml(FixturesSifen.contexto(SIN_VALIDACION), SIN_VALIDACION);
        Assertions.assertEquals(DESPACHO, XmlCanonico.texto(xml, "dNuDespImp"));
    }

    /** I7-279: una factura con un {@code gCamNRE} que solo trae el motivo 1 da solo E500a (antes, también JBS-E-27 y JBS-E-28). */
    @Test
    public void unaFacturaConUnGrupoDeRemisionDaSoloE500a() {
        DocumentoElectronico sinGrupo = factura(TiMotivTras.TRASLADO_POR_VENTAS, false);
        sinGrupo.getgDtipDE().setgCamNRE(null);
        Assertions.assertEquals(Set.of(), errores(sinGrupo), "premisa: sin el grupo, la factura valida sin errores");
        Assertions.assertEquals(Set.of("E500a"), errores(factura(TiMotivTras.TRASLADO_POR_VENTAS, false)));
    }

    /**
     * I7-279: con transporte y motivo 5, la factura da solo E500a (antes, también JBS-E-27, JBS-E-28 y JBS-E-150, que pedía
     * el despacho de importación). Sin despacho, para que JBS-E-150 se viera si se exigiera.
     */
    @Test
    public void conTransporteYMotivo5TampocoPideElDespacho() {
        DocumentoElectronico conTransporte = factura(TiMotivTras.IMPORTACION, true);
        conTransporte.getgDtipDE().getgTransp().setdNuDespImp(null);
        DocumentoElectronico sinGrupo = factura(TiMotivTras.IMPORTACION, true);
        sinGrupo.getgDtipDE().getgTransp().setdNuDespImp(null);
        sinGrupo.getgDtipDE().setgCamNRE(null);
        Set<String> base = errores(sinGrupo);
        Set<String> esperados = new TreeSet<>(base);
        esperados.add("E500a");
        Assertions.assertEquals(esperados, errores(conTransporte), "con el grupo ajeno solo se suma E500a a " + base);
    }

    /** I7-279, lo que no cambia: en la remisión, sin el responsable ni los kilómetros, JBS-E-27 y JBS-E-28 siguen. */
    @Test
    public void enLaRemisionLasReglasDelGrupoSiguen() {
        DocumentoElectronico nr = CasosDePrueba.notaRemision();
        nr.getgDatGralOpe().getgEmis().setdNomEmi(CasosFase12.LEYENDA_EMISOR);
        nr.getgDtipDE().getgCamNRE().setiRespEmiNR(null);
        nr.getgDtipDE().getgCamNRE().setdKmR(0);
        nr.getgDtipDE().getgCamNRE().setiMotEmiNR(TiMotivTras.IMPORTACION);
        Set<String> codigos = errores(nr);
        Assertions.assertTrue(codigos.containsAll(Set.of("JBS-E-27", "JBS-E-28", "JBS-E-150")), codigos.toString());
    }
}
