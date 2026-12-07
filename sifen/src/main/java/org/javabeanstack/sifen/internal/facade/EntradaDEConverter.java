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
package org.javabeanstack.sifen.internal.facade;

import java.util.ArrayList;
import java.util.List;
import org.javabeanstack.sifen.api.entrada.ActividadEconomica;
import org.javabeanstack.sifen.api.entrada.Credito;
import org.javabeanstack.sifen.api.entrada.Cuota;
import org.javabeanstack.sifen.api.entrada.DocumentoAsociado;
import org.javabeanstack.sifen.api.entrada.Emisor;
import org.javabeanstack.sifen.api.entrada.EntradaDE;
import org.javabeanstack.sifen.api.entrada.Item;
import org.javabeanstack.sifen.api.entrada.Pago;
import org.javabeanstack.sifen.api.entrada.PagoCheque;
import org.javabeanstack.sifen.api.entrada.PagoTarjeta;
import org.javabeanstack.sifen.api.entrada.Receptor;
import org.javabeanstack.sifen.api.entrada.Ubicacion;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TdDatGralOpe;
import org.javabeanstack.sifen.core.fields.request.de.TgActEco;
import org.javabeanstack.sifen.core.fields.request.de.TgCamCond;
import org.javabeanstack.sifen.core.fields.request.de.TgCamDEAsoc;
import org.javabeanstack.sifen.core.fields.request.de.TgCamFE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamIVA;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgCamNCDE;
import org.javabeanstack.sifen.core.fields.request.de.TgCuotas;
import org.javabeanstack.sifen.core.fields.request.de.TgDatRec;
import org.javabeanstack.sifen.core.fields.request.de.TgDtipDE;
import org.javabeanstack.sifen.core.fields.request.de.TgEmis;
import org.javabeanstack.sifen.core.fields.request.de.TgOpeCom;
import org.javabeanstack.sifen.core.fields.request.de.TgOpeDE;
import org.javabeanstack.sifen.core.fields.request.de.TgPaConEIni;
import org.javabeanstack.sifen.core.fields.request.de.TgPagCheq;
import org.javabeanstack.sifen.core.fields.request.de.TgPagCred;
import org.javabeanstack.sifen.core.fields.request.de.TgPagTarCD;
import org.javabeanstack.sifen.core.fields.request.de.TgTimb;
import org.javabeanstack.sifen.core.fields.request.de.TgTotSub;
import org.javabeanstack.sifen.core.fields.request.de.TgValorItem;
import org.javabeanstack.sifen.core.fields.request.de.TgValorRestaItem;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TdCondTiCam;
import org.javabeanstack.sifen.core.types.TiCondCred;
import org.javabeanstack.sifen.core.types.TiCondOpe;
import org.javabeanstack.sifen.core.types.TiNatRec;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipDocAso;

/**
 * Conversor de la entrada neutra al grafo {@code Tg*} (plan JBSENT, §3.1; diseño {@code Jbs_sifen_entrada_neutra.md},
 * «Conversor» y «Tabla campo por campo»): arma el mismo {@code DocumentoElectronico} que la aplicación armaría a mano.
 *
 * <p>Lee la entrada <b>solo por sus getters públicos</b> y copia cada valor que no es {@code null} a su setter
 * (S15): no calcula, no valida y no pone valores por omisión, que ya vienen en los getters (D9, D40). Un valor no
 * admitido tiene el getter en {@code null}, así que queda sin cargar (D26). Los números que cambian de tipo
 * ({@code Integer} a {@code short} o {@code int}) ya caben en el tipo de destino: el rango lo controla
 * {@code build()} (D27), y acá solo se cambia el tipo.</p>
 *
 * <p>Reglas de estructura (S1 a S15) para la factura y las notas de crédito y débito; la remisión, la autofactura y
 * el transporte son de la Fase 4 (§4.2). Un dato que no corresponde al tipo de documento se carga igual y lo informa
 * la validación (S13). Con {@code contadoEfectivo()} crea el pago en efectivo sin monto: el monto lo completa
 * {@code EntradaDECashPayment}, otro paso de este paquete.</p>
 *
 * <p>No lanza por contenido. Una falla interna no prevista la traduce {@code EntradaDEFacade} a
 * {@code JBS-INT-00} (D43).</p>
 */
final class EntradaDEConverter {

    private EntradaDEConverter() {
    }

    /**
     * Convierte la entrada en un documento nuevo, sin validar ni firmar.
     *
     * @param entrada la entrada; no nula (la controla {@code EntradaDEFacade}).
     * @return el documento, nuevo en cada llamada.
     */
    static DocumentoElectronico convert(EntradaDE entrada) {
        DocumentoElectronico de = new DocumentoElectronico();
        if (entrada.getFechaFirma() != null) {
            de.setdFecFirma(entrada.getFechaFirma());
        }
        if (entrada.getSistemaFacturacion() != null) {
            de.setdSisFact(entrada.getSistemaFacturacion().shortValue());
        }
        de.setgOpeDE(opeDE(entrada));
        de.setgTimb(timbrado(entrada));
        de.setgDatGralOpe(datosGenerales(entrada));
        de.setgDtipDE(datosDelTipo(entrada));
        if (entrada.getTipoDocumento() != TTiDE.NOTA_DE_REMISION_ELECTRONICA) {
            de.setgTotSub(totales(entrada));
        }
        de.setgCamDEAsocList(documentosAsociados(entrada.getDocumentosAsociados()));
        return de;
    }

    // ------------------------------------------------------------------ S1: grupos de siempre

    private static TgOpeDE opeDE(EntradaDE entrada) {
        TgOpeDE ope = new TgOpeDE();
        if (entrada.getTipoEmision() != null) {
            ope.setiTipEmi(entrada.getTipoEmision());
        }
        // new TgOpeDE() trae uno al azar (I8-37 de JBSSIF): se reemplaza siempre por el de la entrada
        ope.setdCodSeg(entrada.getCodigoSeguridad());
        if (entrada.getInfoEmisor() != null) {
            ope.setdInfoEmi(entrada.getInfoEmisor());
        }
        if (entrada.getInfoFisco() != null) {
            ope.setdInfoFisc(entrada.getInfoFisco());
        }
        return ope;
    }

    private static TgTimb timbrado(EntradaDE entrada) {
        TgTimb timb = new TgTimb();
        if (entrada.getTipoDocumento() != null) {
            timb.setiTiDE(entrada.getTipoDocumento());
        }
        if (entrada.getNumeroTimbrado() != null) {
            timb.setdNumTim(entrada.getNumeroTimbrado());
        }
        if (entrada.getEstablecimiento() != null) {
            timb.setdEst(entrada.getEstablecimiento());
        }
        if (entrada.getPunto() != null) {
            timb.setdPunExp(entrada.getPunto());
        }
        if (entrada.getNumero() != null) {
            timb.setdNumDoc(entrada.getNumero());
        }
        if (entrada.getSerie() != null) {
            timb.setdSerieNum(entrada.getSerie());
        }
        if (entrada.getInicioTimbrado() != null) {
            timb.setdFeIniT(entrada.getInicioTimbrado());
        }
        return timb;
    }

    private static TdDatGralOpe datosGenerales(EntradaDE entrada) {
        TdDatGralOpe gral = new TdDatGralOpe();
        if (entrada.getFechaEmision() != null) {
            gral.setdFeEmiDE(entrada.getFechaEmision());
        }
        // S3: gOpeCom siempre, salvo en la remisión (Fase 4)
        if (entrada.getTipoDocumento() != TTiDE.NOTA_DE_REMISION_ELECTRONICA) {
            gral.setgOpeCom(operacionComercial(entrada));
        }
        // S8: emisor y receptor, solo si se cargaron
        if (entrada.getEmisor() != null) {
            gral.setgEmis(emisor(entrada.getEmisor()));
        }
        if (entrada.getReceptor() != null) {
            gral.setgDatRec(receptor(entrada.getReceptor()));
        }
        return gral;
    }

    private static TgOpeCom operacionComercial(EntradaDE entrada) {
        TgOpeCom com = new TgOpeCom();
        if (entrada.getTipoTransaccion() != null) {
            com.setiTipTra(entrada.getTipoTransaccion());
        }
        if (entrada.getTipoImpuesto() != null) {
            com.setiTImp(entrada.getTipoImpuesto());
        }
        if (entrada.getMoneda() != null) {
            com.setcMoneOpe(entrada.getMoneda());
        }
        // S12: 2 con tipoCambioPorItem(), 1 con tipoCambio(...), sin ninguno sin cargar
        if (entrada.isTipoCambioPorItem()) {
            com.setdCondTiCam(TdCondTiCam.POR_ITEM);
        } else if (entrada.getTipoCambio() != null) {
            com.setdCondTiCam(TdCondTiCam.GLOBAL);
            com.setdTiCam(entrada.getTipoCambio());
        }
        if (entrada.getCondicionAnticipo() != null) {
            com.setiCondAnt(entrada.getCondicionAnticipo());
        }
        return com;
    }

    private static TgEmis emisor(Emisor e) {
        TgEmis g = new TgEmis();
        if (e.getRuc() != null) {
            g.setdRucEm(e.getRuc());
        }
        if (e.getDv() != null) {
            g.setdDVEmi(String.valueOf(e.getDv()));
        }
        if (e.getTipoContribuyente() != null) {
            g.setiTipCont(e.getTipoContribuyente());
        }
        if (e.getTipoRegimen() != null) {
            g.setcTipReg(e.getTipoRegimen());
        }
        if (e.getRazonSocial() != null) {
            g.setdNomEmi(e.getRazonSocial());
        }
        if (e.getNombreFantasia() != null) {
            g.setdNomFanEmi(e.getNombreFantasia());
        }
        if (e.getDireccion() != null) {
            g.setdDirEmi(e.getDireccion());
        }
        if (e.getNumeroCasa() != null) {
            g.setdNumCas(String.valueOf(e.getNumeroCasa()));
        }
        if (e.getComplementoDireccion1() != null) {
            g.setdCompDir1(e.getComplementoDireccion1());
        }
        if (e.getComplementoDireccion2() != null) {
            g.setdCompDir2(e.getComplementoDireccion2());
        }
        Ubicacion u = e.getUbicacion();
        if (u != null) {
            if (u.getDepartamento() != null) {
                g.setcDepEmi(u.getDepartamento());
            }
            if (u.getDistrito() != null) {
                g.setcDisEmi(u.getDistrito().shortValue());
            }
            if (u.getDescripcionDistrito() != null) {
                g.setdDesDisEmi(u.getDescripcionDistrito());
            }
            if (u.getCiudad() != null) {
                g.setcCiuEmi(u.getCiudad());
            }
            if (u.getDescripcionCiudad() != null) {
                g.setdDesCiuEmi(u.getDescripcionCiudad());
            }
        }
        if (e.getTelefono() != null) {
            g.setdTelEmi(e.getTelefono());
        }
        if (e.getEmail() != null) {
            g.setdEmailE(e.getEmail());
        }
        if (e.getSucursal() != null) {
            g.setdDenSuc(e.getSucursal());
        }
        // S8: gActEco[], lista vacía si no hay actividades
        List<TgActEco> actividades = new ArrayList<>();
        for (ActividadEconomica a : e.getActividades()) {
            TgActEco act = new TgActEco();
            if (a.getCodigo() != null) {
                act.setcActEco(a.getCodigo());
            }
            if (a.getDescripcion() != null) {
                act.setdDesActEco(a.getDescripcion());
            }
            actividades.add(act);
        }
        g.setgActEcoList(actividades);
        return g;
    }

    private static TgDatRec receptor(Receptor r) {
        TgDatRec g = new TgDatRec();
        g.setiNatRec(r.isContribuyente() ? TiNatRec.CONTRIBUYENTE : TiNatRec.NO_CONTRIBUYENTE);
        if (r.getTipoOperacion() != null) {
            g.setiTiOpe(r.getTipoOperacion());
        }
        if (r.getPais() != null) {
            g.setcPaisRec(r.getPais());
        }
        if (r.getTipoContribuyente() != null) {
            g.setiTiContRec(r.getTipoContribuyente());
        }
        if (r.getRuc() != null) {
            g.setdRucRec(r.getRuc());
        }
        if (r.getDv() != null) {
            g.setdDVRec(r.getDv().shortValue());
        }
        if (r.getTipoDocumento() != null) {
            g.setiTipIDRec(r.getTipoDocumento());
        }
        if (r.getDescripcionTipoDocumento() != null) {
            g.setdDTipIDRec(r.getDescripcionTipoDocumento());
        }
        if (r.getNumeroDocumento() != null) {
            g.setdNumIDRec(r.getNumeroDocumento());
        }
        if (r.getRazonSocial() != null) {
            g.setdNomRec(r.getRazonSocial());
        }
        if (r.getNombreFantasia() != null) {
            g.setdNomFanRec(r.getNombreFantasia());
        }
        if (r.getDireccion() != null) {
            g.setdDirRec(r.getDireccion());
        }
        if (r.getNumeroCasa() != null) {
            g.setdNumCasRec(r.getNumeroCasa());
        }
        Ubicacion u = r.getUbicacion();
        if (u != null) {
            if (u.getDepartamento() != null) {
                g.setcDepRec(u.getDepartamento());
            }
            if (u.getDistrito() != null) {
                g.setcDisRec(u.getDistrito().shortValue());
            }
            if (u.getDescripcionDistrito() != null) {
                g.setdDesDisRec(u.getDescripcionDistrito());
            }
            if (u.getCiudad() != null) {
                g.setcCiuRec(u.getCiudad());
            }
            if (u.getDescripcionCiudad() != null) {
                g.setdDesCiuRec(u.getDescripcionCiudad());
            }
        }
        if (r.getTelefono() != null) {
            g.setdTelRec(r.getTelefono());
        }
        if (r.getCelular() != null) {
            g.setdCelRec(r.getCelular());
        }
        if (r.getEmail() != null) {
            g.setdEmailRec(r.getEmail());
        }
        if (r.getCodigoCliente() != null) {
            g.setdCodCliente(r.getCodigoCliente());
        }
        return g;
    }

    // ------------------------------------------------------------------ S2, S5, S6, S7: datos del tipo de documento

    private static TgDtipDE datosDelTipo(EntradaDE entrada) {
        TgDtipDE dtip = new TgDtipDE();
        TTiDE tipo = entrada.getTipoDocumento();
        // S2: el grupo propio se crea siempre, aunque no tenga datos
        if (tipo == TTiDE.FACTURA_ELECTRONICA) {
            dtip.setgCamFE(camposFactura(entrada));
        } else if (tipo == TTiDE.NOTA_DE_CREDITO_ELECTRONICA || tipo == TTiDE.NOTA_DE_DEBITO_ELECTRONICA) {
            TgCamNCDE nota = new TgCamNCDE();
            if (entrada.getMotivo() != null) {
                nota.setiMotEmi(entrada.getMotivo());
            }
            dtip.setgCamNCDE(nota);
        }
        // S5: gCamCond solo si se cargó la condición, en cualquier tipo de documento (fuera de FE y AFE, E600a)
        if (entrada.isContado() || entrada.isCredito()) {
            dtip.setgCamCond(condicion(entrada));
        }
        // S1: la lista de ítems, aunque esté vacía
        List<TgCamItem> items = new ArrayList<>();
        for (Item item : entrada.getItems()) {
            items.add(item(item));
        }
        dtip.setgCamItemList(items);
        return dtip;
    }

    private static TgCamFE camposFactura(EntradaDE entrada) {
        TgCamFE fe = new TgCamFE();
        if (entrada.getIndicadorPresencia() != null) {
            fe.setiIndPres(entrada.getIndicadorPresencia());
        }
        if (entrada.getDescripcionPresencia() != null) {
            fe.setdDesIndPres(entrada.getDescripcionPresencia());
        }
        if (entrada.getFechaEmisionRemision() != null) {
            fe.setdFecEmNR(entrada.getFechaEmisionRemision());
        }
        return fe;
    }

    private static TgCamCond condicion(EntradaDE entrada) {
        TgCamCond cond = new TgCamCond();
        List<TgPaConEIni> pagos = new ArrayList<>();
        if (entrada.isContado()) {
            cond.setiCondOpe(TiCondOpe.CONTADO);
            if (entrada.isContadoEfectivo()) {
                pagos.add(pagoEfectivo(entrada));
            }
        } else {
            cond.setiCondOpe(TiCondOpe.CREDITO);
            // S6 e I2-10 (DA2): credito(null) deja la condición sin gPagCred; lo informa la validación (E640)
            if (entrada.getCredito() != null) {
                cond.setgPagCred(credito(entrada.getCredito()));
            }
        }
        // S6: los pagos del contado o los de la entrega inicial; lista vacía si no hay
        for (Pago p : entrada.getPagos()) {
            pagos.add(pago(p));
        }
        cond.setgPaConEIniList(pagos);
        return cond;
    }

    /**
     * El pago de {@code contadoEfectivo()}: efectivo, en la moneda de la operación y, si no es guaraníes y el cambio
     * es global, con ese cambio. Sin monto: lo completa {@code EntradaDECashPayment}.
     */
    private static TgPaConEIni pagoEfectivo(EntradaDE entrada) {
        TgPaConEIni pago = new TgPaConEIni();
        pago.setiTiPago(TiTiPago.EFECTIVO);
        CMondT moneda = entrada.getMoneda();
        if (moneda != null) {
            pago.setcMoneTiPag(moneda);
        }
        if (moneda != null && moneda != CMondT.PYG && !entrada.isTipoCambioPorItem() && entrada.getTipoCambio() != null) {
            pago.setdTiCamTiPag(entrada.getTipoCambio());
        }
        return pago;
    }

    private static TgPaConEIni pago(Pago p) {
        TgPaConEIni g = new TgPaConEIni();
        if (p.getTipo() != null) {
            g.setiTiPago(p.getTipo());
        }
        if (p.getDescripcion() != null) {
            g.setdDesTiPag(p.getDescripcion());
        }
        if (p.getMonto() != null) {
            g.setdMonTiPag(p.getMonto());
        }
        if (p.getMoneda() != null) {
            g.setcMoneTiPag(p.getMoneda());
        }
        if (p.getTipoCambio() != null) {
            g.setdTiCamTiPag(p.getTipoCambio());
        }
        if (p.getTarjeta() != null) {
            g.setgPagTarCD(tarjeta(p.getTarjeta()));
        }
        if (p.getCheque() != null) {
            g.setgPagCheq(cheque(p.getCheque()));
        }
        return g;
    }

    private static TgPagTarCD tarjeta(PagoTarjeta t) {
        TgPagTarCD g = new TgPagTarCD();
        if (t.getDenominacion() != null) {
            g.setiDenTarj(t.getDenominacion());
        }
        if (t.getDescripcionDenominacion() != null) {
            g.setdDesDenTarj(t.getDescripcionDenominacion());
        }
        if (t.getRazonSocialProcesadora() != null) {
            g.setdRSProTar(t.getRazonSocialProcesadora());
        }
        if (t.getRucProcesadora() != null) {
            g.setdRUCProTar(t.getRucProcesadora());
        }
        if (t.getDvProcesadora() != null) {
            g.setdDVProTar(t.getDvProcesadora().shortValue());
        }
        if (t.getFormaProcesamiento() != null) {
            g.setiForProPa(t.getFormaProcesamiento());
        }
        if (t.getCodigoAutorizacion() != null) {
            g.setdCodAuOpe(t.getCodigoAutorizacion().longValue());
        }
        if (t.getTitular() != null) {
            g.setdNomTit(t.getTitular());
        }
        if (t.getUltimosDigitos() != null) {
            g.setdNumTarj(t.getUltimosDigitos().shortValue());
        }
        return g;
    }

    private static TgPagCheq cheque(PagoCheque c) {
        TgPagCheq g = new TgPagCheq();
        if (c.getNumero() != null) {
            g.setdNumCheq(c.getNumero());
        }
        if (c.getBanco() != null) {
            g.setdBcoEmi(c.getBanco());
        }
        return g;
    }

    private static TgPagCred credito(Credito c) {
        TgPagCred g = new TgPagCred();
        g.setiCondCred(c.isEnCuotas() ? TiCondCred.CUOTA : TiCondCred.PLAZO);
        if (c.getPlazo() != null) {
            g.setdPlazoCre(c.getPlazo());
        }
        if (c.getCantidadCuotas() != null) {
            g.setdCuotas(c.getCantidadCuotas().shortValue());
        }
        if (c.getEntregaInicial() != null) {
            g.setdMonEnt(c.getEntregaInicial());
        }
        if (!c.getCuotas().isEmpty()) {
            List<TgCuotas> cuotas = new ArrayList<>();
            for (Cuota cuota : c.getCuotas()) {
                TgCuotas gc = new TgCuotas();
                if (c.getMonedaCuotas() != null) {
                    gc.setcMoneCuo(c.getMonedaCuotas());
                }
                if (cuota.getMonto() != null) {
                    gc.setdMonCuota(cuota.getMonto());
                }
                if (cuota.getVencimiento() != null) {
                    gc.setdVencCuo(cuota.getVencimiento());
                }
                cuotas.add(gc);
            }
            g.setgCuotasList(cuotas);
        }
        return g;
    }

    private static TgCamItem item(Item i) {
        TgCamItem g = new TgCamItem();
        if (i.getCodigo() != null) {
            g.setdCodInt(i.getCodigo());
        }
        if (i.getPartidaArancelaria() != null) {
            g.setdParAranc(i.getPartidaArancelaria().shortValue());
        }
        if (i.getNcm() != null) {
            g.setdNCM(i.getNcm());
        }
        if (i.getGtin() != null) {
            g.setdGtin(i.getGtin());
        }
        if (i.getGtinPaquete() != null) {
            g.setdGtinPq(i.getGtinPaquete());
        }
        if (i.getDescripcion() != null) {
            g.setdDesProSer(i.getDescripcion());
        }
        if (i.getUnidadMedida() != null) {
            g.setcUniMed(i.getUnidadMedida());
        }
        if (i.getCantidad() != null) {
            g.setdCantProSer(i.getCantidad());
        }
        if (i.getPaisOrigen() != null) {
            g.setcPaisOrig(i.getPaisOrigen());
        }
        if (i.getInfo() != null) {
            g.setdInfItem(i.getInfo());
        }
        if (i.getRelevanciaMercaderia() != null) {
            g.setcRelMerc(i.getRelevanciaMercaderia());
        }
        if (i.getCantidadQuiebraMerma() != null) {
            g.setdCanQuiMer(i.getCantidadQuiebraMerma());
        }
        if (i.getPorcentajeQuiebraMerma() != null) {
            g.setdPorQuiMer(i.getPorcentajeQuiebraMerma());
        }
        if (i.getCdcAnticipo() != null) {
            g.setdCDCAnticipo(i.getCdcAnticipo());
        }
        // S7: gValorItem y gValorRestaItem solo si hay precio unitario
        if (i.getPrecioUnitario() != null) {
            g.setgValorItem(valorItem(i));
        }
        // S7: gCamIVA solo si hay afectación, tasa o proporción
        if (i.getAfectacionIva() != null || i.getTasaIva() != null || i.getProporcionIva() != null) {
            TgCamIVA iva = new TgCamIVA();
            if (i.getAfectacionIva() != null) {
                iva.setiAfecIVA(i.getAfectacionIva());
            }
            if (i.getProporcionIva() != null) {
                iva.setdPropIVA(i.getProporcionIva());
            }
            if (i.getTasaIva() != null) {
                iva.setdTasaIVA(i.getTasaIva());
            }
            g.setgCamIVA(iva);
        }
        return g;
    }

    private static TgValorItem valorItem(Item i) {
        TgValorItem valor = new TgValorItem();
        valor.setdPUniProSer(i.getPrecioUnitario());
        if (i.getTipoCambio() != null) {
            valor.setdTiCamIt(i.getTipoCambio());
        }
        TgValorRestaItem resta = new TgValorRestaItem();
        if (i.getDescuento() != null) {
            resta.setdDescItem(i.getDescuento());
        }
        if (i.getDescuentoGlobal() != null) {
            resta.setdDescGloItem(i.getDescuentoGlobal());
        }
        if (i.getAnticipo() != null) {
            resta.setdAntPreUniIt(i.getAnticipo());
        }
        if (i.getAnticipoGlobal() != null) {
            resta.setdAntGloPreUniIt(i.getAnticipoGlobal());
        }
        valor.setgValorRestaItem(resta);
        return valor;
    }

    // ------------------------------------------------------------------ S4 y S11

    /** S4: {@code new TgTotSub()} con el redondeo de la entrada y la comisión, si se cargó. */
    private static TgTotSub totales(EntradaDE entrada) {
        TgTotSub tot = new TgTotSub();
        if (entrada.getRedondeoSedeco() != null) {
            tot.setRedondeo(entrada.getRedondeoSedeco());
        }
        if (entrada.getComision() != null) {
            tot.setdComi(entrada.getComision());
        }
        return tot;
    }

    /** S11: lista con lo cargado; sin documentos asociados, lista vacía. */
    private static List<TgCamDEAsoc> documentosAsociados(List<DocumentoAsociado> documentos) {
        List<TgCamDEAsoc> lista = new ArrayList<>();
        for (DocumentoAsociado d : documentos) {
            TgCamDEAsoc g = new TgCamDEAsoc();
            if (d.isElectronico()) {
                g.setiTipDocAso(TiTipDocAso.ELECTRONICO);
            } else if (d.isImpreso()) {
                g.setiTipDocAso(TiTipDocAso.IMPRESO);
            }
            if (d.getCdc() != null) {
                g.setdCdCDERef(d.getCdc());
            }
            if (d.getTimbrado() != null) {
                g.setdNTimDI(d.getTimbrado());
            }
            if (d.getEstablecimiento() != null) {
                g.setdEstDocAso(d.getEstablecimiento());
            }
            if (d.getPunto() != null) {
                g.setdPExpDocAso(d.getPunto());
            }
            if (d.getNumero() != null) {
                g.setdNumDocAso(d.getNumero());
            }
            if (d.getTipoDocumentoImpreso() != null) {
                g.setiTipoDocAso(d.getTipoDocumentoImpreso());
            }
            if (d.getFecha() != null) {
                g.setdFecEmiDI(d.getFecha());
            }
            lista.add(g);
        }
        return lista;
    }
}
