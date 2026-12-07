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
import org.javabeanstack.sifen.core.fields.request.de.TgCamSal;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gCamSal}, local de salida de las mercaderías (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Era la
 * escritura de {@code TgCamSal.setupSOAPElements}, sin cambios.
 */
public final class TgCamSalXml {

    private static final String G_CAM_SAL = "gCamSal";
    private static final String D_DIR_LOC_SAL = "dDirLocSal";
    private static final String D_NUM_CAS_SAL = "dNumCasSal";
    private static final String D_COMP1_SAL = "dComp1Sal";
    private static final String D_COMP2_SAL = "dComp2Sal";
    private static final String C_DEP_SAL = "cDepSal";
    private static final String D_DES_DEP_SAL = "dDesDepSal";
    private static final String C_DIS_SAL = "cDisSal";
    private static final String D_DES_DIS_SAL = "dDesDisSal";
    private static final String C_CIU_SAL = "cCiuSal";
    private static final String D_DES_CIU_SAL = "dDesCiuSal";
    private static final String D_TEL_SAL = "dTelSal";

    private TgCamSalXml() {
    }

    /**
     * Escribe {@code gCamSal} dentro de {@code gTransp}. Los complementos y el teléfono van si no son nulos; el
     * distrito, si su código no es 0.
     *
     * @param gCamSal el grupo.
     * @param gTransp elemento padre.
     * @param out     escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code cDepSal}, como hoy.
     */
    public static void write(TgCamSal gCamSal, SOAPElement gTransp, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gCamSal); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gTransp, G_CAM_SAL);
        out.text(out.add(g, D_DIR_LOC_SAL), gCamSal.getdDirLocSal());
        out.value(out.add(g, D_NUM_CAS_SAL), gCamSal.getdNumCasSal());

        if (gCamSal.getdComp1Sal() != null)
            out.text(out.add(g, D_COMP1_SAL), gCamSal.getdComp1Sal());

        if (gCamSal.getdComp2Sal() != null)
            out.text(out.add(g, D_COMP2_SAL), gCamSal.getdComp2Sal());

        out.value(out.add(g, C_DEP_SAL), gCamSal.getcDepSal().getVal());
        out.text(out.add(g, D_DES_DEP_SAL), gCamSal.getcDepSal().getDescripcion());

        if (gCamSal.getcDisSal() != 0) {
            out.value(out.add(g, C_DIS_SAL), gCamSal.getcDisSal());
            out.text(out.add(g, D_DES_DIS_SAL), gCamSal.getdDesDisSal());
        }

        out.requiredNonZero(g, C_CIU_SAL, gCamSal.getcCiuSal(), "JBS-E-159", "gDtipDE.gTransp.gCamSal.cCiuSal"); // E3-04 (§7.8)
        out.text(out.add(g, D_DES_CIU_SAL), gCamSal.getdDesCiuSal());

        if (gCamSal.getdTelSal() != null)
            out.text(out.add(g, D_TEL_SAL), gCamSal.getdTelSal());
    }

    /**
     * Lee {@code gCamSal} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgCamSal.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gCamSal}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgCamSal read(Node node) throws SifenException {
        return XmlIn.read(node, TgCamSal::new, TgCamSalXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gCamSal}: era el cuerpo de {@code TgCamSal.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gCamSal el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgCamSal gCamSal, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case D_DIR_LOC_SAL:
                gCamSal.setdDirLocSal(XmlIn.text(value));
                break;
            case D_NUM_CAS_SAL:
                gCamSal.setdNumCasSal(Short.parseShort(XmlIn.text(value)));
                break;
            case D_COMP1_SAL:
                gCamSal.setdComp1Sal(XmlIn.text(value));
                break;
            case D_COMP2_SAL:
                gCamSal.setdComp2Sal(XmlIn.text(value));
                break;
            case C_DEP_SAL:
                gCamSal.setcDepSal(TDepartamento.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case C_DIS_SAL:
                gCamSal.setcDisSal(Short.parseShort(XmlIn.text(value)));
                break;
            case D_DES_DIS_SAL:
                gCamSal.setdDesDisSal(XmlIn.text(value));
                break;
            case C_CIU_SAL:
                gCamSal.setcCiuSal(Integer.parseInt(XmlIn.text(value)));
                break;
            case D_DES_CIU_SAL:
                gCamSal.setdDesCiuSal(XmlIn.text(value));
                break;
            case D_TEL_SAL:
                gCamSal.setdTelSal(XmlIn.text(value));
                break;
        }
    }
}
