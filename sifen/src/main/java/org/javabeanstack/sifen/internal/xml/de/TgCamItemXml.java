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
package org.javabeanstack.sifen.internal.xml.de;

import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.de.TdDatGralOpe;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.PaisType;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TcRelMerc;
import org.javabeanstack.sifen.core.types.TcUniMed;
import org.javabeanstack.sifen.core.types.TdCondTiCam;
import org.javabeanstack.sifen.core.types.TiTiOpe;
import org.javabeanstack.sifen.internal.calc.FieldRuleException;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.math.BigDecimal;
import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo E700 {@code gCamItem}, un ítem de la operación (plan JBSSIF, Fase 7, §7.2.3, lote (c)). Era la escritura de
 * {@code TgCamItem.setupSOAPElements}, sin cambios. Los valores se escriben con {@link TgValorItemXml}, el IVA con
 * {@link TgCamIVAXml}, el rastreo con {@link TgRasMercXml} y los vehículos nuevos con {@link TgVehNuevoXml}.
 *
 * <p>El armado de hoy recibe además un {@code GenerationCtx} que no lee: solo lo pasa a {@code gCamIVA}, que tampoco
 * lo lee. Esta clase no lo recibe: {@code internal.ctx} no es una capa que {@code internal.xml} pueda usar (R3 de
 * {@code LayerRulesTest}).</p>
 */
public final class TgCamItemXml {

    private static final String G_CAM_ITEM = "gCamItem";
    private static final String D_COD_INT = "dCodInt";
    private static final String D_PAR_ARANC = "dParAranc";
    private static final String D_NCM = "dNCM";
    private static final String D_DNCP_G = "dDncpG";
    private static final String D_DNCP_E = "dDncpE";
    private static final String D_GTIN = "dGtin";
    private static final String D_GTIN_PQ = "dGtinPq";
    private static final String D_DES_PRO_SER = "dDesProSer";
    private static final String C_UNI_MED = "cUniMed";
    private static final String D_DES_UNI_MED = "dDesUniMed";
    private static final String D_CANT_PRO_SER = "dCantProSer";
    private static final String C_PAIS_ORIG = "cPaisOrig";
    private static final String D_DES_PAIS_ORIG = "dDesPaisOrig";
    private static final String D_INF_ITEM = "dInfItem";
    private static final String C_REL_MERC = "cRelMerc";
    private static final String D_DES_REL_MERC = "dDesRelMerc";
    private static final String D_CAN_QUI_MER = "dCanQuiMer";
    private static final String D_POR_QUI_MER = "dPorQuiMer";
    private static final String D_CDC_ANTICIPO = "dCDCAnticipo";
    private static final String G_VALOR_ITEM = "gValorItem";
    private static final String G_CAM_IVA = "gCamIVA";
    private static final String G_RAS_MERC = "gRasMerc";
    private static final String G_VEH_NUEVO = "gVehNuevo";

    private TgCamItemXml() {
    }

    /**
     * Escribe {@code gCamItem} dentro de {@code gDtipDE}. Los códigos DNCP van solo en B2G (NT 026, I6-09); los
     * valores, salvo en la nota de remisión; el IVA, con impuesto 1, 3, 4 o 5 y fuera de la autofactura y de la
     * remisión.
     *
     * @param gCamItem    el ítem.
     * @param gDtipDE     elemento padre (E001).
     * @param iTiDE       tipo de documento (C002).
     * @param gDatGralOpe datos generales; de él salen el tipo de operación (D202) y, si hay {@code gOpeCom}, la
     *                    condición del tipo de cambio, el tipo de impuesto y la moneda.
     * @param out         escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el ítem, sin {@code gDatRec}, sin {@code iTiOpe}, sin {@code cUniMed}, sin
     *                              {@code gValorItem} fuera de la remisión, o lo que lancen los grupos hijos, como
     *                              hoy.
     */
    public static void write(TgCamItem gCamItem, SOAPElement gDtipDE, TTiDE iTiDE, TdDatGralOpe gDatGralOpe, XmlOut out)
            throws SOAPException {
        Objects.requireNonNull(gCamItem); // NPE antes de escribir nada, como la llamada sobre null
        TiTiOpe iTiOpe = gDatGralOpe.getgDatRec().getiTiOpe();
        TdCondTiCam dCondTiCam = null;
        TTImp iTImp = null;
        CMondT cMoneOpe = null;
        if (gDatGralOpe.getgOpeCom() != null) {
            dCondTiCam = gDatGralOpe.getgOpeCom().getdCondTiCam();
            iTImp = gDatGralOpe.getgOpeCom().getiTImp();
            cMoneOpe = gDatGralOpe.getgOpeCom().getcMoneOpe();
        }

        SOAPElement g = out.add(gDtipDE, G_CAM_ITEM);
        out.text(out.add(g, D_COD_INT), gCamItem.getdCodInt());

        if (gCamItem.getdParAranc() != 0)
            out.value(out.add(g, D_PAR_ARANC), gCamItem.getdParAranc());

        if (gCamItem.getdNCM() != 0)
            out.value(out.add(g, D_NCM), gCamItem.getdNCM());

        // NT 026 (§1.1, p. 1: E704 y E705 «Opcional si D202 = 3», se excluyen E704 y E705): en B2G cada código DNCP
        // se escribe si viene, sin depender del otro (I6-09); fuera de B2G no se escriben (JBS-E-62 y JBS-E-194 avisan)
        if (iTiOpe.getVal() == 3) {
            if (gCamItem.getdDncpG() != null && !gCamItem.getdDncpG().isBlank()) {
                out.text(out.add(g, D_DNCP_G), gCamItem.getdDncpG());
            }
            if (gCamItem.getdDncpE() != null && !gCamItem.getdDncpE().isBlank()) {
                out.text(out.add(g, D_DNCP_E), gCamItem.getdDncpE());
            }
        }

        if (gCamItem.getdGtin() != 0)
            out.value(out.add(g, D_GTIN), gCamItem.getdGtin());

        if (gCamItem.getdGtinPq() != 0)
            out.value(out.add(g, D_GTIN_PQ), gCamItem.getdGtinPq());

        out.text(out.add(g, D_DES_PRO_SER), gCamItem.getdDesProSer());
        out.value(out.add(g, C_UNI_MED), gCamItem.getcUniMed().getVal());
        out.text(out.add(g, D_DES_UNI_MED), gCamItem.getcUniMed().getAbreviatura());
        out.required(g, D_CANT_PRO_SER, gCamItem.getdCantProSer(), "JBS-E-72", "gDtipDE.gCamItem[].dCantProSer"); // E3-03 (§7.8)

        if (gCamItem.getcPaisOrig() != null) {
            out.text(out.add(g, C_PAIS_ORIG), gCamItem.getcPaisOrig().name());
            out.text(out.add(g, D_DES_PAIS_ORIG), gCamItem.getcPaisOrig().getNombre());
        }

        if (gCamItem.getdInfItem() != null)
            out.text(out.add(g, D_INF_ITEM), gCamItem.getdInfItem());

        if (gCamItem.getcRelMerc() != null) {
            out.value(out.add(g, C_REL_MERC), gCamItem.getcRelMerc().getVal());
            out.text(out.add(g, D_DES_REL_MERC), gCamItem.getcRelMerc().getDescripcion());
        }

        // E3-03 (§7.8): en la remisión con relevancia de mercadería basta la cantidad o el porcentaje de quiebra (E717);
        // se escribe el que viene y, sin ninguno, falta el dato. Antes los dos salían, con el texto «null» el que faltaba
        if (iTiDE.getVal() == 7 && gCamItem.getcRelMerc() != null && gCamItem.getdCanQuiMer() == null
                && gCamItem.getdPorQuiMer() == null)
            throw new FieldRuleException("E717", "gDtipDE.gCamItem[].dCanQuiMer");

        if (gCamItem.getdCanQuiMer() != null)
            out.value(out.add(g, D_CAN_QUI_MER), gCamItem.getdCanQuiMer());

        if (gCamItem.getdPorQuiMer() != null)
            out.value(out.add(g, D_POR_QUI_MER), gCamItem.getdPorQuiMer());

        // E3-24 (MT E719): el CDC del anticipo va en la factura que APLICA el anticipo, cuando se informa
        if (gCamItem.getdCDCAnticipo() != null && !gCamItem.getdCDCAnticipo().isBlank())
            out.text(out.add(g, D_CDC_ANTICIPO), gCamItem.getdCDCAnticipo());

        if (iTiDE.getVal() != 7) {
            TgValorItemXml.write(gCamItem.getgValorItem(), g, iTiDE, dCondTiCam, iTImp, gCamItem.getdCantProSer(),
                    cMoneOpe, out);
        }

        if (iTImp != null && (iTImp.getVal() == 1 || iTImp.getVal() == 3 || iTImp.getVal() == 4 || iTImp.getVal() == 5)
                && iTiDE.getVal() != 4 && iTiDE.getVal() != 7)
            TgCamIVAXml.write(gCamItem.getgCamIVA(), g, cMoneOpe,
                    gCamItem.getgValorItem().getgValorRestaItem().getdTotOpeItem(), out);

        if (gCamItem.getgRasMerc() != null)
            TgRasMercXml.write(gCamItem.getgRasMerc(), g, out);

        if (gCamItem.getgVehNuevo() != null)
            TgVehNuevoXml.write(gCamItem.getgVehNuevo(), g, out);
    }

    /**
     * Lee {@code gCamItem} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgCamItem.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gCamItem}.
     * @return el grupo leído.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static TgCamItem read(Node node) throws SifenException {
        return XmlIn.read(node, TgCamItem::new, TgCamItemXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gCamItem}: era el cuerpo de {@code TgCamItem.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo; los que el setter
     * rellena con ceros o no admite, con el valor tal como vino del XML, por la carga cruda de la base
     * ({@code internalRaw}, I7-73) y lee los grupos hijos con su
     * clase {@code Xml}. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gCamItem el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static void readChild(TgCamItem gCamItem, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case D_COD_INT:
                gCamItem.setdCodInt(XmlIn.text(value));
                break;
            case D_PAR_ARANC:
                gCamItem.setdParAranc(Short.parseShort(XmlIn.text(value)));
                break;
            case D_NCM:
                gCamItem.setdNCM(Integer.parseInt(XmlIn.text(value)));
                break;
            case D_DNCP_G:
                {
                    String raw = XmlIn.text(value);
                    gCamItem.internalRaw(raw, () -> gCamItem.setdDncpG(raw));
                }
                break;
            case D_DNCP_E:
                gCamItem.setdDncpE(XmlIn.text(value));
                break;
            case D_GTIN:
                gCamItem.setdGtin(Long.parseLong(XmlIn.text(value)));
                break;
            case D_GTIN_PQ:
                gCamItem.setdGtinPq(Long.parseLong(XmlIn.text(value)));
                break;
            case D_DES_PRO_SER:
                gCamItem.setdDesProSer(XmlIn.text(value));
                break;
            case C_UNI_MED:
                gCamItem.setcUniMed(TcUniMed.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_CANT_PRO_SER:
                gCamItem.setdCantProSer(new BigDecimal(XmlIn.text(value)));
                break;
            case C_PAIS_ORIG:
                gCamItem.setcPaisOrig(PaisType.getByName(XmlIn.text(value)));
                break;
            case D_INF_ITEM:
                gCamItem.setdInfItem(XmlIn.text(value));
                break;
            case C_REL_MERC:
                gCamItem.setcRelMerc(TcRelMerc.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_CAN_QUI_MER:
                gCamItem.setdCanQuiMer(new BigDecimal(XmlIn.text(value)));
                break;
            case D_POR_QUI_MER:
                gCamItem.setdPorQuiMer(new BigDecimal(XmlIn.text(value)));
                break;
            case D_CDC_ANTICIPO:
                gCamItem.setdCDCAnticipo(XmlIn.text(value));
                break;
            case G_VALOR_ITEM:
                gCamItem.setgValorItem(TgValorItemXml.read(value));
                break;
            case G_CAM_IVA:
                gCamItem.setgCamIVA(TgCamIVAXml.read(value));
                break;
            case G_RAS_MERC:
                gCamItem.setgRasMerc(TgRasMercXml.read(value));
                break;
            case G_VEH_NUEVO:
                gCamItem.setgVehNuevo(TgVehNuevoXml.read(value));
                break;
        }
    }
}
