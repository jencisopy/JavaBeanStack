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
import org.javabeanstack.sifen.core.fields.request.de.TgCamTrans;
import org.javabeanstack.sifen.core.types.PaisType;
import org.javabeanstack.sifen.core.types.TiNatRec;
import org.javabeanstack.sifen.core.types.TiTipDoc;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gCamTrans}, datos del transportista (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Era la escritura de
 * {@code TgCamTrans.setupSOAPElements}, sin cambios.
 *
 * <p>La dirección del agente ({@code dDirAge}) se escribe cuando hay nombre del agente ({@code dNombAg}), no cuando
 * hay dirección, como hoy (regla «mueve, no corrige»).</p>
 */
public final class TgCamTransXml {

    private static final String G_CAM_TRANS = "gCamTrans";
    private static final String I_NAT_TRANS = "iNatTrans";
    private static final String D_NOM_TRANS = "dNomTrans";
    private static final String D_RUC_TRANS = "dRucTrans";
    private static final String D_DV_TRANS = "dDVTrans";
    private static final String I_TIP_ID_TRANS = "iTipIDTrans";
    private static final String D_D_TIP_ID_TRANS = "dDTipIDTrans";
    private static final String D_NUM_ID_TRANS = "dNumIDTrans";
    private static final String C_NAC_TRANS = "cNacTrans";
    private static final String D_DES_NAC_TRANS = "dDesNacTrans";
    private static final String D_NUM_ID_CHOF = "dNumIDChof";
    private static final String D_NOM_CHOF = "dNomChof";
    private static final String D_DOM_FISC = "dDomFisc";
    private static final String D_DIR_CHOF = "dDirChof";
    private static final String D_NOMB_AG = "dNombAg";
    private static final String D_RUC_AG = "dRucAg";
    private static final String D_DV_AG = "dDVAg";
    private static final String D_DIR_AGE = "dDirAge";

    private TgCamTransXml() {
    }

    /**
     * Escribe {@code gCamTrans} dentro de {@code gTransp}. Con la naturaleza 1 (contribuyente) van el RUC y el DV; con
     * la 2, el tipo y el número de documento. La nacionalidad y los datos opcionales, si no son nulos.
     *
     * @param gCamTrans el grupo.
     * @param gTransp   elemento padre.
     * @param out       escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code iNatTrans}, o con la naturaleza 2 y sin {@code iTipIDTrans}, como hoy.
     */
    public static void write(TgCamTrans gCamTrans, SOAPElement gTransp, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gCamTrans); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gTransp, G_CAM_TRANS);
        out.value(out.add(g, I_NAT_TRANS), gCamTrans.getiNatTrans().getVal());
        out.text(out.add(g, D_NOM_TRANS), gCamTrans.getdNomTrans());

        if (gCamTrans.getiNatTrans().getVal() == 1) {
            out.text(out.add(g, D_RUC_TRANS), gCamTrans.getdRucTrans());
            out.value(out.add(g, D_DV_TRANS), gCamTrans.getdDVTrans());
        } else if (gCamTrans.getiNatTrans().getVal() == 2) {
            out.value(out.add(g, I_TIP_ID_TRANS), gCamTrans.getiTipIDTrans().getVal());
            out.text(out.add(g, D_D_TIP_ID_TRANS), gCamTrans.getiTipIDTrans().getDescripcion());
            out.text(out.add(g, D_NUM_ID_TRANS), gCamTrans.getdNumIDTrans());
        }

        if (gCamTrans.getcNacTrans() != null) {
            out.text(out.add(g, C_NAC_TRANS), gCamTrans.getcNacTrans().name());
            out.text(out.add(g, D_DES_NAC_TRANS), gCamTrans.getcNacTrans().getNombre());
        }

        out.text(out.add(g, D_NUM_ID_CHOF), gCamTrans.getdNumIDChof());
        out.text(out.add(g, D_NOM_CHOF), gCamTrans.getdNomChof());

        if (gCamTrans.getdDomFisc() != null)
            out.text(out.add(g, D_DOM_FISC), gCamTrans.getdDomFisc());

        if (gCamTrans.getdDirChof() != null)
            out.text(out.add(g, D_DIR_CHOF), gCamTrans.getdDirChof());

        if (gCamTrans.getdNombAg() != null)
            out.text(out.add(g, D_NOMB_AG), gCamTrans.getdNombAg());

        if (gCamTrans.getdRucAg() != null) {
            out.text(out.add(g, D_RUC_AG), gCamTrans.getdRucAg());
            out.value(out.add(g, D_DV_AG), gCamTrans.getdDVAg());
        }

        if (gCamTrans.getdNombAg() != null) // como hoy: la condición es dNombAg, no dDirAge
            out.text(out.add(g, D_DIR_AGE), gCamTrans.getdDirAge());
    }

    /**
     * Lee {@code gCamTrans} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgCamTrans.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gCamTrans}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgCamTrans read(Node node) throws SifenException {
        return XmlIn.read(node, TgCamTrans::new, TgCamTransXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gCamTrans}: era el cuerpo de {@code TgCamTrans.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gCamTrans el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgCamTrans gCamTrans, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case I_NAT_TRANS:
                gCamTrans.setiNatTrans(TiNatRec.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_NOM_TRANS:
                gCamTrans.setdNomTrans(XmlIn.text(value));
                break;
            case D_RUC_TRANS:
                gCamTrans.setdRucTrans(XmlIn.text(value));
                break;
            case D_DV_TRANS:
                gCamTrans.setdDVTrans(Short.parseShort(XmlIn.text(value)));
                break;
            case I_TIP_ID_TRANS:
                gCamTrans.setiTipIDTrans(TiTipDoc.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_NUM_ID_TRANS:
                gCamTrans.setdNumIDTrans(XmlIn.text(value));
                break;
            case C_NAC_TRANS:
                gCamTrans.setcNacTrans(PaisType.getByName(XmlIn.text(value)));
                break;
            case D_NUM_ID_CHOF:
                gCamTrans.setdNumIDChof(XmlIn.text(value));
                break;
            case D_NOM_CHOF:
                gCamTrans.setdNomChof(XmlIn.text(value));
                break;
            case D_DOM_FISC:
                gCamTrans.setdDomFisc(XmlIn.text(value));
                break;
            case D_DIR_CHOF:
                gCamTrans.setdDirChof(XmlIn.text(value));
                break;
            case D_NOMB_AG:
                gCamTrans.setdNombAg(XmlIn.text(value));
                break;
            case D_RUC_AG:
                gCamTrans.setdRucAg(XmlIn.text(value));
                break;
            case D_DV_AG:
                gCamTrans.setdDVAg(Short.parseShort(XmlIn.text(value)));
                break;
            case D_DIR_AGE:
                gCamTrans.setdDirAge(XmlIn.text(value));
                break;
        }
    }
}
