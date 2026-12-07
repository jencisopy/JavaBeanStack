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
import org.javabeanstack.sifen.core.fields.request.de.TgCuotas;
import org.javabeanstack.sifen.core.fields.request.de.TgPagCred;
import org.javabeanstack.sifen.core.types.TiCondCred;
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
 * Grupo {@code gPagCred}, operación a crédito (plan JBSSIF, Fase 7, §7.2.3, lote (b)). Era la escritura de
 * {@code TgPagCred.setupSOAPElements}, sin cambios. Las cuotas se escriben con {@link TgCuotasXml}.
 */
public final class TgPagCredXml {

    private static final String G_PAG_CRED = "gPagCred";
    private static final String I_COND_CRED = "iCondCred";
    private static final String D_D_COND_CRED = "dDCondCred";
    private static final String D_PLAZO_CRE = "dPlazoCre";
    private static final String D_CUOTAS = "dCuotas";
    private static final String D_MON_ENT = "dMonEnt";
    private static final String G_CUOTAS = "gCuotas";

    private TgPagCredXml() {
    }

    /**
     * Escribe {@code gPagCred} dentro de {@code gCamCond}. El plazo va si tiene valor o con la condición 1 (plazo);
     * la cantidad de cuotas, si no es 0 o con la condición 2 (cuota); la entrega inicial, si tiene valor; y una
     * {@code gCuotas} por cada cuota de la lista, si la lista está cargada.
     *
     * @param gPagCred el grupo.
     * @param gCamCond elemento padre.
     * @param out      escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin {@code iCondCred}, con una cuota nula o con un dato que falta en una cuota,
     *                              como hoy.
     */
    public static void write(TgPagCred gPagCred, SOAPElement gCamCond, XmlOut out) throws SOAPException {
        Objects.requireNonNull(gPagCred); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gCamCond, G_PAG_CRED);
        out.value(out.add(g, I_COND_CRED), gPagCred.getiCondCred().getVal());
        out.text(out.add(g, D_D_COND_CRED), gPagCred.getiCondCred().getDescripcion());

        if (gPagCred.getdPlazoCre() != null || gPagCred.getiCondCred().getVal() == 1)
            out.text(out.add(g, D_PLAZO_CRE), gPagCred.getdPlazoCre());

        // E3-04 (§7.8): en cuotas la cantidad es obligatoria (E644); sin cargar valía 0 y se escribía
        if (gPagCred.getiCondCred().getVal() == 2)
            out.requiredNonZero(g, D_CUOTAS, gPagCred.getdCuotas(), "E644", "gDtipDE.gCamCond.gPagCred.dCuotas");
        else if (gPagCred.getdCuotas() != 0)
            out.value(out.add(g, D_CUOTAS), gPagCred.getdCuotas());

        if (gPagCred.getdMonEnt() != null)
            out.value(out.add(g, D_MON_ENT), gPagCred.getdMonEnt());

        if (gPagCred.getgCuotasList() != null) {
            for (TgCuotas gCuotas : gPagCred.getgCuotasList()) {
                TgCuotasXml.write(gCuotas, g, out);
            }
        }
    }

    /**
     * Lee {@code gPagCred} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgPagCred.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gPagCred}.
     * @return el grupo leído.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static TgPagCred read(Node node) throws SifenException {
        return XmlIn.read(node, TgPagCred::new, TgPagCredXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gPagCred}: era el cuerpo de {@code TgPagCred.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo y lee los grupos hijos con su
     * clase {@code Xml}. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gPagCred el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException lo que lanza la lectura de un grupo hijo, como hoy.
     */
    public static void readChild(TgPagCred gPagCred, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case I_COND_CRED:
                gPagCred.setiCondCred(TiCondCred.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_PLAZO_CRE:
                gPagCred.setdPlazoCre(XmlIn.text(value));
                break;
            case D_CUOTAS:
                gPagCred.setdCuotas(Short.parseShort(XmlIn.text(value)));
                break;
            case D_MON_ENT:
                gPagCred.setdMonEnt(new BigDecimal(XmlIn.text(value)));
                break;
            case G_CUOTAS:
                {
                    List<TgCuotas> gCuotasList = gPagCred.getgCuotasList();
                    if (gCuotasList == null) {
                        gCuotasList = new ArrayList<>();
                        gPagCred.setgCuotasList(gCuotasList);
                    }
                    gCuotasList.add(TgCuotasXml.read(value));
                }
                break;
        }
    }
}
