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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TdDatGralOpe;
import org.javabeanstack.sifen.core.fields.request.de.TgCamIVA;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgEmis;
import org.javabeanstack.sifen.core.fields.request.de.TgOpeDE;
import org.javabeanstack.sifen.core.fields.request.de.TgTimb;
import org.javabeanstack.sifen.core.fields.request.de.TgValorItem;
import org.javabeanstack.sifen.core.fields.request.de.TgValorRestaItem;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TdCondTiCam;
import org.javabeanstack.sifen.core.types.TiAfecIVA;
import org.javabeanstack.sifen.core.validation.support.DEData;
import org.javabeanstack.sifen.internal.util.SifenUtil;

/**
 * Oráculo de los tests de {@code internal.calc} (plan JBSSIF, Fase 7, §7.2.2): el código de <b>antes</b> del paso,
 * copiado del lado {@code -} de {@code fase7/s7_2_2/src_main_s7_2_2.patch} (base {@code 0a448ab3}).
 *
 * <p>Hace falta porque {@code RedondeoUtil}, {@code SifenUtil.generateDv}, {@code bytesToHex}, {@code sha256Hex} y
 * {@code buildUrlParams} ahora delegan en {@code calc}: compararlos contra {@code calc} no prueba nada sobre el código
 * anterior. Cada cuerpo es el de origen, con el mismo orden de operaciones y el mismo trato de los nulos; donde el
 * original asignaba a un campo ({@code this.dTotOpeItem = …}) acá se devuelve el valor. No se corrige nada: si el
 * original lanzaba, la copia lanza.</p>
 *
 * <p>Las únicas utilidades de {@code src/main} que se usan son las que el parche no tocó: {@code SifenUtil.coalesce} y
 * {@code leftPad}, y los accesores de {@code DEData} ({@code iTiDE}, {@code items}, {@code inGuaranies},
 * {@code dCondTiCam}, {@code gOpeCom}).</p>
 */
public final class PreviousCode {

    private PreviousCode() {
    }

    // ------------------------------------------------------------------ RedondeoUtil (antes)

    /** {@code RedondeoUtil.redondeoOficialSET} antes de §7.2.2. */
    public static BigDecimal redondeoOficialSET(CMondT cMondT, BigDecimal valor) {

        if (cMondT == CMondT.PYG) {
            return redondeoOficialGuaranies(valor);
        } else {
            return redondeoOficialOtrasMonedas(valor);
        }
    }

    /** {@code RedondeoUtil.redondeoOficialGuaranies} antes de §7.2.2. */
    public static BigDecimal redondeoOficialGuaranies(BigDecimal valor) {
        return valor.remainder(BigDecimal.valueOf(50));
    }

    /** {@code RedondeoUtil.redondeoOficialOtrasMonedas} antes de §7.2.2. */
    public static BigDecimal redondeoOficialOtrasMonedas(BigDecimal value) {
        BigDecimal fiftyCents = new BigDecimal("0.5");
        BigDecimal dividedValue = value.divide(fiftyCents, 0, RoundingMode.HALF_UP);
        BigDecimal roundedValue = dividedValue.multiply(fiftyCents);
        return roundedValue.subtract(value).negate().setScale(2, RoundingMode.HALF_UP);
    }

    // ------------------------------------------------------------------ SifenUtil (antes)

    /** {@code SifenUtil.bytesToHex} antes de §7.2.2. */
    public static String bytesToHex(byte[] bytes) {
        char[] HEX_ARRAY = "0123456789abcdef".toCharArray();
        char[] hexChars = new char[bytes.length * 2];
        for (int j = 0; j < bytes.length; j++) {
            int v = bytes[j] & 0xFF;
            hexChars[j * 2] = HEX_ARRAY[v >>> 4];
            hexChars[j * 2 + 1] = HEX_ARRAY[v & 0x0F];
        }
        return new String(hexChars);
    }

    /** {@code SifenUtil.sha256Hex} antes de §7.2.2. */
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

    /** {@code SifenUtil.generateDv} antes de §7.2.2. */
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

    /** {@code SifenUtil.buildUrlParams} antes de §7.2.2. */
    public static String buildUrlParams(HashMap<String, String> params) {
        if (params.isEmpty()) return "";

        StringBuilder paramsString = new StringBuilder();
        for (Map.Entry<String, String> param : params.entrySet()) {
            paramsString.append(param.getKey()).append("=").append(param.getValue()).append("&");
        }
        return paramsString.substring(0, paramsString.length() - 1);
    }

    // ------------------------------------------------------------------ DocumentoElectronico (antes)

    /** {@code DocumentoElectronico.faltantesDelCDC} antes de §7.2.2, sobre un DE cualquiera. */
    public static List<String> faltantesDelCDC(DocumentoElectronico de) {
        java.util.List<String> f = new java.util.ArrayList<>();
        TgTimb t = de.getgTimb();
        TdDatGralOpe g = de.getgDatGralOpe();
        TgEmis em = g == null ? null : g.getgEmis();
        TgOpeDE o = de.getgOpeDE();
        if (t == null || t.getiTiDE() == null) f.add("iTiDE (tipo de documento)");
        if (em == null || em.getdRucEm() == null) f.add("dRucEm (RUC del emisor)");
        if (em == null || em.getdDVEmi() == null) f.add("dDVEmi (DV del emisor)");
        if (t == null || t.getdEst() == null) f.add("dEst (establecimiento)");
        if (t == null || t.getdPunExp() == null) f.add("dPunExp (punto de expedición)");
        if (t == null || t.getdNumDoc() == null) f.add("dNumDoc (número del documento)");
        if (em == null || em.getiTipCont() == null) f.add("iTipCont (tipo de contribuyente)");
        if (g == null || g.getdFeEmiDE() == null) f.add("dFeEmiDE (fecha de emisión)");
        if (o == null || o.getiTipEmi() == null) f.add("iTipEmi (tipo de emisión)");
        if (o == null || o.getdCodSeg() == null) f.add("dCodSeg (código de seguridad)");
        return f;
    }

    /** El CDC sin el dígito verificador, como lo armaba {@code calcularCDC} antes de §7.2.2 (sin los faltantes). */
    public static String cdcSinDv(DocumentoElectronico de) {
        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd");
        return SifenUtil.leftPad(String.valueOf(de.getgTimb().getiTiDE().getVal()), '0', 2) +
                SifenUtil.leftPad(de.getgDatGralOpe().getgEmis().getdRucEm(), '0', 8) +
                de.getgDatGralOpe().getgEmis().getdDVEmi() +
                de.getgTimb().getdEst() +
                de.getgTimb().getdPunExp() +
                de.getgTimb().getdNumDoc() +
                de.getgDatGralOpe().getgEmis().getiTipCont().getVal() +
                de.getgDatGralOpe().getdFeEmiDE().format(formatter) +
                de.getgOpeDE().getiTipEmi().getVal() +
                de.getgOpeDE().getdCodSeg();
    }

    /**
     * {@code DocumentoElectronico.generateQRLink} antes de §7.2.2, con el {@code DigestValue} de la referencia ya
     * extraído (antes salía de {@code signedInfo.getReferences().get(0)}) y los tres valores de la configuración como
     * parámetros. El resto, tal cual, con las utilidades de antes.
     */
    public static String generateQRLink(DocumentoElectronico de, byte[] referenceDigest, String cscId, String csc, String qrQueryUrl) {
        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
        java.util.LinkedHashMap<String, String> queryParams = new java.util.LinkedHashMap<>();

        queryParams.put("nVersion", org.javabeanstack.sifen.internal.Constants.SIFEN_CURRENT_VERSION);
        queryParams.put("Id", de.getId());
        queryParams.put("dFeEmiDE", bytesToHex(de.getgDatGralOpe().getdFeEmiDE().format(formatter).getBytes(StandardCharsets.UTF_8)));

        if (de.getgDatGralOpe().getgDatRec().getiNatRec().getVal() == 1) {
            queryParams.put("dRucRec", de.getgDatGralOpe().getgDatRec().getdRucRec());
        } else if (de.getgDatGralOpe().getgDatRec().getdNumIDRec() != null) {
            queryParams.put("dNumIDRec", de.getgDatGralOpe().getgDatRec().getdNumIDRec());
        } else {
            queryParams.put("dNumIDRec", "0");
        }

        if (de.getgTimb().getiTiDE().getVal() != 7) {
            queryParams.put("dTotGralOpe", String.valueOf(de.getgTotSub().getdTotGralOpe()));
            queryParams.put("dTotIVA",
                    de.getgDatGralOpe().getgOpeCom().getiTImp().getVal() == 1 || de.getgDatGralOpe().getgOpeCom().getiTImp().getVal() == 5
                            ? String.valueOf(de.getgTotSub().getdTotIVA())
                            : "0"
            );
        } else {
            queryParams.put("dTotGralOpe", "0");
            queryParams.put("dTotIVA", "0");
        }

        queryParams.put("cItems", String.valueOf(de.getgDtipDE().getgCamItemList().size()));

        byte[] digestValue = java.util.Base64.getEncoder().encode(referenceDigest);
        queryParams.put("DigestValue", bytesToHex(digestValue));
        queryParams.put("IdCSC", cscId);

        String urlParamsString = buildUrlParams(queryParams);
        String hashedParams = sha256Hex(urlParamsString + csc);

        return qrQueryUrl + urlParamsString + "&cHashQR=" + hashedParams;
    }

    // ------------------------------------------------------------------ TgValorItem / TgValorRestaItem (antes)

    /**
     * Los importes que {@code TgValorItem.setupSOAPElements} y {@code TgValorRestaItem.setupSOAPElements} dejaban en el
     * modelo antes de §7.2.2, en el orden de origen. Lo que el original no asignaba vale lo que tiene el modelo.
     */
    public static ItemAmounts item(TgCamItem item, TTiDE iTiDE, TdCondTiCam dCondTiCam, TTImp iTImp, CMondT cMoneOpe) {
        TgValorItem v = item.getgValorItem();
        BigDecimal dCantProSer = item.getdCantProSer();
        // TgValorItem
        BigDecimal dTotBruOpeItem = v.getdPUniProSer().multiply(dCantProSer);
        // am2811
        int scaleBru = cMoneOpe.name().equals("PYG") ? 0 : 2;
        dTotBruOpeItem = dTotBruOpeItem.setScale(scaleBru, RoundingMode.HALF_UP);
        // TgValorRestaItem
        TgValorRestaItem r = v.getgValorRestaItem();
        BigDecimal dPUniProSer = v.getdPUniProSer();
        BigDecimal dPorcDesIt = r.getdPorcDesIt();
        if (r.getdDescItem() != null) {
            dPorcDesIt = dPUniProSer.signum() == 0 ? BigDecimal.ZERO.setScale(2)
                    : r.getdDescItem().multiply(BigDecimal.valueOf(100)).divide(dPUniProSer, 2, RoundingMode.HALF_UP);
        }
        BigDecimal dTotOpeItem = r.getdTotOpeItem();
        if (iTiDE.getVal() == 4) {
            dTotOpeItem = dPUniProSer.multiply(dCantProSer);
        } else if (iTImp != null && (iTImp.getVal() == 1 || iTImp.getVal() == 3 || iTImp.getVal() == 4 || iTImp.getVal() == 5)) {
            dTotOpeItem = (dPUniProSer.subtract(SifenUtil.coalesce(r.getdDescItem(), BigDecimal.ZERO))
                    .subtract(SifenUtil.coalesce(r.getdDescGloItem(), BigDecimal.ZERO))
                    .subtract(SifenUtil.coalesce(r.getdAntPreUniIt(), BigDecimal.ZERO))
                    .subtract(SifenUtil.coalesce(r.getdAntGloPreUniIt(), BigDecimal.ZERO)))
                    .multiply(dCantProSer);
        }
        // Acá el original escribía dTotOpeItem.setScale(2) en el XML (NPE si quedó nulo); es escritura, no cálculo:
        // la conserva writeTotOpeItem, aparte
        BigDecimal dTotOpeGs = r.getdTotOpeGs();
        if (dCondTiCam != null && dCondTiCam.getVal() == 2) {
            dTotOpeGs = dTotOpeItem.multiply(v.getdTiCamIt());
        }
        return new ItemAmounts(dTotBruOpeItem, dPorcDesIt, dTotOpeItem, dTotOpeGs);
    }

    /** La escritura de {@code dTotOpeItem} de {@code TgValorRestaItem} antes de §7.2.2 (am 22_11). */
    public static String writeTotOpeItem(BigDecimal dTotOpeItem, CMondT cMoneOpe) {
        int scale = cMoneOpe.name().equals("PYG") ? 2 : 2;
        return String.valueOf(dTotOpeItem.setScale(scale, RoundingMode.HALF_UP));
    }

    // ------------------------------------------------------------------ TgCamIVA (antes)

    /** El IVA que {@code TgCamIVA.setupSOAPElements} dejaba en el modelo antes de §7.2.2. */
    public static VatAmounts vat(TiAfecIVA iAfecIVA, BigDecimal dPropIVA, BigDecimal dTasaIVA, BigDecimal dTotOpeItem) {
        BigDecimal dBasGravIVA;
        BigDecimal dLiqIVAItem;
        BigDecimal dBasExe;
        // D38 (a), I3-41: 2 decimales también en PYG (M3-41: era «PYG ? 2 : 2»)
        int scale = 2;
        dTotOpeItem = dTotOpeItem.setScale(scale, RoundingMode.HALF_UP);

        BigDecimal hundred = BigDecimal.valueOf(100);
        BigDecimal propIVA = dPropIVA.divide(hundred, 3, RoundingMode.HALF_UP);
        BigDecimal factor = dTasaIVA.divide(hundred, 3, RoundingMode.HALF_UP).multiply(propIVA).add(BigDecimal.ONE);
        BigDecimal base = BigDecimal.ZERO;
        if (iAfecIVA.getVal() == 1 || iAfecIVA.getVal() == 4) {
            base = dTotOpeItem.divide(factor, scale, RoundingMode.HALF_UP);
            if (base.compareTo(BigDecimal.ZERO) == 0) {
                dBasGravIVA = BigDecimal.ZERO;
                dLiqIVAItem = BigDecimal.ZERO;
            } else {
                dLiqIVAItem = dTotOpeItem.subtract(base).setScale(scale, RoundingMode.HALF_UP);
                dBasGravIVA = base.multiply(propIVA).setScale(scale, RoundingMode.HALF_UP);
            }
        } else {
            dBasGravIVA = BigDecimal.ZERO;
            dLiqIVAItem = BigDecimal.ZERO;
        }

        if (iAfecIVA.getVal() == 4) {
            // E737 = [100 * EA008 * (100 – E733)] / [10000 + (E734 * E733)]
            dBasExe = (dTotOpeItem.multiply(hundred.subtract(dPropIVA)).multiply(hundred)).divide((dTasaIVA.multiply(dPropIVA)).add(BigDecimal.valueOf(10000)), scale, RoundingMode.HALF_UP);
        } else {
            dBasExe = BigDecimal.valueOf(0);
        }
        return new VatAmounts(dBasGravIVA, dLiqIVAItem, dBasExe);
    }

    // ------------------------------------------------------------------ TgTotSub (antes)

    /**
     * Los 24 totales que {@code TgTotSub.setupSOAPElements} dejaba en el modelo antes de §7.2.2, leyendo los ítems del
     * modelo con sus getters, como el original. {@code dComi} es el valor después de {@code resetValues()} (el nulo ya
     * pasó a 0).
     */
    public static DETotals totals(TTiDE iTiDE, TTImp iTImp, CMondT cMoneOpe, TdCondTiCam dCondTiCam, BigDecimal dTiCam,
                                  Boolean redondeo, BigDecimal dComi, List<TgCamItem> items) {
        BigDecimal dSubExe = BigDecimal.ZERO;
        BigDecimal dSubExo = BigDecimal.ZERO;
        BigDecimal dSub5 = BigDecimal.ZERO;
        BigDecimal dSub10 = BigDecimal.ZERO;
        BigDecimal dTotOpe = BigDecimal.ZERO;
        BigDecimal dTotDesc = BigDecimal.ZERO;
        BigDecimal dTotDescGlotem = BigDecimal.ZERO;
        BigDecimal dTotAntItem = BigDecimal.ZERO;
        BigDecimal dTotAnt = BigDecimal.ZERO;
        BigDecimal dPorcDescTotal = BigDecimal.ZERO;
        BigDecimal dDescTotal;
        BigDecimal dAnticipo;
        BigDecimal dRedon;
        BigDecimal dTotGralOpe;
        BigDecimal dIVA5 = BigDecimal.ZERO;
        BigDecimal dIVA10 = BigDecimal.ZERO;
        BigDecimal dLiqTotIVA5 = BigDecimal.ZERO;
        BigDecimal dLiqTotIVA10 = BigDecimal.ZERO;
        BigDecimal dIVAComi = BigDecimal.ZERO;
        BigDecimal dTotIVA;
        BigDecimal dBaseGrav5 = BigDecimal.ZERO;
        BigDecimal dBaseGrav10 = BigDecimal.ZERO;
        BigDecimal dTBasGraIVA;
        BigDecimal dTotalGs = BigDecimal.ZERO;

        int scale = 2;

        // CALCULOS
        for (TgCamItem gCamItem : items) {
            TgCamIVA gCamIVA = gCamItem.getgCamIVA();
            BigDecimal dTotOpeItem = gCamItem.getgValorItem().getgValorRestaItem().getdTotOpeItem();

            dTotOpeItem = dTotOpeItem.setScale(scale, RoundingMode.HALF_UP);
            if (gCamIVA != null) {
                BigDecimal dLiqIVAItem = gCamIVA.getdLiqIVAItem();
                BigDecimal dBasExe = gCamIVA.getdBasExe();
                BigDecimal dBasGravIVA = gCamIVA.getdBasGravIVA();

                if (gCamIVA.getiAfecIVA().getVal() == 1 || gCamIVA.getiAfecIVA().getVal() == 4) {
                    // §4.5 (E0-17): por valor; con equals, una tasa 10.00 no sumaba a ningún subtotal
                    if (gCamIVA.getdTasaIVA().compareTo(BigDecimal.valueOf(10)) == 0) {
                        dSubExe = dSubExe.add(dBasExe).setScale(scale);
                        dSub10 = dSub10.add(dTotOpeItem.subtract(dBasExe)).setScale(scale);
                        dIVA10 = dIVA10.add(dLiqIVAItem);
                        dBaseGrav10 = dBaseGrav10.add(dBasGravIVA);
                        dLiqTotIVA10 = BigDecimal.ZERO;
                    } else if (gCamIVA.getdTasaIVA().compareTo(BigDecimal.valueOf(5)) == 0) {
                        dSubExe = dSubExe.add(dBasExe).setScale(scale);
                        dSub5 = dSub5.add(dTotOpeItem.subtract(dBasExe)).setScale(scale);
                        dIVA5 = dIVA5.add(dLiqIVAItem);
                        dBaseGrav5 = dBaseGrav5.add(dBasGravIVA);
                        dLiqTotIVA5 = BigDecimal.ZERO;
                    }
                } else if (gCamIVA.getiAfecIVA().getVal() == 2) {
                    dSubExo = dSubExo.add(dTotOpeItem);
                } else if (gCamIVA.getiAfecIVA().getVal() == 3) {
                    dSubExe = dSubExe.add(dTotOpeItem);
                }
            }

            if (iTiDE.getVal() == 4)
                dTotOpe = dTotOpe.add(dTotOpeItem);

            dTotDesc = dTotDesc.add(SifenUtil.coalesce(gCamItem.getgValorItem().getgValorRestaItem().getdDescItem().multiply(gCamItem.getdCantProSer()), BigDecimal.ZERO));
            dTotDescGlotem = dTotDescGlotem.add(SifenUtil.coalesce(gCamItem.getgValorItem().getgValorRestaItem().getdDescGloItem().multiply(gCamItem.getdCantProSer()), BigDecimal.ZERO));
            dTotAntItem = dTotAntItem.add(porCantidad(gCamItem.getgValorItem().getgValorRestaItem().getdAntPreUniIt(), gCamItem.getdCantProSer()));
            dTotAnt = dTotAnt.add(porCantidad(gCamItem.getgValorItem().getgValorRestaItem().getdAntGloPreUniIt(), gCamItem.getdCantProSer()));

            if (!cMoneOpe.name().equals("PYG") && dCondTiCam.getVal() == 2)
                dTotalGs = dTotalGs.add(gCamItem.getgValorItem().getgValorRestaItem().getdTotOpeGs());
        }

        if (iTiDE.getVal() != 4 && (iTImp.getVal() == 1 || iTImp.getVal() == 3 || iTImp.getVal() == 4 || iTImp.getVal() == 5)) {
            dTotOpe = dSub10.add(dSub5).add(dSubExo).add(dSubExe);
            dTotOpe = dTotOpe.setScale(cMoneOpe == CMondT.PYG ? 0 : 2, RoundingMode.HALF_UP);
        }
        dDescTotal = dTotDesc.add(dTotDescGlotem);
        if (dTotDescGlotem.compareTo(BigDecimal.ZERO) != 0) {
            dPorcDescTotal = dTotDescGlotem.multiply(BigDecimal.valueOf(100)).divide(dTotOpe.add(dDescTotal), 8, RoundingMode.HALF_UP);
        }
        dAnticipo = dTotAntItem.add(dTotAnt);

        // §4.2: null vale como el valor por omisión (con redondeo); la línea base daba NPE
        if (!Boolean.FALSE.equals(redondeo)) {
            dRedon = redondeoOficialSET(cMoneOpe, dTotOpe);
        } else {
            dRedon = BigDecimal.ZERO;
        }
        BigDecimal comision = iTiDE.getVal() == 4 ? BigDecimal.ZERO : SifenUtil.coalesce(dComi, BigDecimal.ZERO);
        dTotGralOpe = dTotOpe.subtract(dRedon).add(comision);
        dRedon = dRedon.abs();

        if (dComi != null) {
            dIVAComi = comision.divide(BigDecimal.valueOf(11), scale, RoundingMode.HALF_UP);
        }

        dTotIVA = dIVA5.add(dIVA10).subtract(dLiqTotIVA5).subtract(dLiqTotIVA10).add(dIVAComi);
        dTBasGraIVA = dBaseGrav5.add(dBaseGrav10);

        if (!cMoneOpe.name().equals("PYG") && dCondTiCam.getVal() == 1)
            dTotalGs = dTotGralOpe.multiply(dTiCam);

        return new DETotals(dSubExe, dSubExo, dSub5, dSub10, dTotOpe, dTotDesc, dTotDescGlotem, dTotAntItem,
                dTotAnt, dPorcDescTotal, dDescTotal, dAnticipo, dRedon, dTotGralOpe, dIVA5, dIVA10, dLiqTotIVA5,
                dLiqTotIVA10, dIVAComi, dTotIVA, dBaseGrav5, dBaseGrav10, dTBasGraIVA, dTotalGs);
    }

    /** E3-25: anticipo unitario × cantidad; nulo o cero, cero sin escala (antes, privado de {@code TgTotSub}). */
    private static BigDecimal porCantidad(BigDecimal anticipo, BigDecimal cantidad) {
        if (anticipo == null || anticipo.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return anticipo.multiply(cantidad);
    }

    // ------------------------------------------------------------------ DEData (antes)

    private static BigDecimal cero(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    /** {@code DEData.itemTotal} antes de §7.2.2. */
    public static BigDecimal itemTotal(DocumentoElectronico de, TgCamItem item) {
        if (item == null || item.getgValorItem() == null) {
            return null;
        }
        TgValorItem v = item.getgValorItem();
        if (v.getdPUniProSer() == null || item.getdCantProSer() == null) {
            return null;
        }
        BigDecimal precio = v.getdPUniProSer();
        TgValorRestaItem r = v.getgValorRestaItem();
        if (DEData.iTiDE(de) != 4 && r != null) {
            precio = precio.subtract(cero(r.getdDescItem())).subtract(cero(r.getdDescGloItem()))
                    .subtract(cero(r.getdAntPreUniIt())).subtract(cero(r.getdAntGloPreUniIt()));
        }
        return precio.multiply(item.getdCantProSer());
    }

    /** {@code DEData.operationTotal} antes de §7.2.2. */
    public static BigDecimal operationTotal(DocumentoElectronico de) {
        BigDecimal total = BigDecimal.ZERO;
        for (TgCamItem item : DEData.items(de)) {
            BigDecimal t = itemTotal(de, item);
            if (t == null) {
                return null;
            }
            total = total.add(t);
        }
        // E12-01: como TgTotSub, la autofactura no suma la comisión (F001: con C002 = 4 no se informa F025)
        if (de.getgTotSub() != null && DEData.iTiDE(de) != 4) {
            total = total.add(cero(de.getgTotSub().getdComi()));
        }
        return total;
    }

    /** {@code DEData.totalInGuaranies} antes de §7.2.2. */
    public static BigDecimal totalInGuaranies(DocumentoElectronico de) {
        if (DEData.inGuaranies(de)) {
            return operationTotal(de);
        }
        if (DEData.dCondTiCam(de) == 1) {
            BigDecimal total = operationTotal(de);
            BigDecimal cambio = DEData.gOpeCom(de).getdTiCam();
            return total == null || cambio == null ? null : total.multiply(cambio);
        }
        if (DEData.dCondTiCam(de) == 2) {
            BigDecimal total = BigDecimal.ZERO;
            for (TgCamItem item : DEData.items(de)) {
                BigDecimal t = itemTotal(de, item);
                if (t == null || item.getgValorItem().getdTiCamIt() == null) {
                    return null;
                }
                total = total.add(t.multiply(item.getgValorItem().getdTiCamIt()));
            }
            return total;
        }
        return null;
    }

    // ------------------------------------------------------------------ resultado comparable

    /**
     * Resultado de una llamada, comparable con {@code equals}: el valor (los {@code BigDecimal} se comparan con
     * {@code equals}, que mira la escala) o el tipo de la excepción. Nunca el mensaje.
     *
     * @param value valor, si terminó bien.
     * @param error tipo de la excepción, si lanzó.
     */
    public record Outcome(Object value, Class<? extends Throwable> error) {

        public static Outcome of(Supplier<?> s) {
            try {
                return new Outcome(s.get(), null);
            } catch (RuntimeException e) {
                return new Outcome(null, e.getClass());
            }
        }

        public boolean ok() {
            return error == null;
        }

        @Override
        public String toString() {
            return error == null ? "OK " + value : "ERROR " + error.getSimpleName();
        }
    }

    /**
     * El resultado de {@code f} en cada ítem del DE ({@code DEData.items}), para comparar lo de un DE de una vez: la
     * lista de resultados (que puede tener un {@code null} por ítem nulo), o el error si recorrer la lista lanza.
     */
    public static Outcome perItemOrError(DocumentoElectronico de,
                                         java.util.function.BiFunction<DocumentoElectronico, TgCamItem, BigDecimal> f) {
        return Outcome.of(() -> {
            List<Outcome> out = new ArrayList<>();
            for (TgCamItem i : DEData.items(de)) {
                out.add(Outcome.of(() -> f.apply(de, i)));
            }
            return out;
        });
    }
}
