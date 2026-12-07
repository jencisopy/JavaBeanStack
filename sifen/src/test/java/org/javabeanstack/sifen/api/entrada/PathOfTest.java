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
package org.javabeanstack.sifen.api.entrada;

import java.util.List;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * {@link EntradaDE#pathOf(String)} (plan JBSENT, §3.2; diseño, «Tabla de rutas de {@code pathOf}»): las filas de las
 * tablas de listas, raíz y objetos de los 22 grupos de la factura y las notas, la lista cerrada «sin traducción», los
 * siete prefijos excluidos y los bordes. El test de rutas completo, contra todas las reglas del catálogo, es de §5.5.
 */
public class PathOfTest {

    private static void traduce(String mt, String entrada) {
        Assertions.assertEquals(entrada, EntradaDE.pathOf(mt), mt);
    }

    private static void igual(String mt) {
        Assertions.assertEquals(mt, EntradaDE.pathOf(mt), mt);
    }

    @Test
    public void listas() {
        traduce("gDtipDE.gCamItem[]", "items");
        traduce("gDtipDE.gCamItem", "items");
        traduce("gDtipDE.gCamCond.gPaConEIni[]", "pagos");
        traduce("gCamDEAsoc[]", "documentosAsociados");
        traduce("gDatGralOpe.gEmis.gActEco[]", "emisor.actividades");
        traduce("gDtipDE.gCamCond.gPagCred.gCuotas[]", "credito.cuotas");
    }

    @Test
    public void raizYDatosSueltos() {
        String[][] filas = {
            {"dFecFirma", "fechaFirma"}, {"dSisFact", "sistemaFacturacion"}, {"gOpeDE.iTipEmi", "tipoEmision"},
            {"gOpeDE.dCodSeg", "codigoSeguridad"}, {"gOpeDE.dInfoEmi", "infoEmisor"}, {"gOpeDE.dInfoFisc", "infoFisco"},
            {"gTimb.iTiDE", "tipoDocumento"}, {"gTimb.dNumTim", "numeroTimbrado"}, {"gTimb.dEst", "establecimiento"},
            {"gTimb.dPunExp", "punto"}, {"gTimb.dNumDoc", "numero"}, {"gTimb.dSerieNum", "serie"},
            {"gTimb.dFeIniT", "inicioTimbrado"}, {"gDatGralOpe.dFeEmiDE", "fechaEmision"},
            {"gDatGralOpe.gOpeCom.iTipTra", "tipoTransaccion"}, {"gDatGralOpe.gOpeCom.iTImp", "tipoImpuesto"},
            {"gDatGralOpe.gOpeCom.cMoneOpe", "moneda"}, {"gDatGralOpe.gOpeCom.dCondTiCam", "tipoCambio"},
            {"gDatGralOpe.gOpeCom.dTiCam", "tipoCambio"}, {"gDatGralOpe.gOpeCom.iCondAnt", "condicionAnticipo"},
            {"gDtipDE.gCamFE.iIndPres", "indicadorPresencia"}, {"gDtipDE.gCamFE.dDesIndPres", "descripcionPresencia"},
            {"gDtipDE.gCamFE.dFecEmNR", "fechaEmisionRemision"}, {"gDtipDE.gCamNCDE.iMotEmi", "motivo"},
            {"gDtipDE.gCamCond", "condicion"}, {"gDtipDE.gCamCond.iCondOpe", "condicion"}, {"gTotSub.dComi", "comision"},
        };
        for (String[] f : filas) {
            traduce(f[0], f[1]);
        }
    }

    @Test
    public void objetos() {
        traduce("gDatGralOpe.gEmis", "emisor");
        traduce("gDatGralOpe.gEmis.dRucEm", "emisor.ruc");
        traduce("gDatGralOpe.gEmis.dDVEmi", "emisor.dv");
        traduce("gDatGralOpe.gEmis.cDepEmi", "emisor.ubicacion.departamento");
        traduce("gDatGralOpe.gEmis.dDesCiuEmi", "emisor.ubicacion.descripcionCiudad");
        traduce("gDatGralOpe.gEmis.gActEco[0].cActEco", "emisor.actividades[0].codigo");
        traduce("gDatGralOpe.gEmis.gActEco[].dDesActEco", "emisor.actividades[].descripcion");
        traduce("gDatGralOpe.gDatRec", "receptor");
        traduce("gDatGralOpe.gDatRec.iNatRec", "receptor");
        traduce("gDatGralOpe.gDatRec.dNumCasRec", "receptor.numeroCasa");
        traduce("gDatGralOpe.gDatRec.cDisRec", "receptor.ubicacion.distrito");
        traduce("gDatGralOpe.gDatRec.dCodCliente", "receptor.codigoCliente");
        traduce("gDtipDE.gCamItem[2].dCantProSer", "items[2].cantidad");
        traduce("gDtipDE.gCamItem[].dCantProSer", "items[].cantidad");
        traduce("gDtipDE.gCamItem[0].gValorItem", "items[0].precioUnitario");
        traduce("gDtipDE.gCamItem[0].gValorItem.dPUniProSer", "items[0].precioUnitario");
        traduce("gDtipDE.gCamItem[1].gValorItem.dTiCamIt", "items[1].tipoCambio");
        traduce("gDtipDE.gCamItem[1].gValorItem.gValorRestaItem.dDescGloItem", "items[1].descuentoGlobal");
        traduce("gDtipDE.gCamItem[1].gValorItem.gValorRestaItem.dAntGloPreUniIt", "items[1].anticipoGlobal");
        traduce("gDtipDE.gCamItem[3].gCamIVA", "items[3].afectacionIva");
        traduce("gDtipDE.gCamItem[3].gCamIVA.dPropIVA", "items[3].proporcionIva");
        traduce("gDtipDE.gCamItem[0].cRelMerc", "items[0].relevanciaMercaderia");
        traduce("gDtipDE.gCamItem[0].dCDCAnticipo", "items[0].cdcAnticipo");
        traduce("gDtipDE.gCamCond.gPaConEIni[1]", "pagos[1]");
        traduce("gDtipDE.gCamCond.gPaConEIni[1].dMonTiPag", "pagos[1].monto");
        traduce("gDtipDE.gCamCond.gPaConEIni[0].gPagTarCD", "pagos[0].tarjeta");
        traduce("gDtipDE.gCamCond.gPaConEIni[0].gPagTarCD.dCodAuOpe", "pagos[0].tarjeta.codigoAutorizacion");
        traduce("gDtipDE.gCamCond.gPaConEIni[0].gPagCheq.dNumCheq", "pagos[0].cheque.numero");
        traduce("gDtipDE.gCamCond.gPagCred", "credito");
        traduce("gDtipDE.gCamCond.gPagCred.iCondCred", "credito");
        traduce("gDtipDE.gCamCond.gPagCred.dCuotas", "credito.cantidadCuotas");
        traduce("gDtipDE.gCamCond.gPagCred.dMonEnt", "credito.entregaInicial");
        traduce("gDtipDE.gCamCond.gPagCred.gCuotas[1].dMonCuota", "credito.cuotas[1].monto");
        traduce("gDtipDE.gCamCond.gPagCred.gCuotas[1].dVencCuo", "credito.cuotas[1].vencimiento");
        traduce("gDtipDE.gCamCond.gPagCred.gCuotas[1].cMoneCuo", "credito.monedaCuotas");
        traduce("gDtipDE.gCamCond.gPagCred.gCuotas[].cMoneCuo", "credito.monedaCuotas");
        traduce("gCamDEAsoc[0]", "documentosAsociados[0]");
        traduce("gCamDEAsoc[0].iTipDocAso", "documentosAsociados[0]");
        traduce("gCamDEAsoc[1].dCdCDERef", "documentosAsociados[1].cdc");
        traduce("gCamDEAsoc[1].iTipoDocAso", "documentosAsociados[1].tipoDocumentoImpreso");
        traduce("gCamDEAsoc[1].dNumControl", "documentosAsociados[1].numeroControl");
    }

    /** La lista cerrada «sin traducción» del diseño (78 rutas) se devuelve igual. */
    @Test
    public void sinTraduccion() {
        List<String> lista = List.of("rDE.dVerFor", "Id", "dDVId", "gOpeDE", "gOpeDE.dDesTipEmi", "gTimb", "gTimb.dDesTiDE",
                "gDatGralOpe", "gDatGralOpe.gOpeCom", "gDatGralOpe.gOpeCom.dDesTipTra", "gDatGralOpe.gOpeCom.dDesTImp",
                "gDatGralOpe.gOpeCom.dDesMoneOpe", "gDatGralOpe.gOpeCom.dDesCondAnt", "gDatGralOpe.gEmis.dDesDepEmi",
                "gDatGralOpe.gDatRec.dDesPaisRe", "gDatGralOpe.gDatRec.dDesDepRec", "gDtipDE", "gDtipDE.gCamFE",
                "gDtipDE.gCamAE.dDesNatVen", "gDtipDE.gCamAE.dDTipIDVen", "gDtipDE.gCamAE.dDesDepVen",
                "gDtipDE.gCamAE.dDesDepProv", "gDtipDE.gCamNCDE", "gDtipDE.gCamNCDE.dDesMotEmi", "gDtipDE.gCamNRE",
                "gDtipDE.gCamNRE.dDesRespEmiNR", "gDtipDE.gCamCond.dDCondOpe", "gDtipDE.gCamCond.gPaConEIni[].dDMoneTiPag",
                "gDtipDE.gCamCond.gPagCred.dDCondCred", "gDtipDE.gCamCond.gPagCred.gCuotas[].dDMoneCuo",
                "gDtipDE.gCamItem[].dDncpG", "gDtipDE.gCamItem[].dDncpE", "gDtipDE.gCamItem[].dDesUniMed",
                "gDtipDE.gCamItem[].dDesPaisOrig", "gDtipDE.gCamItem[].dDesRelMerc",
                "gDtipDE.gCamItem[].gValorItem.dTotBruOpeItem", "gDtipDE.gCamItem[].gValorItem.gValorRestaItem.dPorcDesIt",
                "gDtipDE.gCamItem[].gValorItem.gValorRestaItem.dTotOpeItem",
                "gDtipDE.gCamItem[].gValorItem.gValorRestaItem.dTotOpeGs", "gDtipDE.gCamItem[].gCamIVA.dDesAfecIVA",
                "gDtipDE.gCamItem[].gCamIVA.dBasGravIVA", "gDtipDE.gCamItem[].gCamIVA.dLiqIVAItem",
                "gDtipDE.gCamItem[].gCamIVA.dBasExe", "gDtipDE.gTransp.dDesTipTrans", "gDtipDE.gTransp.dDesModTrans",
                "gDtipDE.gTransp.dDesPaisDest", "gDtipDE.gTransp.gCamSal.dDesDepSal", "gDtipDE.gTransp.gCamEnt[].dDesDepEnt",
                "gDtipDE.gTransp.gCamTrans.dDTipIDTrans", "gDtipDE.gTransp.gCamTrans.dDesNacTrans", "gTotSub",
                "gTotSub.dSubExe", "gTotSub.dSubExo", "gTotSub.dSub5", "gTotSub.dSub10", "gTotSub.dTotOpe",
                "gTotSub.dTotDesc", "gTotSub.dTotDescGlotem", "gTotSub.dTotAntItem", "gTotSub.dTotAnt",
                "gTotSub.dPorcDescTotal", "gTotSub.dDescTotal", "gTotSub.dAnticipo", "gTotSub.dRedon", "gTotSub.dTotGralOpe",
                "gTotSub.dIVA5", "gTotSub.dIVA10", "gTotSub.dTotIVA", "gTotSub.dBaseGrav5", "gTotSub.dBaseGrav10",
                "gTotSub.dTBasGraIVA", "gTotSub.dTotalGs", "gCamDEAsoc[].dDesTipDocAso", "gCamDEAsoc[].dDTipoDocAso",
                "gCamDEAsoc[].dNumComRet", "gCamDEAsoc[].dNumResCF", "gCamDEAsoc[].dDesTipCons", "gCamDEAsoc[].dRucFus");
        Assertions.assertEquals(78, lista.size());
        for (String ruta : lista) {
            igual(ruta);
        }
        // y con índice concreto, igual
        igual("gDtipDE.gCamItem[4].gCamIVA.dBasGravIVA");
    }

    /** Los siete prefijos de grupos excluidos se devuelven igual. */
    @Test
    public void prefijosExcluidos() {
        for (String ruta : List.of("gDtipDE.gCamFE.gCompPub.dModCont", "gDtipDE.gCamEsp", "gCamGen.dOrdCompra",
                "gDatGralOpe.gEmis.gRespDE.iTipIDRespDE", "gDatGralOpe.gOpeCom.gOblAfe[0].cOblAfe",
                "gDtipDE.gCamItem[0].gRasMerc.dNumLote", "gDtipDE.gCamItem[].gVehNuevo.dChasis")) {
            igual(ruta);
        }
    }

    /** Lo de la remisión, el transporte y la autofactura se traduce en la Fase 4 (§4.2): hasta entonces, igual. */
    @Test
    public void gruposDeLaFase4SeDevuelvenIgual() {
        for (String ruta : List.of("gDtipDE.gCamNRE.iMotEmiNR", "gDtipDE.gTransp", "gDtipDE.gTransp.gCamSal.dDirLocSal",
                "gDtipDE.gTransp.gVehTras[0].dMarVeh", "gDtipDE.gCamAE", "gDtipDE.gCamAE.dNomVen")) {
            igual(ruta);
        }
    }

    /** Bordes: null da null; una ruta desconocida o mal formada se devuelve igual y nunca lanza. */
    @Test
    public void bordes() {
        Assertions.assertNull(EntradaDE.pathOf(null));
        for (String ruta : List.of("", "DE", ".", "gTimb.", "gDtipDE.gCamItem[x].dCantProSer", "gDtipDE.gCamItem[2",
                "gDtipDE.gCamItem]2[.dCantProSer", "gTimb[0].dEst", "gDatGralOpe.gEmis[1].dRucEm", "gDtipDE..gCamItem",
                "gDtipDE.gCamItem[-1].dCantProSer", "gTimb.dEst.otro")) {
            igual(ruta);
        }
    }
}
