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
import org.javabeanstack.sifen.core.fields.request.de.TgCamDEAsoc;
import org.javabeanstack.sifen.core.types.TTipTra;
import org.javabeanstack.sifen.core.types.TdTipCons;
import org.javabeanstack.sifen.core.types.TiTIpoDoc;
import org.javabeanstack.sifen.core.types.TiTipDocAso;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.math.BigInteger;
import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo H001 {@code gCamDEAsoc}, documento asociado (plan JBSSIF, Fase 7, §7.2.3, lote (d)). Era la escritura de
 * {@code TgCamDEAsoc.setupSOAPElements}, sin cambios: el orden es el del XSD v150 (E6-01) y {@code dRucFus} va al
 * final (NT 023, H018).
 */
public final class TgCamDEAsocXml {

    private static final String G_CAM_DE_ASOC = "gCamDEAsoc";
    private static final String I_TIP_DOC_ASO = "iTipDocAso";
    private static final String D_DES_TIP_DOC_ASO = "dDesTipDocAso";
    private static final String D_CD_CDE_REF = "dCdCDERef";
    private static final String D_N_TIM_DI = "dNTimDI";
    private static final String D_EST_DOC_ASO = "dEstDocAso";
    private static final String D_P_EXP_DOC_ASO = "dPExpDocAso";
    private static final String D_NUM_DOC_ASO = "dNumDocAso";
    private static final String I_TIPO_DOC_ASO = "iTipoDocAso";
    private static final String D_D_TIPO_DOC_ASO = "dDTipoDocAso";
    private static final String D_FEC_EMI_DI = "dFecEmiDI";
    private static final String D_NUM_COM_RET = "dNumComRet";
    private static final String D_NUM_RES_CF = "dNumResCF";
    private static final String I_TIP_CONS = "iTipCons";
    private static final String D_DES_TIP_CONS = "dDesTipCons";
    private static final String D_NUM_CONS = "dNumCons";
    private static final String D_NUM_CONTROL = "dNumControl";
    private static final String D_RUC_FUS = "dRucFus";

    private TgCamDEAsocXml() {
    }

    /**
     * Escribe un {@code gCamDEAsoc} dentro de {@code DE}.
     *
     * @param gCamDEAsoc        el grupo.
     * @param DE                elemento padre (A002).
     * @param iTipTra           tipo de transacción (D011); puede ser {@code null}.
     * @param withholdingExists si hay retención: entonces va {@code dNumComRet}.
     * @param out               escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el grupo, sin {@code iTipDocAso}, o sin los datos que exige el tipo de
     *                              documento asociado ({@code iTipoDocAso}, {@code dFecEmiDI}, {@code iTipCons}), como
     *                              hoy.
     */
    public static void write(TgCamDEAsoc gCamDEAsoc, SOAPElement DE, TTipTra iTipTra, boolean withholdingExists,
                             XmlOut out) throws SOAPException {
        Objects.requireNonNull(gCamDEAsoc); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(DE, G_CAM_DE_ASOC);
        out.value(out.add(g, I_TIP_DOC_ASO), gCamDEAsoc.getiTipDocAso().getVal());
        out.text(out.add(g, D_DES_TIP_DOC_ASO), gCamDEAsoc.getiTipDocAso().getDescripcion());

        if (gCamDEAsoc.getiTipDocAso().getVal() == 1)
            out.text(out.add(g, D_CD_CDE_REF), gCamDEAsoc.getdCdCDERef());
        else if (gCamDEAsoc.getiTipDocAso().getVal() == 2) {
            out.text(out.add(g, D_N_TIM_DI), gCamDEAsoc.getdNTimDI());
            out.text(out.add(g, D_EST_DOC_ASO), gCamDEAsoc.getdEstDocAso());
            out.text(out.add(g, D_P_EXP_DOC_ASO), gCamDEAsoc.getdPExpDocAso());
            out.text(out.add(g, D_NUM_DOC_ASO), gCamDEAsoc.getdNumDocAso());
            out.value(out.add(g, I_TIPO_DOC_ASO), gCamDEAsoc.getiTipoDocAso().getVal());
            out.text(out.add(g, D_D_TIPO_DOC_ASO), gCamDEAsoc.getiTipoDocAso().getDescripcion());
            out.date(out.add(g, D_FEC_EMI_DI), gCamDEAsoc.getdFecEmiDI());
        }

        // E6-01 (§6.2): orden del XSD v150 —dNumComRet, dNumResCF y después la constancia (iTipCons…)—
        if (withholdingExists)
            out.text(out.add(g, D_NUM_COM_RET), gCamDEAsoc.getdNumComRet());

        if (iTipTra != null && iTipTra.getVal() == 12)
            out.text(out.add(g, D_NUM_RES_CF), gCamDEAsoc.getdNumResCF());

        if (gCamDEAsoc.getiTipDocAso().getVal() == 3) {
            out.value(out.add(g, I_TIP_CONS), gCamDEAsoc.getiTipCons().getVal());
            out.text(out.add(g, D_DES_TIP_CONS), gCamDEAsoc.getiTipCons().getDescripcion());

            if (gCamDEAsoc.getiTipCons().getVal() == 2) {
                out.required(g, D_NUM_CONS, gCamDEAsoc.getdNumCons(), "H016", "gCamDEAsoc[].dNumCons"); // E3-03 (§7.8)
                out.text(out.add(g, D_NUM_CONTROL), gCamDEAsoc.getdNumControl());
            }
        }

        // NT 023 (H018): RUC fusionado, el último del grupo; solo si se cargó (H018a: solo en NC, ND y NR)
        if (gCamDEAsoc.getdRucFus() != null && !gCamDEAsoc.getdRucFus().isBlank())
            out.text(out.add(g, D_RUC_FUS), gCamDEAsoc.getdRucFus());
    }

    /**
     * Lee {@code gCamDEAsoc} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgCamDEAsoc.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gCamDEAsoc}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgCamDEAsoc read(Node node) throws SifenException {
        return XmlIn.read(node, TgCamDEAsoc::new, TgCamDEAsocXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gCamDEAsoc}: era el cuerpo de {@code TgCamDEAsoc.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo; los que el setter
     * rellena con ceros o no admite, con el valor tal como vino del XML, por la carga cruda de la base
     * ({@code internalRaw}, I7-73). Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gCamDEAsoc el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgCamDEAsoc gCamDEAsoc, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case D_RUC_FUS:
                gCamDEAsoc.setdRucFus(XmlIn.text(value));
                break;
            case I_TIP_DOC_ASO:
                gCamDEAsoc.setiTipDocAso(TiTipDocAso.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_CD_CDE_REF:
                gCamDEAsoc.setdCdCDERef(XmlIn.text(value));
                break;
            case D_N_TIM_DI:
                gCamDEAsoc.setdNTimDI(XmlIn.text(value));
                break;
            case D_EST_DOC_ASO:
                {
                    String raw = XmlIn.text(value);
                    gCamDEAsoc.internalRaw(raw, () -> gCamDEAsoc.setdEstDocAso(raw));
                }
                break;
            case D_P_EXP_DOC_ASO:
                {
                    String raw = XmlIn.text(value);
                    gCamDEAsoc.internalRaw(raw, () -> gCamDEAsoc.setdPExpDocAso(raw));
                }
                break;
            case D_NUM_DOC_ASO:
                {
                    String raw = XmlIn.text(value);
                    gCamDEAsoc.internalRaw(raw, () -> gCamDEAsoc.setdNumDocAso(raw));
                }
                break;
            case I_TIPO_DOC_ASO:
                gCamDEAsoc.setiTipoDocAso(TiTIpoDoc.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_FEC_EMI_DI:
                gCamDEAsoc.setdFecEmiDI(XmlIn.date(value));
                break;
            case I_TIP_CONS:
                gCamDEAsoc.setiTipCons(TdTipCons.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_NUM_CONS:
                gCamDEAsoc.setdNumCons(new BigInteger(XmlIn.text(value)));
                break;
            case D_NUM_CONTROL:
                gCamDEAsoc.setdNumControl(XmlIn.text(value));
                break;
            case D_NUM_RES_CF:
                gCamDEAsoc.setdNumResCF(XmlIn.text(value));
                break;
            case D_NUM_COM_RET:
                gCamDEAsoc.setdNumComRet(XmlIn.text(value));
                break;
        }
    }
}
