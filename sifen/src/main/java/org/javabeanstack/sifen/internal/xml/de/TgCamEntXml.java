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
import org.javabeanstack.sifen.core.fields.request.de.TgCamEnt;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gCamEnt}, local de entrega de las mercaderías (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Era la
 * escritura de {@code TgCamEnt.setupSOAPElements}, sin cambios.
 */
public final class TgCamEntXml {

    private static final String G_CAM_ENT = "gCamEnt";
    private static final String D_DIR_LOC_ENT = "dDirLocEnt";
    private static final String D_NUM_CAS_ENT = "dNumCasEnt";
    private static final String D_COMP1_ENT = "dComp1Ent";
    private static final String D_COMP2_ENT = "dComp2Ent";
    private static final String C_DEP_ENT = "cDepEnt";
    private static final String D_DES_DEP_ENT = "dDesDepEnt";
    private static final String C_DIS_ENT = "cDisEnt";
    private static final String D_DES_DIS_ENT = "dDesDisEnt";
    private static final String C_CIU_ENT = "cCiuEnt";
    private static final String D_DES_CIU_ENT = "dDesCiuEnt";
    private static final String D_TEL_ENT = "dTelEnt";

    private TgCamEntXml() {
    }

    /**
     * Escribe {@code gCamEnt} dentro de {@code gTransp}. Los complementos y el teléfono van si no son nulos; el
     * distrito, si su código no es 0.
     *
     * @param gCamEnt el grupo.
     * @param gTransp elemento padre.
     * @param out     escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code cDepEnt}, como hoy.
     */
    public static void write(TgCamEnt gCamEnt, SOAPElement gTransp, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gCamEnt); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gTransp, G_CAM_ENT);
        out.text(out.add(g, D_DIR_LOC_ENT), gCamEnt.getdDirLocEnt());
        out.value(out.add(g, D_NUM_CAS_ENT), gCamEnt.getdNumCasEnt());

        if (gCamEnt.getdComp1Ent() != null)
            out.text(out.add(g, D_COMP1_ENT), gCamEnt.getdComp1Ent());

        if (gCamEnt.getdComp2Ent() != null)
            out.text(out.add(g, D_COMP2_ENT), gCamEnt.getdComp2Ent());

        out.value(out.add(g, C_DEP_ENT), gCamEnt.getcDepEnt().getVal());
        out.text(out.add(g, D_DES_DEP_ENT), gCamEnt.getcDepEnt().getDescripcion());

        if (gCamEnt.getcDisEnt() != 0) {
            out.value(out.add(g, C_DIS_ENT), gCamEnt.getcDisEnt());
            out.text(out.add(g, D_DES_DIS_ENT), gCamEnt.getdDesDisEnt());
        }

        out.requiredNonZero(g, C_CIU_ENT, gCamEnt.getcCiuEnt(), "JBS-E-169", "gDtipDE.gTransp.gCamEnt[].cCiuEnt"); // E3-04 (§7.8)
        out.text(out.add(g, D_DES_CIU_ENT), gCamEnt.getdDesCiuEnt());

        if (gCamEnt.getdTelEnt() != null)
            out.text(out.add(g, D_TEL_ENT), gCamEnt.getdTelEnt());
    }

    /**
     * Lee {@code gCamEnt} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgCamEnt.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gCamEnt}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgCamEnt read(Node node) throws SifenException {
        return XmlIn.read(node, TgCamEnt::new, TgCamEntXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gCamEnt}: era el cuerpo de {@code TgCamEnt.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gCamEnt el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgCamEnt gCamEnt, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case D_DIR_LOC_ENT:
                gCamEnt.setdDirLocEnt(XmlIn.text(value));
                break;
            case D_NUM_CAS_ENT:
                gCamEnt.setdNumCasEnt(Short.parseShort(XmlIn.text(value)));
                break;
            case D_COMP1_ENT:
                gCamEnt.setdComp1Ent(XmlIn.text(value));
                break;
            case D_COMP2_ENT:
                gCamEnt.setdComp2Ent(XmlIn.text(value));
                break;
            case C_DEP_ENT:
                gCamEnt.setcDepEnt(TDepartamento.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case C_DIS_ENT:
                gCamEnt.setcDisEnt(Short.parseShort(XmlIn.text(value)));
                break;
            case D_DES_DIS_ENT:
                gCamEnt.setdDesDisEnt(XmlIn.text(value));
                break;
            case C_CIU_ENT:
                gCamEnt.setcCiuEnt(Integer.parseInt(XmlIn.text(value)));
                break;
            case D_DES_CIU_ENT:
                gCamEnt.setdDesCiuEnt(XmlIn.text(value));
                break;
            case D_TEL_ENT:
                gCamEnt.setdTelEnt(XmlIn.text(value));
                break;
        }
    }
}
