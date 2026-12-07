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
import org.javabeanstack.sifen.core.fields.request.de.TgCamAE;
import org.javabeanstack.sifen.core.types.TDepartamento;
import org.javabeanstack.sifen.core.types.TiNatVen;
import org.javabeanstack.sifen.core.types.TiTipDoc;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gCamAE}, campos de la autofactura electrónica (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Era la
 * escritura de {@code TgCamAE.setupSOAPElements}, sin cambios.
 */
public final class TgCamAEXml {

    private static final String G_CAM_AE = "gCamAE";
    private static final String I_NAT_VEN = "iNatVen";
    private static final String D_DES_NAT_VEN = "dDesNatVen";
    private static final String I_TIP_ID_VEN = "iTipIDVen";
    private static final String D_D_TIP_ID_VEN = "dDTipIDVen";
    private static final String D_NUM_ID_VEN = "dNumIDVen";
    private static final String D_NOM_VEN = "dNomVen";
    private static final String D_DIR_VEN = "dDirVen";
    private static final String D_NUM_CAS_VEN = "dNumCasVen";
    private static final String C_DEP_VEN = "cDepVen";
    private static final String D_DES_DEP_VEN = "dDesDepVen";
    private static final String C_DIS_VEN = "cDisVen";
    private static final String D_DES_DIS_VEN = "dDesDisVen";
    private static final String C_CIU_VEN = "cCiuVen";
    private static final String D_DES_CIU_VEN = "dDesCiuVen";
    private static final String D_DIR_PROV = "dDirProv";
    private static final String C_DEP_PROV = "cDepProv";
    private static final String D_DES_DEP_PROV = "dDesDepProv";
    private static final String C_DIS_PROV = "cDisProv";
    private static final String D_DES_DIS_PROV = "dDesDisProv";
    private static final String C_CIU_PROV = "cCiuProv";
    private static final String D_DES_CIU_PROV = "dDesCiuProv";

    private TgCamAEXml() {
    }

    /**
     * Escribe {@code gCamAE} dentro de {@code gDtipDE}: el vendedor y el lugar de la transacción. El distrito de cada
     * uno, solo si su código no es 0.
     *
     * @param gCamAE  el grupo.
     * @param gDtipDE elemento padre (E001).
     * @param out     escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code iNatVen}, sin {@code iTipIDVen}, sin {@code cDepVen} o sin
     *                              {@code cDepProv}, como hoy.
     */
    public static void write(TgCamAE gCamAE, SOAPElement gDtipDE, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gCamAE); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gDtipDE, G_CAM_AE);
        out.value(out.add(g, I_NAT_VEN), gCamAE.getiNatVen().getVal());
        out.text(out.add(g, D_DES_NAT_VEN), gCamAE.getiNatVen().getDescripcion());
        out.value(out.add(g, I_TIP_ID_VEN), gCamAE.getiTipIDVen().getVal());
        out.text(out.add(g, D_D_TIP_ID_VEN), gCamAE.getiTipIDVen().getDescripcion());
        out.text(out.add(g, D_NUM_ID_VEN), gCamAE.getdNumIDVen());
        out.text(out.add(g, D_NOM_VEN), gCamAE.getdNomVen());
        out.text(out.add(g, D_DIR_VEN), gCamAE.getdDirVen());
        out.value(out.add(g, D_NUM_CAS_VEN), gCamAE.getdNumCasVen());
        out.value(out.add(g, C_DEP_VEN), gCamAE.getcDepVen().getVal());
        out.text(out.add(g, D_DES_DEP_VEN), gCamAE.getcDepVen().getDescripcion());

        if (gCamAE.getcDisVen() != 0) {
            out.value(out.add(g, C_DIS_VEN), gCamAE.getcDisVen());
            out.text(out.add(g, D_DES_DIS_VEN), gCamAE.getdDesDisVen());
        }

        out.requiredNonZero(g, C_CIU_VEN, gCamAE.getcCiuVen(), "JBS-E-20", "gDtipDE.gCamAE.cCiuVen"); // E3-04 (§7.8)
        out.text(out.add(g, D_DES_CIU_VEN), gCamAE.getdDesCiuVen());
        out.text(out.add(g, D_DIR_PROV), gCamAE.getdDirProv());
        out.value(out.add(g, C_DEP_PROV), gCamAE.getcDepProv().getVal());
        out.text(out.add(g, D_DES_DEP_PROV), gCamAE.getcDepProv().getDescripcion());

        if (gCamAE.getcDisProv() != 0) {
            out.value(out.add(g, C_DIS_PROV), gCamAE.getcDisProv());
            out.text(out.add(g, D_DES_DIS_PROV), gCamAE.getdDesDisProv());
        }

        out.requiredNonZero(g, C_CIU_PROV, gCamAE.getcCiuProv(), "JBS-E-24", "gDtipDE.gCamAE.cCiuProv"); // E3-04 (§7.8)
        out.text(out.add(g, D_DES_CIU_PROV), gCamAE.getdDesCiuProv());
    }

    /**
     * Lee {@code gCamAE} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgCamAE.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gCamAE}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgCamAE read(Node node) throws SifenException {
        return XmlIn.read(node, TgCamAE::new, TgCamAEXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gCamAE}: era el cuerpo de {@code TgCamAE.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gCamAE el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgCamAE gCamAE, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case I_NAT_VEN:
                gCamAE.setiNatVen(TiNatVen.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case I_TIP_ID_VEN:
                gCamAE.setiTipIDVen(TiTipDoc.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_NUM_ID_VEN:
                gCamAE.setdNumIDVen(XmlIn.text(value));
                break;
            case D_NOM_VEN:
                gCamAE.setdNomVen(XmlIn.text(value));
                break;
            case D_DIR_VEN:
                gCamAE.setdDirVen(XmlIn.text(value));
                break;
            case D_NUM_CAS_VEN:
                gCamAE.setdNumCasVen(Integer.parseInt(XmlIn.text(value)));
                break;
            case C_DEP_VEN:
                gCamAE.setcDepVen(TDepartamento.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case C_DIS_VEN:
                gCamAE.setcDisVen(Short.parseShort(XmlIn.text(value)));
                break;
            case D_DES_DIS_VEN:
                gCamAE.setdDesDisVen(XmlIn.text(value));
                break;
            case C_CIU_VEN:
                gCamAE.setcCiuVen(Integer.parseInt(XmlIn.text(value)));
                break;
            case D_DES_CIU_VEN:
                gCamAE.setdDesCiuVen(XmlIn.text(value));
                break;
            case D_DIR_PROV:
                gCamAE.setdDirProv(XmlIn.text(value));
                break;
            case C_DEP_PROV:
                gCamAE.setcDepProv(TDepartamento.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case C_DIS_PROV:
                gCamAE.setcDisProv(Short.parseShort(XmlIn.text(value)));
                break;
            case D_DES_DIS_PROV:
                gCamAE.setdDesDisProv(XmlIn.text(value));
                break;
            case C_CIU_PROV:
                gCamAE.setcCiuProv(Integer.parseInt(XmlIn.text(value)));
                break;
            case D_DES_CIU_PROV:
                gCamAE.setdDesCiuProv(XmlIn.text(value));
                break;
        }
    }
}
