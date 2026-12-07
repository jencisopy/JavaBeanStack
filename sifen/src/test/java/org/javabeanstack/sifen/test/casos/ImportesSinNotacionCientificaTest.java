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
package org.javabeanstack.sifen.test.casos;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import jakarta.xml.soap.SOAPElement;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.validation.SifenValidationException;
import org.javabeanstack.sifen.core.validation.ValidationError;
import org.javabeanstack.sifen.internal.request.SoapHelper;
import org.javabeanstack.sifen.internal.xml.XmlOut;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Importes sin notación científica en el XML (plan JBSSIF, E7-10; aviso de {@code JBSENT}, M3-02 e I3-01 de ese plan):
 * {@code XmlOut.value} escribía un {@link BigDecimal} con {@code toString()}, que usa exponente con escala negativa
 * ({@code stripTrailingZeros()} sobre 1000 da {@code 1E+3}) y con un valor menor que 0,000001 ({@code 0.00000001} da
 * {@code 1E-8}, y el MT admite 8 decimales en {@code dCantProSer} y {@code dPUniProSer}), también el cero con más de 6
 * decimales ({@code 0.00000000}, como lo da una columna de 8 decimales, sale {@code 0E-8}). {@code xs:decimal} no admite el
 * exponente, así que el {@code rDE} no cumplía el XSD y SIFEN lo rechaza. Desde E7-10 se escribe con
 * {@code toPlainString()}.
 *
 * <p>Los casos salen del hallazgo y del XSD ({@code xs:decimal}), no de la implementación: un importe entero con escala
 * negativa, una cantidad de 8 decimales menor que 0,000001, y lo que no debe cambiar (escala de 0 a 6, el nulo y los
 * demás tipos). Antes de E7-10 fallan las pruebas que miran el texto del XML o lo validan contra el XSD.</p>
 */
public class ImportesSinNotacionCientificaTest {

    private static final SifenConfig CON_VALIDACION = FixturesSifen.configuracionConValidacion();
    /** Texto de un número con exponente, como lo escribe {@code BigDecimal.toString()}. */
    private static final Pattern EXPONENTE = Pattern.compile("-?[0-9.]+E[+-]?[0-9]+");

    private static String generar(DocumentoElectronico de) throws SifenException {
        return de.generarXml(FixturesSifen.contexto(CON_VALIDACION), CON_VALIDACION);
    }

    /** Los códigos de error (no los avisos) de la validación previa; vacío si el DE se arma. */
    private static Set<String> errores(DocumentoElectronico de) {
        Set<String> codigos = new TreeSet<>();
        try {
            generar(de);
        } catch (SifenValidationException e) {
            for (ValidationError err : e.getErrors()) {
                if (err.isError()) {
                    codigos.add(err.getCode());
                }
            }
        } catch (SifenException e) {
            Assertions.fail("la validación previa terminó con " + e.getCode() + ": " + e.getUserMessage());
        }
        return codigos;
    }

    /** DE-6 de la batería (factura en guaraníes, un ítem gravado al 10 %, contado), con el nombre del emisor del MT (D105). */
    private static DocumentoElectronico factura(String cantidad, BigDecimal precio, String pago) {
        DocumentoElectronico de = CasosDePrueba.facturaPygB2cSinRedondeo();
        de.getgDatGralOpe().getgEmis().setdNomEmi(CasosFase12.LEYENDA_EMISOR);
        TgCamItem item = de.getgDtipDE().getgCamItemList().get(0);
        item.setdCantProSer(new BigDecimal(cantidad));
        item.getgValorItem().setdPUniProSer(precio);
        de.getgDtipDE().getgCamCond().getgPaConEIniList().get(0).setdMonTiPag(new BigDecimal(pago));
        return de;
    }

    /** Los elementos sin hijos elemento cuyo texto es un número con exponente; vacío si no hay ninguno. */
    private static List<String> conExponente(String xml) throws Exception {
        List<String> malos = new ArrayList<>();
        NodeList todos = XmlCanonico.parsear(xml).getElementsByTagNameNS("*", "*");
        for (int i = 0; i < todos.getLength(); i++) {
            Element e = (Element) todos.item(i);
            boolean hoja = true;
            for (Node n = e.getFirstChild(); n != null; n = n.getNextSibling()) {
                hoja &= n.getNodeType() != Node.ELEMENT_NODE;
            }
            if (hoja && EXPONENTE.matcher(e.getTextContent().trim()).matches()) {
                malos.add(e.getLocalName() + "=" + e.getTextContent().trim());
            }
        }
        return malos;
    }

    /** Un precio entero con escala negativa ({@code stripTrailingZeros()} sobre 1000) se escribe {@code 1000} y valida contra el XSD. */
    @Test
    public void unPrecioConEscalaNegativaSeEscribeSinExponente() throws Exception {
        BigDecimal precio = new BigDecimal("1000").stripTrailingZeros();
        Assertions.assertEquals("1E+3", precio.toString(), "premisa: toString() da exponente");
        DocumentoElectronico de = factura("1", precio, "1000");
        Assertions.assertEquals(Set.of(), errores(de), "la validación previa no frena (escala negativa = 0 decimales)");
        String xml = generar(de);
        Assertions.assertEquals("1000", XmlCanonico.texto(xml, "dPUniProSer"));
        Assertions.assertEquals(List.of(), conExponente(xml), "ningún número del rDE con exponente");
        XsdLocal.validarRde(xml);
    }

    /** {@code new BigDecimal("1E+3")}, cargado así por el consumidor, da el mismo texto que 1000. */
    @Test
    public void unPrecioCargadoComo1EMas3SeEscribe1000() throws Exception {
        DocumentoElectronico de = factura("1", new BigDecimal("1E+3"), "1000");
        String xml = generar(de);
        Assertions.assertEquals("1000", XmlCanonico.texto(xml, "dPUniProSer"));
        Assertions.assertEquals(List.of(), conExponente(xml));
        XsdLocal.validarRde(xml);
    }

    /**
     * Una cantidad de 8 decimales menor que 0,000001 (válida en el MT: {@code dCantProSer} N 1-10 p(0-8)) se escribe
     * {@code 0.00000001} y valida contra el XSD. El precio (13 cifras, dentro de las 15 del MT) deja un total de 10 000 Gs.
     */
    @Test
    public void unaCantidadMenorQueUnMillonesimoSeEscribeSinExponente() throws Exception {
        Assertions.assertEquals("1E-8", new BigDecimal("0.00000001").toString(), "premisa: toString() da exponente");
        DocumentoElectronico de = factura("0.00000001", new BigDecimal("1000000000000"), "10000");
        Assertions.assertEquals(Set.of(), errores(de), "la validación previa no frena (8 decimales admitidos)");
        String xml = generar(de);
        Assertions.assertEquals("0.00000001", XmlCanonico.texto(xml, "dCantProSer"));
        Assertions.assertEquals("10000", XmlCanonico.texto(xml, "dTotBruOpeItem"));
        Assertions.assertEquals(List.of(), conExponente(xml), "ningún número del rDE con exponente");
        XsdLocal.validarRde(xml);
    }

    /**
     * Un descuento cero con 8 decimales ({@code 0.00000000}, el de una columna de 8 decimales) se escribía {@code 0E-8};
     * ahora sale {@code 0.00000000} y el {@code rDE} valida contra el XSD.
     */
    @Test
    public void unDescuentoCeroConOchoDecimalesSeEscribeSinExponente() throws Exception {
        BigDecimal cero = new BigDecimal("0.00000000");
        Assertions.assertEquals("0E-8", cero.toString(), "premisa: toString() da exponente");
        DocumentoElectronico de = factura("1", new BigDecimal("47789"), "47789");
        de.getgDtipDE().getgCamItemList().get(0).getgValorItem().getgValorRestaItem().setdDescItem(cero);
        Assertions.assertEquals(Set.of(), errores(de));
        String xml = generar(de);
        Assertions.assertEquals("0.00000000", XmlCanonico.texto(xml, "dDescItem"));
        Assertions.assertEquals(List.of(), conExponente(xml), "ningún número del rDE con exponente");
        XsdLocal.validarRde(xml);
    }

    /**
     * El enlace del QR lleva {@code dTotGralOpe} con el mismo texto que su elemento del XML (I7-276): con un total cero de 8
     * decimales (comisión {@code 0.00000000}, precio 0) el enlace decía {@code 0E-8} y el elemento, desde E7-10,
     * {@code 0.00000000}. Firmado con la validación apagada (el caso es solo para mirar el texto).
     */
    @Test
    public void elQrLlevaElTotalSinExponente() throws Exception {
        DocumentoElectronico de = factura("1", BigDecimal.ZERO, "0");
        de.getgTotSub().setdComi(new BigDecimal("0.00000000"));
        String xml = de.generateSignedXml(FixturesSifen.configuracion());
        Assertions.assertEquals("0.00000000", XmlCanonico.texto(xml, "dTotGralOpe"), "premisa: el total tiene 8 decimales");
        java.util.regex.Matcher m = Pattern.compile("[?&]dTotGralOpe=([^&]*)").matcher(XmlCanonico.texto(xml, "dCarQR"));
        Assertions.assertTrue(m.find(), "el QR lleva dTotGralOpe");
        Assertions.assertEquals("0.00000000", m.group(1), "dTotGralOpe del QR (solo ese parámetro: el enlace lleva el CDC)");
    }

    /**
     * Fuera del tope de los cálculos ({@code Scales.calculable}) el importe se escribe con {@code toString()}, como antes de
     * E7-10: con la validación previa apagada, {@code 1E+2000000000} en {@code toPlainString()} no entraba en la memoria
     * ({@code OutOfMemoryError}) y {@code 1E+100000000} daba un XML de 100 MB (ciclo 2). La validación activa lo rechaza.
     */
    @Test
    public void fueraDelTopeSeEscribeConExponenteComoAntes() throws Exception {
        Assertions.assertEquals("1E+2000000000", escrito(new BigDecimal("1E+2000000000")));
        Assertions.assertEquals("1E-1001", escrito(new BigDecimal("1E-1001")));
        Assertions.assertEquals("0E+1000", escrito(new BigDecimal("0E+1000")));
        DocumentoElectronico de = CasosFase12.vehiculoNuevo();
        de.getgDtipDE().getgCamItemList().get(0).getgVehNuevo().setdPNet(new BigDecimal("1E+2000000000"));
        org.javabeanstack.sifen.core.SifenConfig sinValidar = FixturesSifen.configuracion();
        String xml = de.generarXml(FixturesSifen.contexto(sinValidar), sinValidar);
        Assertions.assertEquals("1E+2000000000", XmlCanonico.texto(xml, "dPNet"));
    }

    /** {@code XmlOut.value}: un {@code BigDecimal} con exponente sale sin él, también negativo. */
    @Test
    public void valueEscribeUnBigDecimalSinExponente() throws Exception {
        String[][] casos = {{"1E+3", "1000"}, {"2E+1", "20"}, {"-1E+3", "-1000"}, {"1E-8", "0.00000001"},
            {"0.00000001", "0.00000001"}, {"1.5E-7", "0.00000015"}, {"0E+3", "0"}, {"0.00000000", "0.00000000"},
            {"0.0000000", "0.0000000"}};
        for (String[] c : casos) {
            Assertions.assertEquals(c[1], escrito(new BigDecimal(c[0])), "con " + c[0]);
        }
    }

    /**
     * Lo que no cambia: con escala de 0 a 6 el texto es el de {@code toString()} (por eso ningún golden se mueve), y el
     * nulo y los demás tipos siguen saliendo con {@code String.valueOf}.
     */
    @Test
    public void valueNoCambiaLoQueYaSeEscribiaBien() throws Exception {
        String[] iguales = {"0", "47789", "1000", "-5", "0.1", "0.100", "1234.56", "0.000001", "7300.25", "99999999999999.99999999"};
        for (String v : iguales) {
            BigDecimal n = new BigDecimal(v);
            Assertions.assertEquals(n.toString(), escrito(n), "con " + v);
        }
        Assertions.assertEquals("null", escrito(null), "el nulo sigue como el texto «null» (E3-03 lo trata aparte)");
        Assertions.assertEquals("5", escrito(5));
        Assertions.assertEquals("7", escrito((short) 7));
        Assertions.assertEquals("1.0E-8", escrito(1.0E-8), "un double no es BigDecimal: sigue con String.valueOf");
        Assertions.assertEquals("PYG", escrito("PYG"));
    }

    private static String escrito(Object valor) throws Exception {
        SOAPElement e = SoapHelper.createSoapMessage().getSOAPBody().addChildElement("x");
        new XmlOut().value(e, valor);
        return e.getTextContent();
    }
}
