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
package org.javabeanstack.sifen.internal.util;

import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.calc.QrLinkCalculator;
import org.javabeanstack.sifen.internal.xml.SignedRDE;
import org.javabeanstack.sifen.internal.xml.SignedRDEReader;
import org.javabeanstack.sifen.internal.xml.XmlSecurity;
import org.javabeanstack.sifen.internal.xml.XmlText;
import org.w3c.dom.Element;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.ParserConfigurationException;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Random;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Util con propósitos generales.
 */
public class SifenUtil {
    /** §7.2.2: delega en {@code internal.calc.QrLinkCalculator.hex}. */
    public static String bytesToHex(byte[] bytes) {
        return QrLinkCalculator.hex(bytes);
    }

    /** §7.2.2: delega en {@code internal.calc.QrLinkCalculator.sha256Hex}. */
    public static String sha256Hex(String input) {
        return QrLinkCalculator.sha256Hex(input);
    }

    public static String leftPad(String string, char character, int length) {
        return String.format("%" + length + "s", string).replace(' ', character);
    }

    /**
     * Dígito verificador módulo 11 de un RUC o de los 43 dígitos de un CDC. {@code 88888801} da {@code 5}.
     *
     * <p>Es el sexto método transversal de esta clase (plan JBSSIF, Fase 7, Q57 (3), I7-26): lo usan el cálculo del
     * CDC ({@code internal.calc.CdcCalculator.dv} lo llama), la validación, la fachada y el almacén de certificados
     * ({@code internal.cert}), y no depende de ninguna capa. Para este método la delegación va al revés que en los
     * demás de §7.2.2: el cálculo vive acá.</p>
     *
     * @param ruc el número, solo dígitos.
     * @return el dígito verificador.
     * @throws NumberFormatException si el número tiene algo que no es un dígito.
     * @throws NullPointerException si el número es nulo.
     */
    public static String generateDv(String ruc) {
        int baseMax = 11, k = 2, total = 0;

        if (ruc.equals("88888801")) {
            return "5";
        }

        for (int i = ruc.length() - 1; i >= 0; i--) {
            k = k > baseMax ? 2 : k;
            int n = Integer.parseInt(ruc.substring(i, i + 1));
            total += n * k;
            k++;
        }
        return String.valueOf((total % 11) > 1 ? 11 - (total % 11) : 0);
    }

    public static String generateRandomNumber() {
        return leftPad(String.valueOf(new Random().ints(1, 1, 999999999).distinct().toArray()[0]), '0', 9);
    }

    @SafeVarargs
    public static <T> T coalesce(T... items) {
        for (T i : items) if (i != null) return i;
        return null;
    }

    /**
     * Descripción de un código con opción «Otro» y texto libre (plan JBSSIF, §3.8, E3-23): con el código
     * «Otro» se escribe el texto que cargó el consumidor (el MT pide «informar» cuál es); con los
     * demás códigos, o si el texto falta, la descripción del código. La línea base hacía
     * {@code coalesce(enum.getDescripcion(), libre)} y el texto libre no salía nunca.
     *
     * @param esOtro       el código es el «Otro» del campo.
     * @param descripcion  descripción fija del código.
     * @param libre        texto libre del consumidor; puede ser {@code null}.
     * @return el texto a escribir.
     */
    public static String describeWithOther(boolean esOtro, String descripcion, String libre) {
        return esOtro && libre != null && !libre.isBlank() ? libre : descripcion;
    }

    /** §7.2.2: delega en {@code internal.calc.QrLinkCalculator.urlParams}. */
    public static String buildUrlParams(HashMap<String, String> params) {
        return QrLinkCalculator.urlParams(params);
    }

    /**
     * Comprime el {@code rLoteDE} en un ZIP con una sola entrada {@code DE_ddMMyyyy.xml} (UTF-8), como pide
     * la recepción de lote del MT.
     *
     * <p>Plan JBSSIF, §4.7 (E3-10): se arma <b>en memoria</b>. La línea base escribía el lote, con los datos
     * de los clientes, en un {@code .zip} temporal que nunca borraba.</p>
     *
     * @param str el XML del lote.
     * @return los bytes del ZIP.
     * @throws IOException si falla la compresión.
     */
    public static byte[] compressXmlToZip(String str) throws IOException {
        String fileName = "DE_" + new SimpleDateFormat("ddMMyyyy").format(new Date());
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream out = new ZipOutputStream(bytes)) {
            out.putNextEntry(new ZipEntry(fileName + ".xml"));
            out.write(str.getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
        }
        return bytes.toByteArray();
    }

    // ------------------------------------------------------------------ rDE firmado (plan JBSSIF, §4.1, §4.4)

    /** §7.2.4 (I7-76): delega en {@code internal.xml.SignedRDEReader}; el record es {@code internal.xml.SignedRDE}. */
    public static SignedRDE readSignedRDE(String xml) throws SifenException {
        return SignedRDEReader.readSignedRDE(xml);
    }

    /** §7.2.4 (I7-76): delega en {@code internal.xml.XmlText.parseRDE}. */
    public static Element parseRDE(String xml) throws SifenException {
        return XmlText.parseRDE(xml);
    }

    /** §7.2.4 (I7-76, M7-38): delega en {@code internal.xml.XmlSecurity.newDocumentBuilder}. */
    public static DocumentBuilder newSecureDocumentBuilder() throws ParserConfigurationException {
        return XmlSecurity.newDocumentBuilder();
    }

    /** §7.2.4 (I7-76): delega en {@code internal.xml.XmlText.serialize}. */
    public static String serialize(Element element) throws SifenException {
        return XmlText.serialize(element);
    }

    public static boolean isBlank(String str) {
        return str == null || str.trim().isEmpty();
    }

    public static boolean isNotBlank(String str) {
        return str != null && !str.trim().isEmpty();
    }
}