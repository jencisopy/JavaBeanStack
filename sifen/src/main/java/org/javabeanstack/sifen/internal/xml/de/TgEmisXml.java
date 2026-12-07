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
import org.javabeanstack.sifen.core.fields.request.de.TgActEco;
import org.javabeanstack.sifen.core.fields.request.de.TgEmis;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TTipReg;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.internal.util.SifenUtil;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo D100 {@code gEmis}, datos del emisor (plan JBSSIF, Fase 7, §7.2.3, lote (a)). Era la escritura de
 * {@code TgEmis.setupSOAPElements}, sin cambios.
 *
 * <p>Las actividades económicas (D130 {@code gActEco}) se escriben acá, como hoy: {@code TgActEco} no tiene
 * {@code setupSOAPElements} propio, así que no hay una clase {@code TgActEcoXml} para la escritura. El responsable de
 * la generación (D140 {@code gRespDE}) se escribe con {@link TgRespDEXml}.</p>
 */
public final class TgEmisXml {

    private static final String G_EMIS = "gEmis";
    private static final String D_RUC_EM = "dRucEm";
    private static final String D_DV_EMI = "dDVEmi";
    private static final String I_TIP_CONT = "iTipCont";
    private static final String C_TIP_REG = "cTipReg";
    private static final String D_NOM_EMI = "dNomEmi";
    private static final String D_NOM_FAN_EMI = "dNomFanEmi";
    private static final String D_DIR_EMI = "dDirEmi";
    private static final String D_NUM_CAS = "dNumCas";
    private static final String D_COMP_DIR1 = "dCompDir1";
    private static final String D_COMP_DIR2 = "dCompDir2";
    private static final String C_DEP_EMI = "cDepEmi";
    private static final String D_DES_DEP_EMI = "dDesDepEmi";
    private static final String C_DIS_EMI = "cDisEmi";
    private static final String D_DES_DIS_EMI = "dDesDisEmi";
    private static final String C_CIU_EMI = "cCiuEmi";
    private static final String D_DES_CIU_EMI = "dDesCiuEmi";
    private static final String D_TEL_EMI = "dTelEmi";
    private static final String D_EMAIL_E = "dEmailE";
    private static final String D_DEN_SUC = "dDenSuc";
    private static final String G_ACT_ECO = "gActEco";
    private static final String C_ACT_ECO = "cActEco";
    private static final String D_DES_ACT_ECO = "dDesActEco";
    private static final String G_RESP_DE = "gRespDE";

    private TgEmisXml() {
    }

    /**
     * Escribe {@code gEmis} dentro de {@code gDatGralOpe}. {@code dNumCas} nulo sale como {@code 0}; el distrito,
     * solo si su código no es 0; una {@code gActEco} por cada actividad de la lista, y {@code gRespDE} si hay
     * responsable.
     *
     * @param gEmis       el grupo.
     * @param gDatGralOpe elemento padre (D001).
     * @param out         escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code iTipCont}, sin {@code cDepEmi}, sin la lista de actividades, con una
     *                              actividad nula o con un dato que falta en {@code gRespDE}, como hoy.
     */
    public static void write(TgEmis gEmis, SOAPElement gDatGralOpe, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gEmis); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gDatGralOpe, G_EMIS);
        out.text(out.add(g, D_RUC_EM), gEmis.getdRucEm());
        out.text(out.add(g, D_DV_EMI), gEmis.getdDVEmi());
        out.value(out.add(g, I_TIP_CONT), gEmis.getiTipCont().getVal());
        if (gEmis.getcTipReg() != null)
            out.value(out.add(g, C_TIP_REG), gEmis.getcTipReg().getVal());
        out.text(out.add(g, D_NOM_EMI), gEmis.getdNomEmi());
        if (gEmis.getdNomFanEmi() != null)
            out.text(out.add(g, D_NOM_FAN_EMI), gEmis.getdNomFanEmi());
        out.text(out.add(g, D_DIR_EMI), gEmis.getdDirEmi());
        out.text(out.add(g, D_NUM_CAS), SifenUtil.coalesce(gEmis.getdNumCas(), "0"));
        if (gEmis.getdCompDir1() != null)
            out.text(out.add(g, D_COMP_DIR1), gEmis.getdCompDir1());
        if (gEmis.getdCompDir2() != null)
            out.text(out.add(g, D_COMP_DIR2), gEmis.getdCompDir2());
        out.value(out.add(g, C_DEP_EMI), gEmis.getcDepEmi().getVal());
        out.text(out.add(g, D_DES_DEP_EMI), gEmis.getcDepEmi().getDescripcion());

        if (gEmis.getcDisEmi() != 0) {
            out.value(out.add(g, C_DIS_EMI), gEmis.getcDisEmi());
            out.text(out.add(g, D_DES_DIS_EMI), gEmis.getdDesDisEmi());
        }
        out.requiredNonZero(g, C_CIU_EMI, gEmis.getcCiuEmi(), "JBS-D-23", "gDatGralOpe.gEmis.cCiuEmi"); // E3-04 (§7.8)
        out.text(out.add(g, D_DES_CIU_EMI), gEmis.getdDesCiuEmi());
        out.text(out.add(g, D_TEL_EMI), gEmis.getdTelEmi());
        out.text(out.add(g, D_EMAIL_E), gEmis.getdEmailE());

        if (gEmis.getdDenSuc() != null)
            out.text(out.add(g, D_DEN_SUC), gEmis.getdDenSuc());

        for (TgActEco gActEco : gEmis.getgActEcoList()) {
            SOAPElement a = out.add(g, G_ACT_ECO);
            out.text(out.add(a, C_ACT_ECO), gActEco.getcActEco());
            out.text(out.add(a, D_DES_ACT_ECO), gActEco.getdDesActEco());
        }

        if (gEmis.getgRespDE() != null)
            TgRespDEXml.write(gEmis.getgRespDE(), g, out);
    }

    /**
     * Lee {@code gEmis} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgEmis.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gEmis}.
     * @return el grupo leído.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static TgEmis read(Node node) throws SifenException {
        return XmlIn.read(node, TgEmis::new, TgEmisXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gEmis}: era el cuerpo de {@code TgEmis.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo y lee los grupos hijos con su
     * clase {@code Xml}. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gEmis el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static void readChild(TgEmis gEmis, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case D_RUC_EM:
                gEmis.setdRucEm(XmlIn.text(value));
                break;
            case D_DV_EMI:
                gEmis.setdDVEmi(XmlIn.text(value));
                break;
            case I_TIP_CONT:
                gEmis.setiTipCont(TiTipCont.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case C_TIP_REG:
                gEmis.setcTipReg(TTipReg.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_NOM_EMI:
                gEmis.setdNomEmi(XmlIn.text(value));
                break;
            case D_NOM_FAN_EMI:
                gEmis.setdNomFanEmi(XmlIn.text(value));
                break;
            case D_DIR_EMI:
                gEmis.setdDirEmi(XmlIn.text(value));
                break;
            case D_NUM_CAS:
                gEmis.setdNumCas(XmlIn.text(value));
                break;
            case D_COMP_DIR1:
                gEmis.setdCompDir1(XmlIn.text(value));
                break;
            case D_COMP_DIR2:
                gEmis.setdCompDir2(XmlIn.text(value));
                break;
            case C_DEP_EMI:
                gEmis.setcDepEmi(TDepartamento.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case C_DIS_EMI:
                gEmis.setcDisEmi(Short.parseShort(XmlIn.text(value)));
                break;
            case D_DES_DIS_EMI:
                gEmis.setdDesDisEmi(XmlIn.text(value));
                break;
            case C_CIU_EMI:
                gEmis.setcCiuEmi(Integer.parseInt(XmlIn.text(value)));
                break;
            case D_DES_CIU_EMI:
                gEmis.setdDesCiuEmi(XmlIn.text(value));
                break;
            case D_TEL_EMI:
                gEmis.setdTelEmi(XmlIn.text(value));
                break;
            case D_EMAIL_E:
                gEmis.setdEmailE(XmlIn.text(value));
                break;
            case D_DEN_SUC:
                gEmis.setdDenSuc(XmlIn.text(value));
                break;
            case G_ACT_ECO:
                {
                    List<TgActEco> gActEcoList = gEmis.getgActEcoList();
                    if (gActEcoList == null) {
                        gActEcoList = new ArrayList<>();
                        gEmis.setgActEcoList(gActEcoList);
                    }
                    gActEcoList.add(TgActEcoXml.read(value));
                }
                break;
            case G_RESP_DE:
                gEmis.setgRespDE(TgRespDEXml.read(value));
                break;
        }
    }
}
