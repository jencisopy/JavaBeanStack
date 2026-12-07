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
package org.javabeanstack.sifen.internal.calc;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;

import static org.javabeanstack.sifen.internal.Constants.SIFEN_CURRENT_VERSION;

/**
 * Enlace del QR del DE ({@code dCarQR}; plan JBSSIF, §7.2.2): el cálculo que estaba en
 * {@code DocumentoElectronico.generateQRLink}, con el hexadecimal, el SHA-256 y los parámetros de la URL que
 * estaban en {@code SifenUtil} ({@code bytesToHex}, {@code sha256Hex}, {@code buildUrlParams}). Sin cambios.
 *
 * <p>No lee la configuración ni la firma (I7-20): el motor le pasa el {@code DigestValue} de la firma, el
 * identificador del CSC, el CSC y la URL de consulta.</p>
 */
public final class QrLinkCalculator {

    private QrLinkCalculator() {
    }

    /**
     * Texto de un total en el enlace, el mismo que lleva su elemento del XML (plan JBSSIF, I7-276): sin exponente
     * ({@code toPlainString()}, como {@code XmlOut.value} desde E7-10); {@code String.valueOf} daba {@code 0E-8} con un
     * total cero de 8 decimales. Un nulo sigue como el texto {@code "null"}, como antes.
     */
    private static String plano(java.math.BigDecimal total) {
        return total == null ? "null" : total.toPlainString();
    }

    /**
     * Arma el enlace del QR: los parámetros {@code nVersion}, {@code Id}, {@code dFeEmiDE} (en hexadecimal),
     * {@code dRucRec} o {@code dNumIDRec}, {@code dTotGralOpe}, {@code dTotIVA}, {@code cItems},
     * {@code DigestValue} (Base64 en hexadecimal) e {@code IdCSC}, en ese orden, y {@code cHashQR}, el SHA-256 de
     * los parámetros seguidos del CSC.
     *
     * @param de          documento electrónico con el CDC y los totales ya calculados; solo se lee.
     * @param digestValue {@code DigestValue} de la referencia de la firma, en bytes (sin Base64).
     * @param cscId       identificador del CSC ({@code IdCSC}).
     * @param csc         código de seguridad del contribuyente; no se escribe en el enlace.
     * @param qrQueryUrl  URL de consulta del QR, a la que se le agregan los parámetros.
     * @return el enlace.
     * @throws NullPointerException si falta un dato del DE que el enlace usa, como hoy.
     */
    public static String link(DocumentoElectronico de, byte[] digestValue, String cscId, String csc, String qrQueryUrl) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
        LinkedHashMap<String, String> queryParams = new LinkedHashMap<>();

        queryParams.put("nVersion", SIFEN_CURRENT_VERSION);
        queryParams.put("Id", de.getId());
        queryParams.put("dFeEmiDE", hex(de.getgDatGralOpe().getdFeEmiDE().format(formatter).getBytes(StandardCharsets.UTF_8)));

        if (de.getgDatGralOpe().getgDatRec().getiNatRec().getVal() == 1) {
            queryParams.put("dRucRec", de.getgDatGralOpe().getgDatRec().getdRucRec());
        } else if (de.getgDatGralOpe().getgDatRec().getdNumIDRec() != null) {
            queryParams.put("dNumIDRec", de.getgDatGralOpe().getgDatRec().getdNumIDRec());
        } else {
            queryParams.put("dNumIDRec", "0");
        }

        if (de.getgTimb().getiTiDE().getVal() != 7) {
            queryParams.put("dTotGralOpe", plano(de.getgTotSub().getdTotGralOpe()));
            queryParams.put("dTotIVA",
                    de.getgDatGralOpe().getgOpeCom().getiTImp().getVal() == 1 || de.getgDatGralOpe().getgOpeCom().getiTImp().getVal() == 5
                            ? plano(de.getgTotSub().getdTotIVA())
                            : "0"
            );
        } else {
            queryParams.put("dTotGralOpe", "0");
            queryParams.put("dTotIVA", "0");
        }

        queryParams.put("cItems", String.valueOf(de.getgDtipDE().getgCamItemList().size()));

        byte[] digestBase64 = Base64.getEncoder().encode(digestValue);
        queryParams.put("DigestValue", hex(digestBase64));
        queryParams.put("IdCSC", cscId);

        String urlParamsString = urlParams(queryParams);
        String hashedParams = sha256Hex(urlParamsString + csc);

        return qrQueryUrl + urlParamsString + "&cHashQR=" + hashedParams;
    }

    /**
     * Bytes en hexadecimal, en minúsculas.
     *
     * @param bytes los bytes.
     * @return el texto, dos caracteres por byte.
     */
    public static String hex(byte[] bytes) {
        char[] HEX_ARRAY = "0123456789abcdef".toCharArray();
        char[] hexChars = new char[bytes.length * 2];
        for (int j = 0; j < bytes.length; j++) {
            int v = bytes[j] & 0xFF;
            hexChars[j * 2] = HEX_ARRAY[v >>> 4];
            hexChars[j * 2 + 1] = HEX_ARRAY[v & 0x0F];
        }
        return new String(hexChars);
    }

    /**
     * SHA-256 de un texto (UTF-8) en hexadecimal, en minúsculas.
     *
     * @param input el texto.
     * @return el hash, o {@code null} si el JDK no tiene SHA-256 (como hoy, el enlace diría {@code cHashQR=null}).
     */
    public static String sha256Hex(String input) {
        try {
            MessageDigest md5 = MessageDigest.getInstance("SHA-256");
            byte[] digest = md5.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(Integer.toHexString((b & 0xFF) | 0x100), 1, 3);
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            return null;
        }
    }

    /**
     * Parámetros de una URL, {@code clave=valor} unidos por {@code &}, en el orden del mapa y sin codificar.
     *
     * @param params los parámetros.
     * @return el texto, o vacío sin parámetros.
     */
    public static String urlParams(Map<String, String> params) {
        if (params.isEmpty()) return "";

        StringBuilder paramsString = new StringBuilder();
        for (Map.Entry<String, String> param : params.entrySet()) {
            paramsString.append(param.getKey()).append("=").append(param.getValue()).append("&");
        }
        return paramsString.substring(0, paramsString.length() - 1);
    }
}
