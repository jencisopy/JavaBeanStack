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
package org.javabeanstack.sifen.internal.xml;

import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.beans.EventosDE;
import org.javabeanstack.sifen.core.beans.response.RespuestaConsultaDE;
import org.javabeanstack.sifen.core.beans.response.RespuestaConsultaLoteDE;
import org.javabeanstack.sifen.core.beans.response.RespuestaConsultaRUC;
import org.javabeanstack.sifen.core.beans.response.RespuestaRecepcionDE;
import org.javabeanstack.sifen.core.beans.response.RespuestaRecepcionEvento;
import org.javabeanstack.sifen.core.beans.response.RespuestaRecepcionLoteDE;
import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.de.TdDatGralOpe;
import org.javabeanstack.sifen.core.fields.request.de.TgActEco;
import org.javabeanstack.sifen.core.fields.request.de.TgCamAE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamCarg;
import org.javabeanstack.sifen.core.fields.request.de.TgCamCond;
import org.javabeanstack.sifen.core.fields.request.de.TgCamDEAsoc;
import org.javabeanstack.sifen.core.fields.request.de.TgCamEnt;
import org.javabeanstack.sifen.core.fields.request.de.TgCamEsp;
import org.javabeanstack.sifen.core.fields.request.de.TgCamFE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamGen;
import org.javabeanstack.sifen.core.fields.request.de.TgCamIVA;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgCamNCDE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamNRE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamSal;
import org.javabeanstack.sifen.core.fields.request.de.TgCamTrans;
import org.javabeanstack.sifen.core.fields.request.de.TgCompPub;
import org.javabeanstack.sifen.core.fields.request.de.TgCuotas;
import org.javabeanstack.sifen.core.fields.request.de.TgDatRec;
import org.javabeanstack.sifen.core.fields.request.de.TgDtipDE;
import org.javabeanstack.sifen.core.fields.request.de.TgEmis;
import org.javabeanstack.sifen.core.fields.request.de.TgGrupAdi;
import org.javabeanstack.sifen.core.fields.request.de.TgGrupEner;
import org.javabeanstack.sifen.core.fields.request.de.TgGrupPolSeg;
import org.javabeanstack.sifen.core.fields.request.de.TgGrupSeg;
import org.javabeanstack.sifen.core.fields.request.de.TgGrupSup;
import org.javabeanstack.sifen.core.fields.request.de.TgOblAfe;
import org.javabeanstack.sifen.core.fields.request.de.TgOpeCom;
import org.javabeanstack.sifen.core.fields.request.de.TgOpeDE;
import org.javabeanstack.sifen.core.fields.request.de.TgPaConEIni;
import org.javabeanstack.sifen.core.fields.request.de.TgPagCheq;
import org.javabeanstack.sifen.core.fields.request.de.TgPagCred;
import org.javabeanstack.sifen.core.fields.request.de.TgPagTarCD;
import org.javabeanstack.sifen.core.fields.request.de.TgRasMerc;
import org.javabeanstack.sifen.core.fields.request.de.TgRespDE;
import org.javabeanstack.sifen.core.fields.request.de.TgTimb;
import org.javabeanstack.sifen.core.fields.request.de.TgTotSub;
import org.javabeanstack.sifen.core.fields.request.de.TgTransp;
import org.javabeanstack.sifen.core.fields.request.de.TgValorItem;
import org.javabeanstack.sifen.core.fields.request.de.TgValorRestaItem;
import org.javabeanstack.sifen.core.fields.request.de.TgVehNuevo;
import org.javabeanstack.sifen.core.fields.request.de.TgVehTras;
import org.javabeanstack.sifen.core.fields.request.event.TgGroupTiEvt;
import org.javabeanstack.sifen.core.fields.request.event.TrGeDevCCFFCue;
import org.javabeanstack.sifen.core.fields.request.event.TrGeDevCCFFDev;
import org.javabeanstack.sifen.core.fields.request.event.TrGesEve;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeAnt;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeCan;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeCCFF;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeConf;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeDescon;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeDisconf;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeInu;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeNom;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeNotRec;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeRem;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeRetAce;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeRetAnu;
import org.javabeanstack.sifen.core.fields.request.event.TrGeVeTr;
import org.javabeanstack.sifen.core.fields.response.TgResProc;
import org.javabeanstack.sifen.core.fields.response.TxProtDe;
import org.javabeanstack.sifen.core.fields.response.batch.TgResProcLote;
import org.javabeanstack.sifen.core.fields.response.de.TrContEv;
import org.javabeanstack.sifen.core.fields.response.de.TxContenDE;
import org.javabeanstack.sifen.core.fields.response.de.TxContenEv;
import org.javabeanstack.sifen.core.fields.response.event.TgResProcEVe;
import org.javabeanstack.sifen.core.fields.response.ruc.TxContRuc;
import org.javabeanstack.sifen.internal.response.BaseResponse;
import org.javabeanstack.sifen.internal.response.SifenObjectBase;
import org.javabeanstack.sifen.internal.xml.de.TdDatGralOpeXml;
import org.javabeanstack.sifen.internal.xml.de.TgActEcoXml;
import org.javabeanstack.sifen.internal.xml.de.TgCamAEXml;
import org.javabeanstack.sifen.internal.xml.de.TgCamCargXml;
import org.javabeanstack.sifen.internal.xml.de.TgCamCondXml;
import org.javabeanstack.sifen.internal.xml.de.TgCamDEAsocXml;
import org.javabeanstack.sifen.internal.xml.de.TgCamEntXml;
import org.javabeanstack.sifen.internal.xml.de.TgCamEspXml;
import org.javabeanstack.sifen.internal.xml.de.TgCamFEXml;
import org.javabeanstack.sifen.internal.xml.de.TgCamGenXml;
import org.javabeanstack.sifen.internal.xml.de.TgCamIVAXml;
import org.javabeanstack.sifen.internal.xml.de.TgCamItemXml;
import org.javabeanstack.sifen.internal.xml.de.TgCamNCDEXml;
import org.javabeanstack.sifen.internal.xml.de.TgCamNREXml;
import org.javabeanstack.sifen.internal.xml.de.TgCamSalXml;
import org.javabeanstack.sifen.internal.xml.de.TgCamTransXml;
import org.javabeanstack.sifen.internal.xml.de.TgCompPubXml;
import org.javabeanstack.sifen.internal.xml.de.TgCuotasXml;
import org.javabeanstack.sifen.internal.xml.de.TgDatRecXml;
import org.javabeanstack.sifen.internal.xml.de.TgDtipDEXml;
import org.javabeanstack.sifen.internal.xml.de.TgEmisXml;
import org.javabeanstack.sifen.internal.xml.de.TgGrupAdiXml;
import org.javabeanstack.sifen.internal.xml.de.TgGrupEnerXml;
import org.javabeanstack.sifen.internal.xml.de.TgGrupPolSegXml;
import org.javabeanstack.sifen.internal.xml.de.TgGrupSegXml;
import org.javabeanstack.sifen.internal.xml.de.TgGrupSupXml;
import org.javabeanstack.sifen.internal.xml.de.TgOblAfeXml;
import org.javabeanstack.sifen.internal.xml.de.TgOpeComXml;
import org.javabeanstack.sifen.internal.xml.de.TgOpeDEXml;
import org.javabeanstack.sifen.internal.xml.de.TgPaConEIniXml;
import org.javabeanstack.sifen.internal.xml.de.TgPagCheqXml;
import org.javabeanstack.sifen.internal.xml.de.TgPagCredXml;
import org.javabeanstack.sifen.internal.xml.de.TgPagTarCDXml;
import org.javabeanstack.sifen.internal.xml.de.TgRasMercXml;
import org.javabeanstack.sifen.internal.xml.de.TgRespDEXml;
import org.javabeanstack.sifen.internal.xml.de.TgTimbXml;
import org.javabeanstack.sifen.internal.xml.de.TgTotSubXml;
import org.javabeanstack.sifen.internal.xml.de.TgTranspXml;
import org.javabeanstack.sifen.internal.xml.de.TgValorItemXml;
import org.javabeanstack.sifen.internal.xml.de.TgValorRestaItemXml;
import org.javabeanstack.sifen.internal.xml.de.TgVehNuevoXml;
import org.javabeanstack.sifen.internal.xml.de.TgVehTrasXml;
import org.javabeanstack.sifen.internal.xml.event.TgGroupTiEvtXml;
import org.javabeanstack.sifen.internal.xml.event.TrGeDevCCFFCueXml;
import org.javabeanstack.sifen.internal.xml.event.TrGeDevCCFFDevXml;
import org.javabeanstack.sifen.internal.xml.event.TrGesEveXml;
import org.javabeanstack.sifen.internal.xml.event.TrGeVeAntXml;
import org.javabeanstack.sifen.internal.xml.event.TrGeVeCanXml;
import org.javabeanstack.sifen.internal.xml.event.TrGeVeCCFFXml;
import org.javabeanstack.sifen.internal.xml.event.TrGeVeConfXml;
import org.javabeanstack.sifen.internal.xml.event.TrGeVeDesconXml;
import org.javabeanstack.sifen.internal.xml.event.TrGeVeDisconfXml;
import org.javabeanstack.sifen.internal.xml.event.TrGeVeInuXml;
import org.javabeanstack.sifen.internal.xml.event.TrGeVeNomXml;
import org.javabeanstack.sifen.internal.xml.event.TrGeVeNotRecXml;
import org.javabeanstack.sifen.internal.xml.event.TrGeVeRemXml;
import org.javabeanstack.sifen.internal.xml.event.TrGeVeRetAceXml;
import org.javabeanstack.sifen.internal.xml.event.TrGeVeRetAnuXml;
import org.javabeanstack.sifen.internal.xml.event.TrGeVeTrXml;
import org.javabeanstack.sifen.internal.xml.response.BaseResponseXml;
import org.javabeanstack.sifen.internal.xml.response.RespuestaConsultaDEXml;
import org.javabeanstack.sifen.internal.xml.response.RespuestaConsultaLoteDEXml;
import org.javabeanstack.sifen.internal.xml.response.RespuestaConsultaRUCXml;
import org.javabeanstack.sifen.internal.xml.response.RespuestaRecepcionDEXml;
import org.javabeanstack.sifen.internal.xml.response.RespuestaRecepcionEventoXml;
import org.javabeanstack.sifen.internal.xml.response.RespuestaRecepcionLoteDEXml;
import org.javabeanstack.sifen.internal.xml.response.TgResProcEVeXml;
import org.javabeanstack.sifen.internal.xml.response.TgResProcLoteXml;
import org.javabeanstack.sifen.internal.xml.response.TgResProcXml;
import org.javabeanstack.sifen.internal.xml.response.TrContEvXml;
import org.javabeanstack.sifen.internal.xml.response.TxContRucXml;
import org.javabeanstack.sifen.internal.xml.response.TxContenDEXml;
import org.javabeanstack.sifen.internal.xml.response.TxContenEvXml;
import org.javabeanstack.sifen.internal.xml.response.TxProtDeXml;
import org.w3c.dom.Node;

import java.util.Map;

/**
 * Tabla de la lectura: de cada clase del modelo al {@code readChild} de su clase {@code Xml} (plan JBSSIF, Fase 7,
 * §7.2.4, I7-75; ADR {@code Jbs_sifen_arquitectura.md}, «I7-75 — Despacho de la base y las 76 redefiniciones»). La
 * usa {@code SifenObjectBase.setValueFromChildNode}, que deja de ser abstracto y despacha acá.
 *
 * <ul>
 * <li><b>Sin reflexión</b> (E0-11): cada fila es una referencia a método ({@code TgTimbXml::readChild}). El registro
 * es tipado: cada fila guarda la clase y su lector, y convierte el objeto con {@link Class#cast}, sin conversiones
 * sin comprobar.</li>
 * <li><b>Subclases</b>: se busca la clase del objeto y, si no está, se sube por sus superclases hasta la primera
 * registrada. Una subclase de {@code TgTotSub} se lee como {@code TgTotSub}; una de {@code DocumentoElectronico},
 * como {@code DocumentoElectronico}; una de {@code BaseResponse} que no es de la librería, como
 * {@code BaseResponse}.</li>
 * <li><b>Sin estado mutable</b>: la tabla es un {@code Map} inmutable del JDK, sin caché (G7). Se arma en su primer
 * uso, en la clase anidada {@code Table}.</li>
 * <li><b>Clase sin lector</b>: {@link SifenException} con {@code JBS-INT-00} y el nombre de la clase. No se saltea
 * en silencio.</li>
 * <li><b>Despacha a {@code readChild}, nunca a {@code read}</b>: el contrato público carga un hijo sobre un objeto
 * que ya existe.</li>
 * </ul>
 *
 * <p><b>La tabla tiene todo el modelo</b>: 76 filas, una por cada redefinición de {@code setValueFromChildNode}
 * que había antes de §7.2.4. Son las 75 clases concretas que heredan de la base y {@code BaseResponse}. Cada clase
 * entró en el cambio que quitó su redefinición, o que la pasó a la forma con {@code super}, después de que su
 * diferencial de lectura dio cero (I7-22, D62):</p>
 * <ul>
 * <li>las 39 del lote L1, en el renglón 1;</li>
 * <li>las 11 del renglón 2: las 7 de la carga cruda de I7-73 y sus 4 padres;</li>
 * <li>las 9 del renglón 3: los 7 eventos que solo se leen, {@code TgGroupTiEvt} y {@code TrGesEve} (I7-74). Con
 * ellas está todo el modelo de entrada, 59 clases;</li>
 * <li>las 17 del renglón 4: los 8 tipos de respuesta, los 6 {@code Respuesta*}, {@code BaseResponse} y las dos
 * raíces, {@code DocumentoElectronico} y {@code EventosDE}.</li>
 * </ul>
 * <p>{@code TgResProc} y {@code TxContRuc} conservan su redefinición, porque la redefinen sin {@code throws} (G5).
 * Esa redefinición llama a la base, que despacha a esta tabla; por eso también tienen fila.</p>
 *
 * <p><b>Por qué está {@code BaseResponse}</b> (I7-88). Es la única clase abstracta de la tabla. Ninguna clase de la
 * librería llega a su fila: cada {@code Respuesta*} tiene la suya, y la búsqueda acierta antes. Está para las
 * subclases de {@code BaseResponse} que no son de la librería. Antes heredaban su redefinición, que cargaba
 * {@code dCodRes} y {@code dMsgRes}, o la llamaban con {@code super}. Sin la fila, las dos formas lanzarían
 * {@code JBS-INT-00}. Con ella leen igual que antes (regla 1 de §7.2). La fila no agrega nada al contrato y sale con
 * la base en la 3.0.</p>
 */
public final class XmlReaders {

    private XmlReaders() {
    }

    /**
     * Carga en un objeto del modelo uno de los hijos de su elemento, con el {@code readChild} de la primera clase
     * registrada al subir desde la clase del objeto. Es lo que hacía la redefinición de
     * {@code setValueFromChildNode} de esa clase.
     *
     * @param object el objeto que se está leyendo.
     * @param value  el elemento hijo.
     * @throws SifenException {@code JBS-INT-00} si ninguna clase de la jerarquía del objeto tiene lector; si no, lo
     *                        que lance el lector.
     */
    public static void readChild(SifenObjectBase object, Node value) throws SifenException {
        for (Class<?> c = object.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            Reader<?> reader = Table.READERS.get(c);
            if (reader != null) {
                reader.read(object, value);
                return;
            }
        }
        throw SifenException.of(ErrorCode.JBS_INT_00,
                "No hay lectura del XML registrada para la clase " + object.getClass().getName(), null);
    }

    /**
     * Una fila de la tabla: la clase del modelo y su lector.
     *
     * @param <T>    la clase del modelo.
     * @param type   la clase del modelo.
     * @param reader el {@code readChild} de su clase {@code Xml}.
     */
    private record Reader<T extends SifenObjectBase>(Class<T> type, XmlIn.ChildReader<T> reader) {

        void read(SifenObjectBase object, Node value) throws SifenException {
            reader.read(type.cast(object), value);
        }
    }

    private static <T extends SifenObjectBase> Map.Entry<Class<?>, Reader<?>> entry(Class<T> type,
            XmlIn.ChildReader<T> reader) {
        return Map.entry(type, new Reader<>(type, reader));
    }

    /** La tabla, armada en el primer uso de {@link XmlReaders#readChild}. */
    private static final class Table {
        static final Map<Class<?>, Reader<?>> READERS = Map.ofEntries(
                // internal.xml.de: lote L1
                entry(TgActEco.class, TgActEcoXml::readChild),
                entry(TgCamAE.class, TgCamAEXml::readChild),
                entry(TgCamCarg.class, TgCamCargXml::readChild),
                entry(TgCamEnt.class, TgCamEntXml::readChild),
                entry(TgCamEsp.class, TgCamEspXml::readChild),
                entry(TgCamFE.class, TgCamFEXml::readChild),
                entry(TgCamGen.class, TgCamGenXml::readChild),
                entry(TgCamIVA.class, TgCamIVAXml::readChild),
                entry(TgCamNCDE.class, TgCamNCDEXml::readChild),
                entry(TgCamNRE.class, TgCamNREXml::readChild),
                entry(TgCamSal.class, TgCamSalXml::readChild),
                entry(TgCamTrans.class, TgCamTransXml::readChild),
                entry(TgCompPub.class, TgCompPubXml::readChild),
                entry(TgCuotas.class, TgCuotasXml::readChild),
                entry(TgEmis.class, TgEmisXml::readChild),
                entry(TgGrupAdi.class, TgGrupAdiXml::readChild),
                entry(TgGrupEner.class, TgGrupEnerXml::readChild),
                entry(TgGrupPolSeg.class, TgGrupPolSegXml::readChild),
                entry(TgGrupSeg.class, TgGrupSegXml::readChild),
                entry(TgGrupSup.class, TgGrupSupXml::readChild),
                entry(TgOblAfe.class, TgOblAfeXml::readChild),
                entry(TgOpeCom.class, TgOpeComXml::readChild),
                entry(TgOpeDE.class, TgOpeDEXml::readChild),
                entry(TgPagCred.class, TgPagCredXml::readChild),
                entry(TgRasMerc.class, TgRasMercXml::readChild),
                entry(TgRespDE.class, TgRespDEXml::readChild),
                entry(TgTotSub.class, TgTotSubXml::readChild),
                entry(TgTransp.class, TgTranspXml::readChild),
                entry(TgValorItem.class, TgValorItemXml::readChild),
                entry(TgValorRestaItem.class, TgValorRestaItemXml::readChild),
                entry(TgVehNuevo.class, TgVehNuevoXml::readChild),
                entry(TgVehTras.class, TgVehTrasXml::readChild),
                // internal.xml.event: lote L1
                entry(TrGeVeCan.class, TrGeVeCanXml::readChild),
                entry(TrGeVeConf.class, TrGeVeConfXml::readChild),
                entry(TrGeVeDescon.class, TrGeVeDesconXml::readChild),
                entry(TrGeVeDisconf.class, TrGeVeDisconfXml::readChild),
                entry(TrGeVeNom.class, TrGeVeNomXml::readChild),
                entry(TrGeVeNotRec.class, TrGeVeNotRecXml::readChild),
                entry(TrGeVeTr.class, TrGeVeTrXml::readChild),
                // internal.xml.de: renglón 2 (I7-73, las 7 clases de la carga cruda y sus 4 padres)
                entry(TdDatGralOpe.class, TdDatGralOpeXml::readChild),
                entry(TgCamCond.class, TgCamCondXml::readChild),
                entry(TgCamDEAsoc.class, TgCamDEAsocXml::readChild),
                entry(TgCamItem.class, TgCamItemXml::readChild),
                entry(TgDatRec.class, TgDatRecXml::readChild),
                entry(TgDtipDE.class, TgDtipDEXml::readChild),
                entry(TgPaConEIni.class, TgPaConEIniXml::readChild),
                entry(TgPagCheq.class, TgPagCheqXml::readChild),
                entry(TgPagTarCD.class, TgPagTarCDXml::readChild),
                entry(TgTimb.class, TgTimbXml::readChild),
                // internal.xml.event: renglón 2 (I7-73)
                entry(TrGeVeInu.class, TrGeVeInuXml::readChild),
                // internal.xml.event: renglón 3 (I7-74: los 7 eventos que solo se leen, TgGroupTiEvt y TrGesEve)
                entry(TrGeVeRetAce.class, TrGeVeRetAceXml::readChild),
                entry(TrGeVeRetAnu.class, TrGeVeRetAnuXml::readChild),
                entry(TrGeVeCCFF.class, TrGeVeCCFFXml::readChild),
                entry(TrGeDevCCFFCue.class, TrGeDevCCFFCueXml::readChild),
                entry(TrGeDevCCFFDev.class, TrGeDevCCFFDevXml::readChild),
                entry(TrGeVeAnt.class, TrGeVeAntXml::readChild),
                entry(TrGeVeRem.class, TrGeVeRemXml::readChild),
                entry(TgGroupTiEvt.class, TgGroupTiEvtXml::readChild),
                entry(TrGesEve.class, TrGesEveXml::readChild),
                // internal.xml.response: renglón 4 (I7-74, I7-75), los 8 tipos de respuesta. TgResProc y TxContRuc
                // conservan su redefinición, que llama a la base (G5: sin throws), y la base despacha acá
                entry(TgResProc.class, TgResProcXml::readChild),
                entry(TxProtDe.class, TxProtDeXml::readChild),
                entry(TgResProcLote.class, TgResProcLoteXml::readChild),
                entry(TrContEv.class, TrContEvXml::readChild),
                entry(TxContenDE.class, TxContenDEXml::readChild),
                entry(TxContenEv.class, TxContenEvXml::readChild),
                entry(TgResProcEVe.class, TgResProcEVeXml::readChild),
                entry(TxContRuc.class, TxContRucXml::readChild),
                // internal.xml.response: renglón 4, los 6 Respuesta*
                entry(RespuestaConsultaDE.class, RespuestaConsultaDEXml::readChild),
                entry(RespuestaConsultaLoteDE.class, RespuestaConsultaLoteDEXml::readChild),
                entry(RespuestaConsultaRUC.class, RespuestaConsultaRUCXml::readChild),
                entry(RespuestaRecepcionDE.class, RespuestaRecepcionDEXml::readChild),
                entry(RespuestaRecepcionEvento.class, RespuestaRecepcionEventoXml::readChild),
                entry(RespuestaRecepcionLoteDE.class, RespuestaRecepcionLoteDEXml::readChild),
                // I7-88: la única clase abstracta de la tabla. Ninguna clase de la librería llega acá (cada Respuesta*
                // tiene su fila); está para las subclases de BaseResponse que no son de la librería, que antes heredaban
                // su redefinición y leían dCodRes y dMsgRes
                entry(BaseResponse.class, BaseResponseXml::readChild),
                // internal.xml: renglón 4, las dos raíces
                entry(DocumentoElectronico.class, DEXml::readChild),
                entry(EventosDE.class, EventsXml::readChild));

        private Table() {
        }
    }
}
