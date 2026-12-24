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
package org.javabeanstack.sifen.api;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Optional;
import java.util.regex.Pattern;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TTipEmi;
import org.javabeanstack.sifen.core.types.TiTipCont;
import org.javabeanstack.sifen.core.validation.support.ValueChecks;

/**
 * Partes de un CDC (código de control): lo que se sabe de un documento electrónico sin tener su XML.
 *
 * <p>Se obtiene con {@link #parse(String)}, que solo lee el texto: no consulta a SIFEN y no dice si el documento
 * existe o está aprobado. El CDC <b>no trae</b> el timbrado, los importes, la hora de emisión ni el receptor.</p>
 *
 * <p>Los 44 dígitos, en orden: tipo de documento (2), RUC del emisor (8) y su dígito verificador (1),
 * establecimiento (3), punto de expedición (3), número (7), tipo de contribuyente (1), fecha de emisión (8,
 * {@code aaaammdd}), tipo de emisión (1), código de seguridad (9) y dígito verificador del CDC (1).</p>
 *
 * <p>Inmutable y serializable; ningún dato es {@code null}.</p>
 */
public final class CdcParts implements Serializable {
    private static final long serialVersionUID = 1L;
    /** Espacios, guiones y signos invisibles de cualquier alfabeto, y el signo menos. */
    private static final Pattern SEPARATORS = Pattern.compile("[\\s\\p{Z}\\p{Pd}\\p{Cf}\\u2212]");

    private final String cdc;
    private final TTiDE documentType;
    private final String issuerRuc;
    private final TiTipCont taxpayerType;
    private final LocalDate issueDate;
    private final TTipEmi emissionType;

    private CdcParts(String cdc, TTiDE documentType, String issuerRuc, TiTipCont taxpayerType, LocalDate issueDate,
            TTipEmi emissionType) {
        this.cdc = cdc;
        this.documentType = documentType;
        this.issuerRuc = issuerRuc;
        this.taxpayerType = taxpayerType;
        this.issueDate = issueDate;
        this.emissionType = emissionType;
    }

    /**
     * Separa las partes de un CDC. No lanza: un CDC mal formado da un resultado vacío.
     *
     * <p>Es mal formado si no tiene 44 dígitos, si su dígito verificador no corresponde
     * ({@link ValueChecks#validCdc(String)}), si el RUC son todos ceros, si la fecha no existe en el calendario o si
     * el tipo de documento, de contribuyente o de emisión no es uno del MT. Los espacios y los guiones no se quitan:
     * también lo hacen mal formado; para eso está {@link #clean(String)}.</p>
     *
     * @param cdc código de control; puede ser {@code null}.
     * @return las partes, o vacío si el CDC es nulo o está mal formado.
     */
    public static Optional<CdcParts> parse(String cdc) {
        if (!ValueChecks.validCdc(cdc)) {
            return Optional.empty();
        }
        TTiDE documentType = TTiDE.getByVal(Short.parseShort(cdc.substring(0, 2)));
        String issuerRuc = cdc.substring(2, 10).replaceFirst("^0+", "");
        TiTipCont taxpayerType = TiTipCont.getByVal(Short.parseShort(cdc.substring(24, 25)));
        LocalDate issueDate = date(cdc.substring(25, 33));
        TTipEmi emissionType = TTipEmi.getByVal(Short.parseShort(cdc.substring(33, 34)));
        if (documentType == null || issuerRuc.isEmpty() || taxpayerType == null || issueDate == null
                || emissionType == null) {
            return Optional.empty();
        }
        return Optional.of(new CdcParts(cdc, documentType, issuerRuc, taxpayerType, issueDate, emissionType));
    }

    /**
     * Quita de un CDC copiado o tecleado lo que solo lo separa en grupos: espacios (también el espacio duro de los
     * PDF), saltos de línea, guiones y signos invisibles. Todo lo demás queda, para que {@link #parse(String)} rechace
     * lo que no es un CDC.
     *
     * @param text texto del CDC; puede ser {@code null}.
     * @return el texto sin separadores; vacío si era {@code null}.
     */
    public static String clean(String text) {
        return text == null ? "" : SEPARATORS.matcher(text).replaceAll("");
    }

    /** Fecha {@code aaaammdd}, o nulo si no existe en el calendario ({@code BASIC_ISO_DATE} no corrige un 30 de febrero). */
    private static LocalDate date(String text) {
        try {
            return LocalDate.parse(text, DateTimeFormatter.BASIC_ISO_DATE);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /**
     * Devuelve el CDC completo.
     *
     * @return los 44 dígitos.
     */
    public String getCdc() {
        return cdc;
    }

    /**
     * Devuelve el tipo de documento ({@code iTiDE}).
     *
     * @return el tipo de documento.
     */
    public TTiDE getDocumentType() {
        return documentType;
    }

    /**
     * Devuelve el RUC del emisor ({@code dRucEm}) como se escribe: sin el dígito verificador y sin los ceros con que
     * el CDC lo completa a ocho dígitos.
     *
     * @return el RUC del emisor.
     */
    public String getIssuerRuc() {
        return issuerRuc;
    }

    /**
     * Devuelve el dígito verificador del RUC del emisor ({@code dDVEmi}), tal como está en el CDC.
     *
     * @return un dígito.
     */
    public String getIssuerDv() {
        return cdc.substring(10, 11);
    }

    /**
     * Devuelve el establecimiento ({@code dEst}).
     *
     * @return tres dígitos.
     */
    public String getEstablishment() {
        return cdc.substring(11, 14);
    }

    /**
     * Devuelve el punto de expedición ({@code dPunExp}).
     *
     * @return tres dígitos.
     */
    public String getIssuePoint() {
        return cdc.substring(14, 17);
    }

    /**
     * Devuelve el número del documento ({@code dNumDoc}).
     *
     * @return siete dígitos, con sus ceros a la izquierda.
     */
    public String getNumber() {
        return cdc.substring(17, 24);
    }

    /**
     * Devuelve el tipo de contribuyente del emisor ({@code iTipCont}).
     *
     * @return el tipo de contribuyente.
     */
    public TiTipCont getTaxpayerType() {
        return taxpayerType;
    }

    /**
     * Devuelve el día de emisión ({@code dFeEmiDE}). El CDC no trae la hora.
     *
     * @return la fecha de emisión.
     */
    public LocalDate getIssueDate() {
        return issueDate;
    }

    /**
     * Devuelve el tipo de emisión ({@code iTipEmi}).
     *
     * @return el tipo de emisión.
     */
    public TTipEmi getEmissionType() {
        return emissionType;
    }

    /**
     * Devuelve el código de seguridad ({@code dCodSeg}).
     *
     * @return nueve dígitos.
     */
    public String getSecurityCode() {
        return cdc.substring(34, 43);
    }

    /** Sin el CDC ni el emisor, para que se pueda escribir en un registro. */
    @Override
    public String toString() {
        return "CdcParts[documentType=" + documentType.name() + "]";
    }
}
