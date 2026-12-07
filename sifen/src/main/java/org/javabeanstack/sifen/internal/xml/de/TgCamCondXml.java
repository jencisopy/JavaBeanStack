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
import org.javabeanstack.sifen.core.fields.request.de.TgCamCond;
import org.javabeanstack.sifen.core.fields.request.de.TgPaConEIni;
import org.javabeanstack.sifen.core.types.TiCondOpe;
import org.javabeanstack.sifen.internal.calc.FieldRuleException;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo {@code gCamCond}, condición de la operación (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Era la escritura de
 * {@code TgCamCond.setupSOAPElements}, sin cambios. Los pagos al contado se escriben con {@link TgPaConEIniXml} y
 * el crédito con {@link TgPagCredXml}.
 */
public final class TgCamCondXml {

    private static final String G_CAM_COND = "gCamCond";
    private static final String I_COND_OPE = "iCondOpe";
    private static final String D_D_COND_OPE = "dDCondOpe";
    private static final String G_PA_CON_E_INI = "gPaConEIni";
    private static final String G_PAG_CRED = "gPagCred";

    private TgCamCondXml() {
    }

    /**
     * Escribe {@code gCamCond} dentro de {@code gDtipDE}. Los pagos de la lista van con la condición contado o con una
     * entrega inicial; el crédito, solo con la condición crédito.
     *
     * <p>Desde §7.8 (E3-02) un dato que falta o sobra en la condición da {@code FieldRuleException} con el código de la
     * regla de la validación previa, en lugar de la {@code NullPointerException} o del XML que SIFEN rechaza: con la
     * condición crédito y sin {@code gPagCred}, {@code E640}; con la condición contado y sin la lista de pagos,
     * {@code E605}; con una entrega inicial y sin la lista, {@code E605a}; con la condición crédito, sin entrega inicial
     * y con la lista, {@code E605b} (antes se escribía {@code gPaConEIni}, rechazo 1552).</p>
     *
     * @param gCamCond el grupo.
     * @param gDtipDE  elemento padre (E001).
     * @param out      escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code iCondOpe} o con un pago nulo, como hoy.
     */
    public static void write(TgCamCond gCamCond, SOAPElement gDtipDE, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gCamCond); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gDtipDE, G_CAM_COND);
        out.value(out.add(g, I_COND_OPE), gCamCond.getiCondOpe().getVal());
        out.text(out.add(g, D_D_COND_OPE), gCamCond.getiCondOpe().getDescripcion());

        // E3-02 (§7.8): el crédito sin sus condiciones (E640) ya no da NPE al preguntar por la entrega inicial
        boolean contado = gCamCond.getiCondOpe().getVal() == 1;
        if (!contado && gCamCond.getgPagCred() == null) {
            throw new FieldRuleException("E640", "gDtipDE.gCamCond.gPagCred");
        }
        boolean entregaInicial = !contado && gCamCond.getgPagCred().getdMonEnt() != null;
        if (contado || entregaInicial) {
            if (gCamCond.getgPaConEIniList() == null) {
                throw new FieldRuleException(contado ? "E605" : "E605a", "gDtipDE.gCamCond.gPaConEIni[]");
            }
        } else if (gCamCond.getgPaConEIniList() != null && !gCamCond.getgPaConEIniList().isEmpty()) {
            // una lista vacía no escribía nada y sigue sin escribir nada
            throw new FieldRuleException("E605b", "gDtipDE.gCamCond.gPaConEIni[]");
        }

        if (contado || entregaInicial) {
            for (TgPaConEIni gPaConEIni : gCamCond.getgPaConEIniList()) {
                TgPaConEIniXml.write(gPaConEIni, g, out);
            }
        }

        if (gCamCond.getiCondOpe().getVal() == 2)
            TgPagCredXml.write(gCamCond.getgPagCred(), g, out);
    }

    /**
     * Lee {@code gCamCond} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgCamCond.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gCamCond}.
     * @return el grupo leído.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static TgCamCond read(Node node) throws SifenException {
        return XmlIn.read(node, TgCamCond::new, TgCamCondXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gCamCond}: era el cuerpo de {@code TgCamCond.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo y lee los grupos hijos con su
     * clase {@code Xml}. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gCamCond el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static void readChild(TgCamCond gCamCond, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case I_COND_OPE:
                gCamCond.setiCondOpe(TiCondOpe.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case G_PA_CON_E_INI:
                {
                    List<TgPaConEIni> gPaConEIniList = gCamCond.getgPaConEIniList();
                    if (gPaConEIniList == null) {
                        gPaConEIniList = new ArrayList<>();
                        gCamCond.setgPaConEIniList(gPaConEIniList);
                    }
                    gPaConEIniList.add(TgPaConEIniXml.read(value));
                }
                break;
            case G_PAG_CRED:
                gCamCond.setgPagCred(TgPagCredXml.read(value));
                break;
        }
    }
}
