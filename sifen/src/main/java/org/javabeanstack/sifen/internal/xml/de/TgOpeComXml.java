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
import org.javabeanstack.sifen.core.fields.request.de.TgOblAfe;
import org.javabeanstack.sifen.core.fields.request.de.TgOpeCom;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TTipTra;
import org.javabeanstack.sifen.core.types.TdCondTiCam;
import org.javabeanstack.sifen.core.types.TiCondAnt;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo D010 {@code gOpeCom}, campos inherentes a la operación comercial (plan JBSSIF, Fase 7, §7.2.3, lote (a)).
 * Era la escritura de {@code TgOpeCom.setupSOAPElements}, sin cambios. Las obligaciones afectadas (D030) se
 * escriben con {@link TgOblAfeXml}.
 */
public final class TgOpeComXml {

    private static final String G_OPE_COM = "gOpeCom";
    private static final String I_TIP_TRA = "iTipTra";
    private static final String D_DES_TIP_TRA = "dDesTipTra";
    private static final String I_T_IMP = "iTImp";
    private static final String D_DES_T_IMP = "dDesTImp";
    private static final String C_MONE_OPE = "cMoneOpe";
    private static final String D_DES_MONE_OPE = "dDesMoneOpe";
    private static final String D_COND_TI_CAM = "dCondTiCam";
    private static final String D_TI_CAM = "dTiCam";
    private static final String I_COND_ANT = "iCondAnt";
    private static final String D_DES_COND_ANT = "dDesCondAnt";
    private static final String G_OBL_AFE = "gOblAfe";

    private TgOpeComXml() {
    }

    /**
     * Escribe {@code gOpeCom} dentro de {@code gDatGralOpe}. El tipo de transacción va solo en la factura y en la
     * autofactura ({@code iTiDE} 1 o 4); la condición y el tipo de cambio, solo fuera de guaraníes; la condición
     * del anticipo, si tiene valor. Después de los campos, una {@code gOblAfe} por cada obligación de la lista con
     * código; las nulas o sin código se saltean.
     *
     * @param gOpeCom     el grupo.
     * @param gDatGralOpe elemento padre (D001).
     * @param iTiDE       tipo de DE (C002).
     * @param out         escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code iTipTra} en la factura o la autofactura, sin {@code iTImp}, sin
     *                              {@code cMoneOpe} o sin {@code dCondTiCam} fuera de guaraníes, como hoy. Un
     *                              {@code dTiCam} nulo con {@code dCondTiCam} 1 lanza {@code FieldRuleException}
     *                              ({@code D018}; antes salía el texto {@code null}, E3-03 de §7.8).
     */
    public static void write(TgOpeCom gOpeCom, SOAPElement gDatGralOpe, TTiDE iTiDE, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gOpeCom); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gDatGralOpe, G_OPE_COM);
        if (iTiDE.getVal() == 1 || iTiDE.getVal() == 4) {
            out.value(out.add(g, I_TIP_TRA), gOpeCom.getiTipTra().getVal());
            out.text(out.add(g, D_DES_TIP_TRA), gOpeCom.getiTipTra().getDescripcion());
        }

        out.value(out.add(g, I_T_IMP), gOpeCom.getiTImp().getVal());
        out.text(out.add(g, D_DES_T_IMP), gOpeCom.getiTImp().getDescripcion());
        out.text(out.add(g, C_MONE_OPE), gOpeCom.getcMoneOpe().name());
        out.text(out.add(g, D_DES_MONE_OPE), gOpeCom.getcMoneOpe().getDescripcion());

        if (!gOpeCom.getcMoneOpe().name().equals("PYG")) {
            out.value(out.add(g, D_COND_TI_CAM), gOpeCom.getdCondTiCam().getVal());
            if (gOpeCom.getdCondTiCam().getVal() == 1) {
                out.required(g, D_TI_CAM, gOpeCom.getdTiCam(), "D018", "gDatGralOpe.gOpeCom.dTiCam"); // E3-03 (§7.8)
            }
        }

        if (gOpeCom.getiCondAnt() != null) {
            out.value(out.add(g, I_COND_ANT), gOpeCom.getiCondAnt().getVal());
            out.text(out.add(g, D_DES_COND_ANT), gOpeCom.getiCondAnt().getDescripcion());
        }

        // NT 018 (D030): obligaciones afectadas, después de los campos de gOpeCom (§6.1, I0-01)
        if (gOpeCom.getgOblAfeList() != null) {
            for (TgOblAfe gOblAfe : gOpeCom.getgOblAfeList()) {
                if (gOblAfe != null && gOblAfe.getcOblAfe() != null) { // sin la validación previa, un nulo no da NPE (D031 lo reporta)
                    TgOblAfeXml.write(gOblAfe, g, out);
                }
            }
        }
    }

    /**
     * Lee {@code gOpeCom} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgOpeCom.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gOpeCom}.
     * @return el grupo leído.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static TgOpeCom read(Node node) throws SifenException {
        return XmlIn.read(node, TgOpeCom::new, TgOpeComXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gOpeCom}: era el cuerpo de {@code TgOpeCom.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo y lee los grupos hijos con su
     * clase {@code Xml}. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gOpeCom el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static void readChild(TgOpeCom gOpeCom, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case I_TIP_TRA:
                gOpeCom.setiTipTra(TTipTra.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case I_T_IMP:
                gOpeCom.setiTImp(TTImp.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case C_MONE_OPE:
                gOpeCom.setcMoneOpe(CMondT.getByName(XmlIn.text(value)));
                break;
            case D_COND_TI_CAM:
                gOpeCom.setdCondTiCam(TdCondTiCam.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_TI_CAM:
                gOpeCom.setdTiCam(new BigDecimal(XmlIn.text(value)));
                break;
            case I_COND_ANT:
                gOpeCom.setiCondAnt(TiCondAnt.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case G_OBL_AFE:
                {
                    List<TgOblAfe> gOblAfeList = gOpeCom.getgOblAfeList();
                    if (gOblAfeList == null) {
                        gOblAfeList = new ArrayList<>();
                        gOpeCom.setgOblAfeList(gOblAfeList);
                    }
                    gOblAfeList.add(TgOblAfeXml.read(value));
                }
                break;
        }
    }
}
