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

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import org.javabeanstack.sifen.api.extended.ActividadEconomica;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.api.extended.Credito;
import org.javabeanstack.sifen.api.extended.Cuota;
import org.javabeanstack.sifen.api.extended.DocumentoAsociado;
import org.javabeanstack.sifen.api.extended.Emisor;
import org.javabeanstack.sifen.api.extended.Item;
import org.javabeanstack.sifen.api.extended.Local;
import org.javabeanstack.sifen.api.extended.Pago;
import org.javabeanstack.sifen.api.extended.PagoCheque;
import org.javabeanstack.sifen.api.extended.PagoTarjeta;
import org.javabeanstack.sifen.api.extended.Receptor;
import org.javabeanstack.sifen.api.extended.Transporte;
import org.javabeanstack.sifen.api.extended.Transportista;
import org.javabeanstack.sifen.api.extended.Ubicacion;
import org.javabeanstack.sifen.api.extended.Vehiculo;
import org.javabeanstack.sifen.api.extended.Vendedor;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.fields.request.de.TdDatGralOpe;
import org.javabeanstack.sifen.core.fields.request.de.TgActEco;
import org.javabeanstack.sifen.core.fields.request.de.TgCamAE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamCond;
import org.javabeanstack.sifen.core.fields.request.de.TgCamDEAsoc;
import org.javabeanstack.sifen.core.fields.request.de.TgCamEnt;
import org.javabeanstack.sifen.core.fields.request.de.TgCamFE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamIVA;
import org.javabeanstack.sifen.core.fields.request.de.TgCamItem;
import org.javabeanstack.sifen.core.fields.request.de.TgCamNCDE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamNRE;
import org.javabeanstack.sifen.core.fields.request.de.TgCamSal;
import org.javabeanstack.sifen.core.fields.request.de.TgCamTrans;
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
import org.javabeanstack.sifen.core.fields.request.de.TgTransp;
import org.javabeanstack.sifen.core.fields.request.de.TgValorItem;
import org.javabeanstack.sifen.core.fields.request.de.TgValorRestaItem;
import org.javabeanstack.sifen.core.fields.request.de.TgVehTras;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TdCondTiCam;
import org.javabeanstack.sifen.core.types.TiCondCred;
import org.javabeanstack.sifen.core.types.TiCondOpe;
import org.javabeanstack.sifen.core.types.TiNatRec;
import org.javabeanstack.sifen.core.types.TiNatVen;
import org.javabeanstack.sifen.core.types.TiTiPago;
import org.javabeanstack.sifen.core.types.TiTipDocAso;

/**
 * Conversor de la entrada neutra al grafo {@code Tg*} (diseño, «Conversor» y «Tabla campo por campo»): arma el mismo
 * {@code DocumentoElectronico} que la aplicación armaría a mano.
 *
 * <p>Lee el comprobante <b>solo por sus getters públicos</b> y copia cada valor que no es {@code null} a su setter
 * (S15): no calcula, no valida y no pone valores por omisión, que ya vienen en los getters (D9, D40). Un valor no
 * admitido tiene el getter en {@code null}, así que queda sin cargar (D26). Los números que cambian de tipo
 * ({@code Integer} a {@code short} o {@code int}) ya caben en el tipo de destino: el rango lo controla
 * {@code build()} (D27), y acá solo se cambia el tipo.</p>
 *
 * <p>Reglas de estructura (S1 a S15) para los cinco tipos de documento (la factura, las dos notas, la remisión y la
 * autofactura) y para el transporte, con el mismo código de transporte en la factura y en la
 * remisión (S9). Un dato que no corresponde al tipo de documento se carga igual y lo informa
 * la validación (S13, DA14): su grupo se crea si algún getter suyo no es {@code null} (el armado escribe solo el grupo
 * del {@code iTiDE}, salvo la lectura de {@code gCamNRE.iMotEmiNR} para el {@code gTransp}). Con
 * {@code contadoEfectivo()} crea el pago en efectivo sin monto: el monto lo completa {@code ComprobanteCashPayment}, otro
 * paso de este paquete.</p>
 *
 * <p>No lanza por contenido. Una falla interna no prevista la traduce {@code ComprobanteFacade} a
 * {@code JBS-INT-00} (D43).</p>
 */
final class ComprobanteConverter {

    private ComprobanteConverter() {
    }

    /**
     * Convierte el comprobante en un documento nuevo, sin validar ni firmar.
     *
     * @param comprobante el comprobante; no nulo (la controla {@code ComprobanteFacade}).
     * @return el documento, nuevo en cada llamada.
     */
    static DocumentoElectronico convert(Comprobante comprobante) {
        DocumentoElectronico de = new DocumentoElectronico();
        if (comprobante.getFechaFirma() != null) {
            de.setdFecFirma(comprobante.getFechaFirma());
        }
        if (comprobante.getSistemaFacturacion() != null) {
            de.setdSisFact(comprobante.getSistemaFacturacion().shortValue());
        }
        de.setgOpeDE(opeDE(comprobante));
        de.setgTimb(timbrado(comprobante));
        de.setgDatGralOpe(datosGenerales(comprobante));
        de.setgDtipDE(datosDelTipo(comprobante));
        // S4: gTotSub siempre, salvo en la remisión, donde solo va si se cargó la comisión o el redondeo (F001a)
        if (!esRemision(comprobante) || comprobante.getComision() != null || comprobante.getRedondeoSedeco() != null) {
            de.setgTotSub(totales(comprobante));
        }
        de.setgCamDEAsocList(documentosAsociados(comprobante.getDocumentosAsociados()));
        return de;
    }

    private static boolean esRemision(Comprobante comprobante) {
        return comprobante.getTipoDocumento() == TTiDE.NOTA_DE_REMISION_ELECTRONICA;
    }

    /**
     * S3 en la remisión: si se cargó alguno de los datos de {@code gOpeCom} (lo informa D010a). La marca de cambio por
     * ítem cuenta, porque escribe {@code dCondTiCam}, que es de ese grupo.
     */
    private static boolean conOperacionComercial(Comprobante comprobante) {
        return comprobante.getTipoTransaccion() != null || comprobante.getTipoImpuesto() != null || comprobante.getMoneda() != null
                || comprobante.getTipoCambio() != null || comprobante.isTipoCambioPorItem()
                || comprobante.getCondicionAnticipo() != null;
    }

    // ------------------------------------------------------------------ S1: grupos de siempre

    private static TgOpeDE opeDE(Comprobante comprobante) {
        TgOpeDE ope = new TgOpeDE();
        if (comprobante.getTipoEmision() != null) {
            ope.setiTipEmi(comprobante.getTipoEmision());
        }
        // new TgOpeDE() trae un código de seguridad al azar: se reemplaza siempre por el del comprobante
        ope.setdCodSeg(comprobante.getCodigoSeguridad());
        if (comprobante.getInfoEmisor() != null) {
            ope.setdInfoEmi(comprobante.getInfoEmisor());
        }
        if (comprobante.getInfoFisco() != null) {
            ope.setdInfoFisc(comprobante.getInfoFisco());
        }
        return ope;
    }

    private static TgTimb timbrado(Comprobante comprobante) {
        TgTimb timb = new TgTimb();
        if (comprobante.getTipoDocumento() != null) {
            timb.setiTiDE(comprobante.getTipoDocumento());
        }
        if (comprobante.getNumeroTimbrado() != null) {
            timb.setdNumTim(comprobante.getNumeroTimbrado());
        }
        if (comprobante.getEstablecimiento() != null) {
            timb.setdEst(comprobante.getEstablecimiento());
        }
        if (comprobante.getPunto() != null) {
            timb.setdPunExp(comprobante.getPunto());
        }
        if (comprobante.getNumero() != null) {
            timb.setdNumDoc(comprobante.getNumero());
        }
        if (comprobante.getSerie() != null) {
            timb.setdSerieNum(comprobante.getSerie());
        }
        if (comprobante.getInicioTimbrado() != null) {
            timb.setdFeIniT(comprobante.getInicioTimbrado());
        }
        return timb;
    }

    private static TdDatGralOpe datosGenerales(Comprobante comprobante) {
        TdDatGralOpe gral = new TdDatGralOpe();
        if (comprobante.getFechaEmision() != null) {
            gral.setdFeEmiDE(comprobante.getFechaEmision());
        }
        // S3: gOpeCom siempre, salvo en la remisión, donde solo va si se cargó alguno de sus datos
        if (!esRemision(comprobante) || conOperacionComercial(comprobante)) {
            gral.setgOpeCom(operacionComercial(comprobante));
        }
        // S8: emisor y receptor, solo si se cargaron
        if (comprobante.getEmisor() != null) {
            gral.setgEmis(emisor(comprobante.getEmisor()));
        }
        if (comprobante.getReceptor() != null) {
            gral.setgDatRec(receptor(comprobante.getReceptor()));
        }
        return gral;
    }

    private static TgOpeCom operacionComercial(Comprobante comprobante) {
        TgOpeCom com = new TgOpeCom();
        if (comprobante.getTipoTransaccion() != null) {
            com.setiTipTra(comprobante.getTipoTransaccion());
        }
        if (comprobante.getTipoImpuesto() != null) {
            com.setiTImp(comprobante.getTipoImpuesto());
        }
        if (comprobante.getMoneda() != null) {
            com.setcMoneOpe(comprobante.getMoneda());
        }
        // S12: 2 con tipoCambioPorItem(), 1 con tipoCambio(...), sin ninguno sin cargar
        if (comprobante.isTipoCambioPorItem()) {
            com.setdCondTiCam(TdCondTiCam.POR_ITEM);
        } else if (comprobante.getTipoCambio() != null) {
            com.setdCondTiCam(TdCondTiCam.GLOBAL);
            com.setdTiCam(comprobante.getTipoCambio());
        }
        if (comprobante.getCondicionAnticipo() != null) {
            com.setiCondAnt(comprobante.getCondicionAnticipo());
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

    private static TgDtipDE datosDelTipo(Comprobante comprobante) {
        TgDtipDE dtip = new TgDtipDE();
        TTiDE tipo = comprobante.getTipoDocumento();
        // S2: el grupo propio se crea siempre, aunque no tenga datos. S13 y DA14: el grupo de otro tipo se crea si algún
        // getter suyo no es null, y lo informa la validación (E010a, E300a, E400a avisos; E500a error). Un valor no
        // admitido deja el getter en null: no crea el grupo y lo informa validate como valor no admitido (D26).
        if (tipo == TTiDE.FACTURA_ELECTRONICA || conDatosFactura(comprobante)) {
            dtip.setgCamFE(camposFactura(comprobante));
        }
        if (tipo == TTiDE.AUTOFACTURA_ELECTRONICA || comprobante.getVendedor() != null) {
            // S10: los datos de gCamAE salen del vendedor; sin vendedor queda vacío
            dtip.setgCamAE(autofactura(comprobante.getVendedor()));
        }
        if (tipo == TTiDE.NOTA_DE_CREDITO_ELECTRONICA || tipo == TTiDE.NOTA_DE_DEBITO_ELECTRONICA
                || comprobante.getMotivo() != null) {
            TgCamNCDE nota = new TgCamNCDE();
            if (comprobante.getMotivo() != null) {
                nota.setiMotEmi(comprobante.getMotivo());
            }
            dtip.setgCamNCDE(nota);
        }
        if (tipo == TTiDE.NOTA_DE_REMISION_ELECTRONICA || conDatosRemision(comprobante)) {
            dtip.setgCamNRE(remision(comprobante));
        }
        // S5: gCamCond solo si se cargó la condición, en cualquier tipo de documento (fuera de FE y AFE, E600a)
        if (comprobante.isContado() || comprobante.isCredito()) {
            dtip.setgCamCond(condicion(comprobante));
        }
        // S1: la lista de ítems, aunque esté vacía
        List<TgCamItem> items = new ArrayList<>();
        for (Item item : comprobante.getItems()) {
            items.add(item(item));
        }
        dtip.setgCamItemList(items);
        // S9: gTransp solo si se cargó el transporte, en cualquier tipo de documento (el mismo código en FE y NR)
        if (comprobante.getTransporte() != null) {
            dtip.setgTransp(transporte(comprobante.getTransporte()));
        }
        return dtip;
    }

    /** DA14: algún dato de {@code gCamFE} cargado (para crearlo fuera de la factura). */
    private static boolean conDatosFactura(Comprobante comprobante) {
        return comprobante.getIndicadorPresencia() != null || comprobante.getDescripcionPresencia() != null
                || comprobante.getFechaEmisionRemision() != null;
    }

    /** DA14: algún dato de {@code gCamNRE} cargado (para crearlo fuera de la remisión). */
    private static boolean conDatosRemision(Comprobante comprobante) {
        return comprobante.getMotivoTraslado() != null || comprobante.getDescripcionMotivoTraslado() != null
                || comprobante.getResponsableEmision() != null || comprobante.getKilometros() != null
                || comprobante.getFechaFactura() != null;
    }

    private static TgCamNRE remision(Comprobante comprobante) {
        TgCamNRE nr = new TgCamNRE();
        if (comprobante.getMotivoTraslado() != null) {
            nr.setiMotEmiNR(comprobante.getMotivoTraslado());
        }
        if (comprobante.getDescripcionMotivoTraslado() != null) {
            nr.setdDesMotEmiNR(comprobante.getDescripcionMotivoTraslado());
        }
        if (comprobante.getResponsableEmision() != null) {
            nr.setiRespEmiNR(comprobante.getResponsableEmision());
        }
        if (comprobante.getKilometros() != null) {
            nr.setdKmR(comprobante.getKilometros());
        }
        if (comprobante.getFechaFactura() != null) {
            nr.setdFecEm(comprobante.getFechaFactura());
        }
        return nr;
    }

    private static TgCamAE autofactura(Vendedor v) {
        TgCamAE ae = new TgCamAE();
        if (v == null) {
            return ae;
        }
        ae.setiNatVen(v.isExtranjero() ? TiNatVen.EXTRANJERO : TiNatVen.NO_CONTRIBUYENTE);
        if (v.getTipoDocumento() != null) {
            ae.setiTipIDVen(v.getTipoDocumento());
        }
        if (v.getNumeroDocumento() != null) {
            ae.setdNumIDVen(v.getNumeroDocumento());
        }
        if (v.getNombre() != null) {
            ae.setdNomVen(v.getNombre());
        }
        if (v.getDireccion() != null) {
            ae.setdDirVen(v.getDireccion());
        }
        if (v.getNumeroCasa() != null) {
            ae.setdNumCasVen(v.getNumeroCasa());
        }
        Ubicacion u = v.getUbicacion();
        if (u != null) {
            if (u.getDepartamento() != null) {
                ae.setcDepVen(u.getDepartamento());
            }
            if (u.getDistrito() != null) {
                ae.setcDisVen(u.getDistrito().shortValue());
            }
            if (u.getDescripcionDistrito() != null) {
                ae.setdDesDisVen(u.getDescripcionDistrito());
            }
            if (u.getCiudad() != null) {
                ae.setcCiuVen(u.getCiudad());
            }
            if (u.getDescripcionCiudad() != null) {
                ae.setdDesCiuVen(u.getDescripcionCiudad());
            }
        }
        if (v.getDireccionTransaccion() != null) {
            ae.setdDirProv(v.getDireccionTransaccion());
        }
        Ubicacion p = v.getUbicacionTransaccion();
        if (p != null) {
            if (p.getDepartamento() != null) {
                ae.setcDepProv(p.getDepartamento());
            }
            if (p.getDistrito() != null) {
                ae.setcDisProv(p.getDistrito().shortValue());
            }
            if (p.getDescripcionDistrito() != null) {
                ae.setdDesDisProv(p.getDescripcionDistrito());
            }
            if (p.getCiudad() != null) {
                ae.setcCiuProv(p.getCiudad());
            }
            if (p.getDescripcionCiudad() != null) {
                ae.setdDesCiuProv(p.getDescripcionCiudad());
            }
        }
        return ae;
    }

    // ------------------------------------------------------------------ S9: transporte (factura y remisión)

    private static TgTransp transporte(Transporte t) {
        TgTransp g = new TgTransp();
        if (t.getTipo() != null) {
            g.setiTipTrans(t.getTipo());
        }
        if (t.getModalidad() != null) {
            g.setiModTrans(t.getModalidad());
        }
        if (t.getResponsableFlete() != null) {
            g.setiRespFlete(t.getResponsableFlete());
        }
        if (t.getCondicionNegociacion() != null) {
            g.setcCondNeg(t.getCondicionNegociacion());
        }
        if (t.getNumeroManifiesto() != null) {
            g.setdNuManif(t.getNumeroManifiesto());
        }
        if (t.getNumeroDespacho() != null) {
            g.setdNuDespImp(t.getNumeroDespacho());
        }
        if (t.getInicioTraslado() != null) {
            g.setdIniTras(t.getInicioTraslado());
        }
        if (t.getFinTraslado() != null) {
            g.setdFinTras(t.getFinTraslado());
        }
        if (t.getPaisDestino() != null) {
            g.setcPaisDest(t.getPaisDestino());
        }
        // S9: gCamSal y gCamTrans solo si se cargaron; gCamEnt[] y gVehTras[], listas con lo cargado
        if (t.getSalida() != null) {
            g.setgCamSal(salida(t.getSalida()));
        }
        List<TgCamEnt> entregas = new ArrayList<>();
        for (Local l : t.getEntregas()) {
            entregas.add(entrega(l));
        }
        g.setgCamEntList(entregas);
        List<TgVehTras> vehiculos = new ArrayList<>();
        for (Vehiculo v : t.getVehiculos()) {
            vehiculos.add(vehiculo(v));
        }
        g.setgVehTrasList(vehiculos);
        if (t.getTransportista() != null) {
            g.setgCamTrans(transportista(t.getTransportista()));
        }
        return g;
    }

    private static TgCamSal salida(Local l) {
        TgCamSal g = new TgCamSal();
        if (l.getDireccion() != null) {
            g.setdDirLocSal(l.getDireccion());
        }
        if (l.getNumeroCasa() != null) {
            g.setdNumCasSal(l.getNumeroCasa().shortValue());
        }
        if (l.getComplementoDireccion1() != null) {
            g.setdComp1Sal(l.getComplementoDireccion1());
        }
        if (l.getComplementoDireccion2() != null) {
            g.setdComp2Sal(l.getComplementoDireccion2());
        }
        Ubicacion u = l.getUbicacion();
        if (u != null) {
            if (u.getDepartamento() != null) {
                g.setcDepSal(u.getDepartamento());
            }
            if (u.getDistrito() != null) {
                g.setcDisSal(u.getDistrito().shortValue());
            }
            if (u.getDescripcionDistrito() != null) {
                g.setdDesDisSal(u.getDescripcionDistrito());
            }
            if (u.getCiudad() != null) {
                g.setcCiuSal(u.getCiudad());
            }
            if (u.getDescripcionCiudad() != null) {
                g.setdDesCiuSal(u.getDescripcionCiudad());
            }
        }
        if (l.getTelefono() != null) {
            g.setdTelSal(l.getTelefono());
        }
        return g;
    }

    private static TgCamEnt entrega(Local l) {
        TgCamEnt g = new TgCamEnt();
        if (l.getDireccion() != null) {
            g.setdDirLocEnt(l.getDireccion());
        }
        if (l.getNumeroCasa() != null) {
            g.setdNumCasEnt(l.getNumeroCasa().shortValue());
        }
        if (l.getComplementoDireccion1() != null) {
            g.setdComp1Ent(l.getComplementoDireccion1());
        }
        if (l.getComplementoDireccion2() != null) {
            g.setdComp2Ent(l.getComplementoDireccion2());
        }
        Ubicacion u = l.getUbicacion();
        if (u != null) {
            if (u.getDepartamento() != null) {
                g.setcDepEnt(u.getDepartamento());
            }
            if (u.getDistrito() != null) {
                g.setcDisEnt(u.getDistrito().shortValue());
            }
            if (u.getDescripcionDistrito() != null) {
                g.setdDesDisEnt(u.getDescripcionDistrito());
            }
            if (u.getCiudad() != null) {
                g.setcCiuEnt(u.getCiudad());
            }
            if (u.getDescripcionCiudad() != null) {
                g.setdDesCiuEnt(u.getDescripcionCiudad());
            }
        }
        if (l.getTelefono() != null) {
            g.setdTelEnt(l.getTelefono());
        }
        return g;
    }

    private static TgVehTras vehiculo(Vehiculo v) {
        TgVehTras g = new TgVehTras();
        if (v.getTipo() != null) {
            g.setdTiVehTras(v.getTipo());
        }
        if (v.getMarca() != null) {
            g.setdMarVeh(v.getMarca());
        }
        if (v.getTipoIdentificacion() != null) {
            g.setdTipIdenVeh(v.getTipoIdentificacion().shortValue());
        }
        if (v.getIdentificacion() != null) {
            g.setdNroIDVeh(v.getIdentificacion());
        }
        if (v.getDatosAdicionales() != null) {
            g.setdAdicVeh(v.getDatosAdicionales());
        }
        if (v.getMatricula() != null) {
            g.setdNroMatVeh(v.getMatricula());
        }
        if (v.getNumeroVuelo() != null) {
            g.setdNroVuelo(v.getNumeroVuelo());
        }
        return g;
    }

    private static TgCamTrans transportista(Transportista t) {
        TgCamTrans g = new TgCamTrans();
        g.setiNatTrans(t.isContribuyente() ? TiNatRec.CONTRIBUYENTE : TiNatRec.NO_CONTRIBUYENTE);
        if (t.getNombre() != null) {
            g.setdNomTrans(t.getNombre());
        }
        if (t.getRuc() != null) {
            g.setdRucTrans(t.getRuc());
        }
        if (t.getDv() != null) {
            g.setdDVTrans(t.getDv().shortValue());
        }
        if (t.getTipoDocumento() != null) {
            g.setiTipIDTrans(t.getTipoDocumento());
        }
        if (t.getNumeroDocumento() != null) {
            g.setdNumIDTrans(t.getNumeroDocumento());
        }
        if (t.getNacionalidad() != null) {
            g.setcNacTrans(t.getNacionalidad());
        }
        if (t.getDocumentoChofer() != null) {
            g.setdNumIDChof(t.getDocumentoChofer());
        }
        if (t.getNombreChofer() != null) {
            g.setdNomChof(t.getNombreChofer());
        }
        if (t.getDomicilioFiscal() != null) {
            g.setdDomFisc(t.getDomicilioFiscal());
        }
        if (t.getDireccionChofer() != null) {
            g.setdDirChof(t.getDireccionChofer());
        }
        if (t.getNombreAgente() != null) {
            g.setdNombAg(t.getNombreAgente());
        }
        if (t.getRucAgente() != null) {
            g.setdRucAg(t.getRucAgente());
        }
        if (t.getDvAgente() != null) {
            g.setdDVAg(t.getDvAgente().shortValue());
        }
        if (t.getDireccionAgente() != null) {
            g.setdDirAge(t.getDireccionAgente());
        }
        return g;
    }

    private static TgCamFE camposFactura(Comprobante comprobante) {
        TgCamFE fe = new TgCamFE();
        if (comprobante.getIndicadorPresencia() != null) {
            fe.setiIndPres(comprobante.getIndicadorPresencia());
        }
        if (comprobante.getDescripcionPresencia() != null) {
            fe.setdDesIndPres(comprobante.getDescripcionPresencia());
        }
        if (comprobante.getFechaEmisionRemision() != null) {
            fe.setdFecEmNR(comprobante.getFechaEmisionRemision());
        }
        return fe;
    }

    private static TgCamCond condicion(Comprobante comprobante) {
        TgCamCond cond = new TgCamCond();
        List<TgPaConEIni> pagos = new ArrayList<>();
        if (comprobante.isContado()) {
            cond.setiCondOpe(TiCondOpe.CONTADO);
            if (comprobante.isContadoEfectivo()) {
                pagos.add(pagoEfectivo(comprobante));
            }
        } else {
            cond.setiCondOpe(TiCondOpe.CREDITO);
            // credito(null) deja la condición sin gPagCred; lo informa la validación (E640; S6, DA2, I2-10)
            if (comprobante.getCredito() != null) {
                cond.setgPagCred(credito(comprobante.getCredito()));
            }
        }
        // S6: los pagos del contado o los de la entrega inicial; lista vacía si no hay
        for (Pago p : comprobante.getPagos()) {
            pagos.add(pago(p));
        }
        cond.setgPaConEIniList(pagos);
        return cond;
    }

    /**
     * El pago de {@code contadoEfectivo()}: efectivo, en la moneda de la operación y, si no es guaraníes y el cambio
     * es global, con ese cambio. Sin monto: lo completa {@code ComprobanteCashPayment}.
     */
    private static TgPaConEIni pagoEfectivo(Comprobante comprobante) {
        TgPaConEIni pago = new TgPaConEIni();
        pago.setiTiPago(TiTiPago.EFECTIVO);
        CMondT moneda = comprobante.getMoneda();
        if (moneda != null) {
            pago.setcMoneTiPag(moneda);
        }
        if (moneda != null && moneda != CMondT.PYG && !comprobante.isTipoCambioPorItem() && comprobante.getTipoCambio() != null) {
            pago.setdTiCamTiPag(comprobante.getTipoCambio());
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

    /**
     * S4: {@code new TgTotSub()} con el redondeo del comprobante y la comisión, si se cargó. En la remisión solo se llama
     * si se cargó alguno de los dos.
     */
    private static TgTotSub totales(Comprobante comprobante) {
        TgTotSub tot = new TgTotSub();
        if (comprobante.getRedondeoSedeco() != null) {
            tot.setRedondeo(comprobante.getRedondeoSedeco());
        }
        if (comprobante.getComision() != null) {
            tot.setdComi(comprobante.getComision());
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
            } else if (d.isConstancia()) {
                g.setiTipDocAso(TiTipDocAso.CONSTANCIA_ELECTRONICA);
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
            if (d.getTipoConstancia() != null) {
                g.setiTipCons(d.getTipoConstancia());
            }
            if (d.getNumeroConstancia() != null) {
                g.setdNumCons(BigInteger.valueOf(d.getNumeroConstancia()));
            }
            if (d.getNumeroControl() != null) {
                g.setdNumControl(d.getNumeroControl());
            }
            lista.add(g);
        }
        return lista;
    }
}
