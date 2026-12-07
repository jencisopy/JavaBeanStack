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
import org.javabeanstack.sifen.core.fields.request.de.TgPaConEIni;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.internal.util.SifenUtil;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.math.BigDecimal;
import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gPaConEIni}, un pago de la operación al contado o de la entrega inicial (plan JBSSIF, Fase 7, §7.2.3,
 * lote (b)). Era la escritura de {@code TgPaConEIni.setupSOAPElements}, sin cambios. La tarjeta se escribe con
 * {@link TgPagTarCDXml} y el cheque con {@link TgPagCheqXml}.
 */
public final class TgPaConEIniXml {

    private static final String G_PA_CON_E_INI = "gPaConEIni";
    private static final String I_TI_PAGO = "iTiPago";
    private static final String D_DES_TI_PAG = "dDesTiPag";
    private static final String D_MON_TI_PAG = "dMonTiPag";
    private static final String C_MONE_TI_PAG = "cMoneTiPag";
    private static final String D_D_MONE_TI_PAG = "dDMoneTiPag";
    private static final String D_TI_CAM_TI_PAG = "dTiCamTiPag";
    private static final String G_PAG_TAR_CD = "gPagTarCD";
    private static final String G_PAG_CHEQ = "gPagCheq";

    private TgPaConEIniXml() {
    }

    /**
     * Escribe {@code gPaConEIni} dentro de {@code gCamCond}. Con el tipo de pago 99 («Otro») la descripción es el
     * texto libre del consumidor (E3-23). El tipo de cambio va si tiene valor o fuera de guaraníes; un tipo de cambio
     * nulo fuera de guaraníes ({@code E611}) y un monto nulo ({@code JBS-E-32}) lanzan {@code FieldRuleException} (antes
     * salían como el texto {@code null}, E3-03 de §7.8). La tarjeta, con los tipos de pago 3 y 4; el cheque, con el 2.
     *
     * @param gPaConEIni el grupo.
     * @param gCamCond   elemento padre.
     * @param out        escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code iTiPago} o sin {@code cMoneTiPag}, o sin el grupo de la tarjeta o del
     *                              cheque que pide el tipo de pago, como hoy.
     */
    public static void write(TgPaConEIni gPaConEIni, SOAPElement gCamCond, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gPaConEIni); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gCamCond, G_PA_CON_E_INI);
        out.value(out.add(g, I_TI_PAGO), gPaConEIni.getiTiPago().getVal());
        // E3-23: con 99 («Otro», E607) el texto libre del consumidor; la línea base lo ignoraba
        out.text(out.add(g, D_DES_TI_PAG), SifenUtil.describeWithOther(gPaConEIni.getiTiPago().getVal() == 99,
                gPaConEIni.getiTiPago().getDescripcion(), gPaConEIni.getdDesTiPag()));
        out.required(g, D_MON_TI_PAG, gPaConEIni.getdMonTiPag(), "JBS-E-32", "gDtipDE.gCamCond.gPaConEIni[].dMonTiPag"); // E3-03 (§7.8)
        out.text(out.add(g, C_MONE_TI_PAG), gPaConEIni.getcMoneTiPag().name());
        out.text(out.add(g, D_D_MONE_TI_PAG), gPaConEIni.getcMoneTiPag().getDescripcion());

        if (gPaConEIni.getdTiCamTiPag() != null || !gPaConEIni.getcMoneTiPag().name().equals("PYG"))
            out.required(g, D_TI_CAM_TI_PAG, gPaConEIni.getdTiCamTiPag(), "E611", "gDtipDE.gCamCond.gPaConEIni[].dTiCamTiPag"); // E3-03 (§7.8)

        if (gPaConEIni.getiTiPago().getVal() == 3 || gPaConEIni.getiTiPago().getVal() == 4)
            TgPagTarCDXml.write(gPaConEIni.getgPagTarCD(), g, out);
        else if (gPaConEIni.getiTiPago().getVal() == 2)
            TgPagCheqXml.write(gPaConEIni.getgPagCheq(), g, out);
    }

    /**
     * Lee {@code gPaConEIni} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgPaConEIni.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gPaConEIni}.
     * @return el grupo leído.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static TgPaConEIni read(Node node) throws SifenException {
        return XmlIn.read(node, TgPaConEIni::new, TgPaConEIniXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gPaConEIni}: era el cuerpo de {@code TgPaConEIni.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo y lee los grupos hijos con su
     * clase {@code Xml}. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gPaConEIni el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static void readChild(TgPaConEIni gPaConEIni, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case I_TI_PAGO:
                gPaConEIni.setiTiPago(TiTiPago.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_DES_TI_PAG:
                gPaConEIni.setdDesTiPag(XmlIn.text(value));
                break;
            case D_MON_TI_PAG:
                gPaConEIni.setdMonTiPag(new BigDecimal(XmlIn.text(value)));
                break;
            case C_MONE_TI_PAG:
                gPaConEIni.setcMoneTiPag(CMondT.getByName(XmlIn.text(value)));
                break;
            case D_TI_CAM_TI_PAG:
                gPaConEIni.setdTiCamTiPag(new BigDecimal(XmlIn.text(value)));
                break;
            case G_PAG_TAR_CD:
                gPaConEIni.setgPagTarCD(TgPagTarCDXml.read(value));
                break;
            case G_PAG_CHEQ:
                gPaConEIni.setgPagCheq(TgPagCheqXml.read(value));
                break;
        }
    }
}
