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
import org.javabeanstack.sifen.core.fields.request.de.TgCamIVA;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TiAfecIVA;
import org.javabeanstack.sifen.internal.calc.VatCalculator;
import org.javabeanstack.sifen.internal.xml.XmlIn;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.w3c.dom.Node;

import java.math.BigDecimal;
import java.util.Objects;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;

/**
 * Grupo E730 {@code gCamIVA}, IVA del ítem (plan JBSSIF, Fase 7, §7.2.3, lote (c)). Era la escritura de
 * {@code TgCamIVA.setupSOAPElements}, sin cambios.
 *
 * <p>Los tres calculados ({@code dBasGravIVA}, {@code dLiqIVAItem} y {@code dBasExe}) se piden a
 * {@code internal.calc.VatCalculator} en el punto donde se escriben (Q56 (a)), se entregan al grupo por sus setters
 * públicos en el mismo punto que hoy —los dos primeros juntos, después de escribir {@code dTasaIVA}; {@code dBasExe},
 * después de escribir {@code dLiqIVAItem}— y se escriben leyendo el getter («Cómo vuelven los calculados al modelo
 * desde el lote (c) de §7.2.3», puntos 5 y 6).</p>
 *
 * <p>{@code dTasaIVA} se escribe con {@code getdTasaIVA()}. El código viejo escribía {@code integral(dTasaIVA)}
 * (I4-11), pero el campo ya se guarda así: lo normalizan el setter y la lectura del XML, e {@code integral} aplicado
 * dos veces da lo mismo.</p>
 */
public final class TgCamIVAXml {

    private static final String G_CAM_IVA = "gCamIVA";
    private static final String I_AFEC_IVA = "iAfecIVA";
    private static final String D_DES_AFEC_IVA = "dDesAfecIVA";
    private static final String D_PROP_IVA = "dPropIVA";
    private static final String D_TASA_IVA = "dTasaIVA";
    private static final String D_BAS_GRAV_IVA = "dBasGravIVA";
    private static final String D_LIQ_IVA_ITEM = "dLiqIVAItem";
    private static final String D_BAS_EXE = "dBasExe";

    private TgCamIVAXml() {
    }

    /**
     * Escribe {@code gCamIVA} dentro de {@code gCamItem} y deja en el grupo la base gravada, la liquidación y la base
     * exenta que escribe.
     *
     * @param gCamIVA     el grupo.
     * @param gCamItem    elemento padre (E700).
     * @param cMoneOpe    moneda de la operación (D015); el armado de hoy la recibe y no la usa.
     * @param dTotOpeItem total de la operación del ítem (EA008), la base de los tres cálculos.
     * @param out         escritor.
     * @throws SOAPException        si SAAJ no puede crear un elemento.
     * @throws NullPointerException sin el grupo, sin {@code iAfecIVA}, o con los datos que hacen lanzar a
     *                              {@code VatCalculator.taxed} o {@code VatCalculator.exemptBase}, como hoy.
     * @throws ArithmeticException  en los casos de {@code VatCalculator.taxed} y {@code VatCalculator.exemptBase}
     *                              (I7-36), como hoy.
     */
    public static void write(TgCamIVA gCamIVA, SOAPElement gCamItem, CMondT cMoneOpe, BigDecimal dTotOpeItem, XmlOut out)
            throws SOAPException {
        Objects.requireNonNull(gCamIVA); // NPE antes de escribir nada, como la llamada sobre null
        SOAPElement g = out.add(gCamItem, G_CAM_IVA);
        out.value(out.add(g, I_AFEC_IVA), gCamIVA.getiAfecIVA().getVal());
        out.text(out.add(g, D_DES_AFEC_IVA), gCamIVA.getiAfecIVA().getDescripcion());
        out.value(out.add(g, D_PROP_IVA), gCamIVA.getdPropIVA());
        // I4-11: el XSD define dTasaIVA como xs:integer (tdTasaIVA); el grupo ya la guarda sin decimales (10.00 → 10)
        out.value(out.add(g, D_TASA_IVA), gCamIVA.getdTasaIVA());
        // Puntos 5 y 6: se pide a calc, se entrega al grupo por sus setters y se escribe desde el getter
        VatCalculator.Taxed taxed = VatCalculator.taxed(gCamIVA.getiAfecIVA(), gCamIVA.getdPropIVA(),
                gCamIVA.getdTasaIVA(), dTotOpeItem);
        gCamIVA.setdBasGravIVA(taxed.dBasGravIVA());
        gCamIVA.setdLiqIVAItem(taxed.dLiqIVAItem());

        out.value(out.add(g, D_BAS_GRAV_IVA), gCamIVA.getdBasGravIVA());
        out.value(out.add(g, D_LIQ_IVA_ITEM), gCamIVA.getdLiqIVAItem());

        // NT 013 (E737): dBasExe se escribe siempre (§6.3, D25)
        gCamIVA.setdBasExe(VatCalculator.exemptBase(gCamIVA.getiAfecIVA(), gCamIVA.getdPropIVA(),
                gCamIVA.getdTasaIVA(), dTotOpeItem));
        out.value(out.add(g, D_BAS_EXE), gCamIVA.getdBasExe());
    }

    /**
     * Lee {@code gCamIVA} desde su elemento (plan JBSSIF, Fase 7, §7.2.4): crea el grupo con su constructor y le
     * carga cada hijo con {@link #readChild}. Era {@code SifenObjectFactory.getFromNode(node, TgCamIVA.class)}, sin
     * reflexión (E0-11) y con la misma ruta en el error de un campo que no se puede convertir.
     *
     * @param node el elemento {@code gCamIVA}.
     * @return el grupo leído.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static TgCamIVA read(Node node) throws SifenException {
        return XmlIn.read(node, TgCamIVA::new, TgCamIVAXml::readChild);
    }

    /**
     * Carga en el grupo un hijo de {@code gCamIVA}: era el cuerpo de {@code TgCamIVA.setValueFromChildNode}, con la
     * misma forma y el mismo orden. Carga los datos por los setters públicos del grupo. Un hijo que no reconoce se ignora, como hoy.
     *
     * @param gCamIVA el grupo que se está leyendo.
     * @param value   el elemento hijo.
     * @throws SifenException no la lanza: la firma es la de la lectura vieja.
     */
    public static void readChild(TgCamIVA gCamIVA, Node value) throws SifenException {
        switch (value.getLocalName()) {
            case I_AFEC_IVA:
                gCamIVA.setiAfecIVA(TiAfecIVA.getByVal(Short.parseShort(XmlIn.text(value))));
                break;
            case D_PROP_IVA:
                gCamIVA.setdPropIVA(new BigDecimal(XmlIn.text(value)));
                break;
            case D_TASA_IVA:
                gCamIVA.setdTasaIVA(new BigDecimal(XmlIn.text(value))); // el setter aplica integral(), como la asignación vieja
                break;
            case D_BAS_GRAV_IVA:
                gCamIVA.setdBasGravIVA(new BigDecimal(XmlIn.text(value)));
                break;
            case D_LIQ_IVA_ITEM:
                gCamIVA.setdLiqIVAItem(new BigDecimal(XmlIn.text(value)));
                break;
            case D_BAS_EXE:
                gCamIVA.setdBasExe(new BigDecimal(XmlIn.text(value)));
                break;
        }
    }
}
