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
 * tablas de listas, raíz y objetos de los 22 grupos de la factura y las notas y de los 7 de la remisión, el transporte y
 * la autofactura (Fase 4), la lista cerrada «sin traducción», los siete prefijos excluidos y los bordes. El test de rutas completo, contra todas las reglas del catálogo, es de §5.5.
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

    /**
     * Fase 4 (§4.2, E4, E6 y E10 del MT): la remisión, el transporte y la autofactura, fila por fila de las tablas del
     * diseño. Reemplaza al test de la Fase 3 que fijaba que estas rutas se devolvían igual.
     */
    @Test
    public void remisionTransporteYAutofactura() {
        // listas
        traduce("gDtipDE.gTransp.gCamEnt[]", "transporte.entregas");
        traduce("gDtipDE.gTransp.gCamEnt", "transporte.entregas");
        traduce("gDtipDE.gTransp.gVehTras[]", "transporte.vehiculos");
        // raíz: los datos sueltos de la remisión (gCamNRE no es un objeto de la entrada)
        traduce("gDtipDE.gCamNRE.iMotEmiNR", "motivoTraslado");
        traduce("gDtipDE.gCamNRE.dDesMotEmiNR", "descripcionMotivoTraslado");
        traduce("gDtipDE.gCamNRE.iRespEmiNR", "responsableEmision");
        traduce("gDtipDE.gCamNRE.dKmR", "kilometros");
        traduce("gDtipDE.gCamNRE.dFecEm", "fechaFactura");
        // objetos
        traduce("gDtipDE.gCamAE", "vendedor");
        traduce("gDtipDE.gCamAE.iNatVen", "vendedor");
        String[][] vendedor = {
            {"iTipIDVen", "tipoDocumento"}, {"dNumIDVen", "numeroDocumento"}, {"dNomVen", "nombre"}, {"dDirVen", "direccion"},
            {"dNumCasVen", "numeroCasa"}, {"cDepVen", "ubicacion.departamento"}, {"cDisVen", "ubicacion.distrito"},
            {"dDesDisVen", "ubicacion.descripcionDistrito"}, {"cCiuVen", "ubicacion.ciudad"},
            {"dDesCiuVen", "ubicacion.descripcionCiudad"}, {"dDirProv", "direccionTransaccion"},
            {"cDepProv", "ubicacionTransaccion.departamento"}, {"cDisProv", "ubicacionTransaccion.distrito"},
            {"dDesDisProv", "ubicacionTransaccion.descripcionDistrito"}, {"cCiuProv", "ubicacionTransaccion.ciudad"},
            {"dDesCiuProv", "ubicacionTransaccion.descripcionCiudad"},
        };
        for (String[] f : vendedor) {
            traduce("gDtipDE.gCamAE." + f[0], "vendedor." + f[1]);
        }
        traduce("gDtipDE.gTransp", "transporte");
        String[][] transporte = {
            {"iTipTrans", "tipo"}, {"iModTrans", "modalidad"}, {"iRespFlete", "responsableFlete"},
            {"cCondNeg", "condicionNegociacion"}, {"dNuManif", "numeroManifiesto"}, {"dNuDespImp", "numeroDespacho"},
            {"dIniTras", "inicioTraslado"}, {"dFinTras", "finTraslado"}, {"cPaisDest", "paisDestino"},
        };
        for (String[] f : transporte) {
            traduce("gDtipDE.gTransp." + f[0], "transporte." + f[1]);
        }
        traduce("gDtipDE.gTransp.gCamSal", "transporte.salida");
        traduce("gDtipDE.gTransp.gCamEnt[1]", "transporte.entregas[1]");
        for (String suf : List.of("Sal", "Ent")) {
            String mt = suf.equals("Sal") ? "gDtipDE.gTransp.gCamSal." : "gDtipDE.gTransp.gCamEnt[2].";
            String en = suf.equals("Sal") ? "transporte.salida." : "transporte.entregas[2].";
            String[][] local = {
                {"dDirLoc", "direccion"}, {"dNumCas", "numeroCasa"}, {"dComp1", "complementoDireccion1"},
                {"dComp2", "complementoDireccion2"}, {"cDep", "ubicacion.departamento"}, {"cDis", "ubicacion.distrito"},
                {"dDesDis", "ubicacion.descripcionDistrito"}, {"cCiu", "ubicacion.ciudad"},
                {"dDesCiu", "ubicacion.descripcionCiudad"}, {"dTel", "telefono"},
            };
            for (String[] f : local) {
                traduce(mt + f[0] + suf, en + f[1]);
            }
        }
        traduce("gDtipDE.gTransp.gCamEnt[].dDirLocEnt", "transporte.entregas[].direccion");
        traduce("gDtipDE.gTransp.gVehTras[0]", "transporte.vehiculos[0]");
        String[][] vehiculo = {
            {"dTiVehTras", "tipo"}, {"dMarVeh", "marca"}, {"dTipIdenVeh", "tipoIdentificacion"},
            {"dNroIDVeh", "identificacion"}, {"dAdicVeh", "datosAdicionales"}, {"dNroMatVeh", "matricula"},
            {"dNroVuelo", "numeroVuelo"},
        };
        for (String[] f : vehiculo) {
            traduce("gDtipDE.gTransp.gVehTras[3]." + f[0], "transporte.vehiculos[3]." + f[1]);
        }
        traduce("gDtipDE.gTransp.gCamTrans", "transporte.transportista");
        traduce("gDtipDE.gTransp.gCamTrans.iNatTrans", "transporte.transportista");
        String[][] transportista = {
            {"dNomTrans", "nombre"}, {"dRucTrans", "ruc"}, {"dDVTrans", "dv"}, {"iTipIDTrans", "tipoDocumento"},
            {"dNumIDTrans", "numeroDocumento"}, {"cNacTrans", "nacionalidad"}, {"dDomFisc", "domicilioFiscal"},
            {"dNumIDChof", "documentoChofer"}, {"dNomChof", "nombreChofer"}, {"dDirChof", "direccionChofer"},
            {"dNombAg", "nombreAgente"}, {"dRucAg", "rucAgente"}, {"dDVAg", "dvAgente"}, {"dDirAge", "direccionAgente"},
        };
        for (String[] f : transportista) {
            traduce("gDtipDE.gTransp.gCamTrans." + f[0], "transporte.transportista." + f[1]);
        }
        // la constancia del documento asociado
        traduce("gCamDEAsoc[0].iTipCons", "documentosAsociados[0].tipoConstancia");
        traduce("gCamDEAsoc[0].dNumCons", "documentosAsociados[0].numeroConstancia");
    }

    /** Fase 4, negativos: lo que no tiene equivalente en estos grupos se devuelve igual. */
    @Test
    public void remisionTransporteYAutofacturaSinTraduccion() {
        for (String ruta : List.of("gDtipDE.gCamNRE", "gDtipDE.gCamNRE.dDesRespEmiNR", "gDtipDE.gTransp.dDesTipTrans",
                "gDtipDE.gTransp.gCamSal.dDesDepSal", "gDtipDE.gTransp.gCamEnt[].dDesDepEnt",
                "gDtipDE.gTransp.gCamEnt[0].dDesDepEnt", "gDtipDE.gCamAE.dDesNatVen", "gDtipDE.gCamAE.dDesDepProv",
                "gDtipDE.gTransp.gCamTrans.dDesNacTrans", "gDtipDE.gTransp.gCamSal[0].dDirLocSal",
                "gDtipDE.gTransp.gCamSal.dDirLocEnt", "gDtipDE.gCamAE.dRucVen", "gDtipDE.gTransp.gVehTras.otro")) {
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
