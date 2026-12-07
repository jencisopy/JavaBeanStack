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

/**
 * La lista cerrada «sin traducción» de {@code EntradaDE.pathOf} (plan JBSENT, §5.5; diseño
 * {@code Jbs_sifen_entrada_neutra.md}, «Tabla de rutas de {@code pathOf}»): las <b>78</b> rutas de reglas del catálogo
 * que {@code pathOf} devuelve igual y los <b>7</b> prefijos de grupos excluidos. La usan {@code PathOfTest} y
 * {@code RutasDelCatalogoTest}; se copia tal cual del diseño.
 */
public final class RutasSinTraduccion {

    /** Las 78 rutas sin traducción. */
    public static final List<String> LISTA = List.of(
            "rDE.dVerFor", "Id", "dDVId", "gOpeDE", "gOpeDE.dDesTipEmi", "gTimb", "gTimb.dDesTiDE",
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

    /** Los 7 prefijos de grupos excluidos: toda ruta que empieza con uno de ellos se devuelve igual. */
    public static final List<String> PREFIJOS = List.of("gDtipDE.gCamFE.gCompPub", "gDtipDE.gCamEsp", "gCamGen",
            "gDatGralOpe.gEmis.gRespDE", "gDatGralOpe.gOpeCom.gOblAfe", "gDtipDE.gCamItem[].gRasMerc",
            "gDtipDE.gCamItem[].gVehNuevo");

    private RutasSinTraduccion() {
    }
}
