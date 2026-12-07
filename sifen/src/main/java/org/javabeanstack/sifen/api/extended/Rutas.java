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
package org.javabeanstack.sifen.api.extended;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Tabla de rutas de {@link Comprobante#pathOf(String)} (diseño, «Tabla de rutas de {@code pathOf}»):
 * traduce la ruta del MT de un {@code ValidationError} a la de la entrada.
 *
 * <p>Es un árbol con un nodo por segmento del MT. Cada nodo dice qué aporta a la ruta de la entrada (puede ser nada,
 * como {@code gTimb}, o dos segmentos, como {@code cDepEmi}, que es {@code ubicacion.departamento}), si es una lista
 * (conserva el índice) y si una ruta que termina en él tiene traducción. Una ruta con un segmento que no está en el
 * árbol, o que termina en un nodo sin traducción, se devuelve igual: es la lista cerrada «sin traducción»
 * de esa tabla (envoltorios, descripciones, importes calculados y grupos excluidos).</p>
 *
 * <p>Cubre los 22 grupos de la factura y las notas y los 7 de la remisión ({@code gCamNRE}), el transporte
 * ({@code gTransp}, {@code gCamSal}, {@code gCamEnt}, {@code gVehTras}, {@code gCamTrans}) y la autofactura
 * ({@code gCamAE}). Nunca lanza.</p>
 */
final class Rutas {
    /** Los segmentos de primer nivel del MT; el árbol es inmutable y se comparte entre hilos. */
    private static final Map<String, Nodo> RAIZ = raiz().congelar().hijos();

    private Rutas() {
    }

    /**
     * Un segmento del MT ya armado, inmutable.
     *
     * @param nombre   lo que aporta a la ruta de la entrada (vacío: nada); puede llevar puntos.
     * @param alFinal  lo que aporta si la ruta termina acá, cuando difiere de {@code nombre} ({@code null}: igual).
     * @param lista    si es una lista (conserva el índice).
     * @param terminal si una ruta que termina acá tiene traducción.
     * @param absoluta si reemplaza todo lo anterior de la ruta de la entrada ({@code cMoneCuo}).
     * @param hijos    los segmentos siguientes.
     */
    private record Nodo(String nombre, String alFinal, boolean lista, boolean terminal, boolean absoluta,
            Map<String, Nodo> hijos) {
    }

    /** Un segmento mientras se arma la tabla. */
    private static final class Armado {
        private final String nombre;
        private String alFinal;
        private final boolean lista;
        private final boolean terminal;
        private boolean absoluta;
        private final Map<String, Armado> hijos = new LinkedHashMap<>();

        private Armado(String nombre, boolean lista, boolean terminal) {
            this.nombre = nombre;
            this.lista = lista;
            this.terminal = terminal;
        }

        /** Agrega un hijo que es un dato con traducción y lo devuelve. */
        private Armado dato(String mt, String entrada) {
            Armado n = new Armado(entrada, false, true);
            hijos.put(mt, n);
            return n;
        }

        /** Agrega un grupo (objeto) y lo devuelve. */
        private Armado grupo(String mt, String entrada, boolean terminal) {
            Armado n = new Armado(entrada, false, terminal);
            hijos.put(mt, n);
            return n;
        }

        /** Agrega una lista y la devuelve. */
        private Armado lista(String mt, String entrada) {
            Armado n = new Armado(entrada, true, true);
            hijos.put(mt, n);
            return n;
        }

        /** El nodo inmutable, con sus hijos. */
        private Nodo congelar() {
            Map<String, Nodo> h = new LinkedHashMap<>();
            for (Map.Entry<String, Armado> e : hijos.entrySet()) {
                h.put(e.getKey(), e.getValue().congelar());
            }
            return new Nodo(nombre, alFinal, lista, terminal, absoluta, Map.copyOf(h));
        }
    }

    /**
     * Traduce la ruta.
     *
     * @param ruta la ruta del MT ({@code gDtipDE.gCamItem[2].dCantProSer}).
     * @return la ruta de la entrada, la misma si no tiene traducción, o {@code null} si {@code ruta} es nula.
     */
    static String traducir(String ruta) {
        if (ruta == null) {
            return null;
        }
        try {
            String traducida = recorrer(ruta);
            return traducida == null ? ruta : traducida;
        } catch (RuntimeException e) {
            return ruta; // nunca lanza: una ruta mal formada se devuelve igual
        }
    }

    /**
     * Si una ruta de la entrada existe, para el gestor de eventos (diseño, «Qué ruta existe»): es una ruta de salida de
     * esta tabla ({@code receptor.telefono}, {@code items[].cantidad}), una ruta del techo o un prefijo de objeto de
     * cualquiera de las dos ({@code receptor}, {@code receptor.ubicacion}, {@code transporte.entregas[]}). Sale de este
     * mismo árbol, sin otra tabla.
     *
     * @param forma la ruta con {@code []} en las listas (la vista la pasa a esta forma antes de preguntar).
     * @return {@code true} si existe; {@code false} si es nula o no existe.
     */
    static boolean existe(String forma) {
        return forma != null && EXISTENTES.contains(forma);
    }

    /** Las rutas que existen, con {@code []} en las listas; se arma una vez. */
    private static final Set<String> EXISTENTES = existentes();

    private static Set<String> existentes() {
        Set<String> salidas = new LinkedHashSet<>();
        juntarSalidas(RAIZ, "", salidas);
        salidas.addAll(Techo.RUTAS);
        Set<String> todas = new LinkedHashSet<>();
        for (String r : salidas) {
            String[] partes = r.split("\\.");
            StringBuilder prefijo = new StringBuilder();
            for (String p : partes) {
                if (prefijo.length() > 0) {
                    prefijo.append('.');
                }
                if (p.endsWith("[]")) {
                    todas.add(prefijo + p.substring(0, p.length() - 2));
                }
                prefijo.append(p);
                todas.add(prefijo.toString());
            }
        }
        return Collections.unmodifiableSet(todas);
    }

    /** Recorre el árbol armando cada ruta del MT ({@code []} en las listas) y guarda su traducción por {@link #recorrer}. */
    private static void juntarSalidas(Map<String, Nodo> hijos, String mt, Set<String> salidas) {
        for (Map.Entry<String, Nodo> e : hijos.entrySet()) {
            String ruta = (mt.isEmpty() ? "" : mt + ".") + e.getKey() + (e.getValue().lista() ? "[]" : "");
            String traducida = recorrer(ruta);
            if (traducida != null) {
                salidas.add(traducida);
            }
            juntarSalidas(e.getValue().hijos(), ruta, salidas);
        }
    }

    private static String recorrer(String ruta) {
        String[] segmentos = ruta.split("\\.", -1);
        List<String> salida = new ArrayList<>();
        Map<String, Nodo> actual = RAIZ;
        for (int s = 0; s < segmentos.length; s++) {
            String segmento = segmentos[s];
            boolean ultimo = s == segmentos.length - 1;
            String nombre = segmento;
            String indice = null;
            int abre = segmento.indexOf('[');
            if (abre >= 0) {
                if (!segmento.endsWith("]")) {
                    return null;
                }
                nombre = segmento.substring(0, abre);
                indice = segmento.substring(abre + 1, segmento.length() - 1);
                if (!indice.isEmpty() && !Valores.soloDigitos(indice)) {
                    return null;
                }
            }
            Nodo nodo = actual.get(nombre);
            if (nodo == null || (indice != null && !nodo.lista())) {
                return null;
            }
            if (nodo.absoluta()) {
                salida.clear();
            }
            String aporte = ultimo && nodo.alFinal() != null ? nodo.alFinal() : nodo.nombre();
            if (nodo.lista() && indice != null && !(ultimo && indice.isEmpty())) {
                aporte = aporte + "[" + indice + "]";
            }
            if (!aporte.isEmpty()) {
                salida.add(aporte);
            }
            if (ultimo && !nodo.terminal()) {
                return null;
            }
            actual = nodo.hijos();
        }
        return salida.isEmpty() ? null : String.join(".", salida);
    }

    // ------------------------------------------------------------------ la tabla

    private static Armado raiz() {
        Armado raiz = new Armado("", false, false);
        raiz.dato("dFecFirma", "fechaFirma");
        raiz.dato("dSisFact", "sistemaFacturacion");

        Armado ope = raiz.grupo("gOpeDE", "", false);
        ope.dato("iTipEmi", "tipoEmision");
        ope.dato("dCodSeg", "codigoSeguridad");
        ope.dato("dInfoEmi", "infoEmisor");
        ope.dato("dInfoFisc", "infoFisco");

        Armado timb = raiz.grupo("gTimb", "", false);
        timb.dato("iTiDE", "tipoDocumento");
        timb.dato("dNumTim", "numeroTimbrado");
        timb.dato("dEst", "establecimiento");
        timb.dato("dPunExp", "punto");
        timb.dato("dNumDoc", "numero");
        timb.dato("dSerieNum", "serie");
        timb.dato("dFeIniT", "inicioTimbrado");

        Armado gral = raiz.grupo("gDatGralOpe", "", false);
        gral.dato("dFeEmiDE", "fechaEmision");
        Armado com = gral.grupo("gOpeCom", "", false);
        com.dato("iTipTra", "tipoTransaccion");
        com.dato("iTImp", "tipoImpuesto");
        com.dato("cMoneOpe", "moneda");
        com.dato("dCondTiCam", "tipoCambio");
        com.dato("dTiCam", "tipoCambio");
        com.dato("iCondAnt", "condicionAnticipo");
        emisor(gral.grupo("gEmis", "emisor", true));
        receptor(gral.grupo("gDatRec", "receptor", true));

        Armado dtip = raiz.grupo("gDtipDE", "", false);
        Armado fe = dtip.grupo("gCamFE", "", false);
        fe.dato("iIndPres", "indicadorPresencia");
        fe.dato("dDesIndPres", "descripcionPresencia");
        fe.dato("dFecEmNR", "fechaEmisionRemision");
        dtip.grupo("gCamNCDE", "", false).dato("iMotEmi", "motivo");
        Armado nre = dtip.grupo("gCamNRE", "", false);
        nre.dato("iMotEmiNR", "motivoTraslado");
        nre.dato("dDesMotEmiNR", "descripcionMotivoTraslado");
        nre.dato("iRespEmiNR", "responsableEmision");
        nre.dato("dKmR", "kilometros");
        nre.dato("dFecEm", "fechaFactura");
        vendedor(dtip.grupo("gCamAE", "vendedor", true));
        Armado cond = dtip.grupo("gCamCond", "", true);
        cond.alFinal = "condicion";
        cond.dato("iCondOpe", "condicion");
        pago(cond.lista("gPaConEIni", "pagos"));
        credito(cond.grupo("gPagCred", "credito", true));
        item(dtip.lista("gCamItem", "items"));
        transporte(dtip.grupo("gTransp", "transporte", true));

        raiz.grupo("gTotSub", "", false).dato("dComi", "comision");
        documentoAsociado(raiz.lista("gCamDEAsoc", "documentosAsociados"));
        return raiz;
    }

    private static void emisor(Armado e) {
        e.dato("dRucEm", "ruc");
        e.dato("dDVEmi", "dv");
        e.dato("iTipCont", "tipoContribuyente");
        e.dato("cTipReg", "tipoRegimen");
        e.dato("dNomEmi", "razonSocial");
        e.dato("dNomFanEmi", "nombreFantasia");
        e.dato("dDirEmi", "direccion");
        e.dato("dNumCas", "numeroCasa");
        e.dato("dCompDir1", "complementoDireccion1");
        e.dato("dCompDir2", "complementoDireccion2");
        ubicacion(e, "Emi");
        e.dato("dTelEmi", "telefono");
        e.dato("dEmailE", "email");
        e.dato("dDenSuc", "sucursal");
        Armado act = e.lista("gActEco", "actividades");
        act.dato("cActEco", "codigo");
        act.dato("dDesActEco", "descripcion");
    }

    private static void receptor(Armado r) {
        r.dato("iNatRec", "");
        r.dato("iTiOpe", "tipoOperacion");
        r.dato("cPaisRec", "pais");
        r.dato("iTiContRec", "tipoContribuyente");
        r.dato("dRucRec", "ruc");
        r.dato("dDVRec", "dv");
        r.dato("iTipIDRec", "tipoDocumento");
        r.dato("dDTipIDRec", "descripcionTipoDocumento");
        r.dato("dNumIDRec", "numeroDocumento");
        r.dato("dNomRec", "razonSocial");
        r.dato("dNomFanRec", "nombreFantasia");
        r.dato("dDirRec", "direccion");
        r.dato("dNumCasRec", "numeroCasa");
        ubicacion(r, "Rec");
        r.dato("dTelRec", "telefono");
        r.dato("dCelRec", "celular");
        r.dato("dEmailRec", "email");
        r.dato("dCodCliente", "codigoCliente");
    }

    /** Los cinco datos de la ubicación con el sufijo del grupo ({@code cDepEmi}, {@code dDesCiuRec}…). */
    private static void ubicacion(Armado n, String sufijo) {
        ubicacion(n, sufijo, "ubicacion");
    }

    /** Los cinco datos de una ubicación con el sufijo del grupo y el nombre del objeto en la entrada. */
    private static void ubicacion(Armado n, String sufijo, String objeto) {
        n.dato("cDep" + sufijo, objeto + ".departamento");
        n.dato("cDis" + sufijo, objeto + ".distrito");
        n.dato("dDesDis" + sufijo, objeto + ".descripcionDistrito");
        n.dato("cCiu" + sufijo, objeto + ".ciudad");
        n.dato("dDesCiu" + sufijo, objeto + ".descripcionCiudad");
    }

    private static void vendedor(Armado v) {
        v.dato("iNatVen", "");
        v.dato("iTipIDVen", "tipoDocumento");
        v.dato("dNumIDVen", "numeroDocumento");
        v.dato("dNomVen", "nombre");
        v.dato("dDirVen", "direccion");
        v.dato("dNumCasVen", "numeroCasa");
        ubicacion(v, "Ven");
        v.dato("dDirProv", "direccionTransaccion");
        ubicacion(v, "Prov", "ubicacionTransaccion");
    }

    private static void transporte(Armado t) {
        t.dato("iTipTrans", "tipo");
        t.dato("iModTrans", "modalidad");
        t.dato("iRespFlete", "responsableFlete");
        t.dato("cCondNeg", "condicionNegociacion");
        t.dato("dNuManif", "numeroManifiesto");
        t.dato("dNuDespImp", "numeroDespacho");
        t.dato("dIniTras", "inicioTraslado");
        t.dato("dFinTras", "finTraslado");
        t.dato("cPaisDest", "paisDestino");
        local(t.grupo("gCamSal", "salida", true), "Sal");
        local(t.lista("gCamEnt", "entregas"), "Ent");
        Armado veh = t.lista("gVehTras", "vehiculos");
        veh.dato("dTiVehTras", "tipo");
        veh.dato("dMarVeh", "marca");
        veh.dato("dTipIdenVeh", "tipoIdentificacion");
        veh.dato("dNroIDVeh", "identificacion");
        veh.dato("dAdicVeh", "datosAdicionales");
        veh.dato("dNroMatVeh", "matricula");
        veh.dato("dNroVuelo", "numeroVuelo");
        Armado tr = t.grupo("gCamTrans", "transportista", true);
        tr.dato("iNatTrans", "");
        tr.dato("dNomTrans", "nombre");
        tr.dato("dRucTrans", "ruc");
        tr.dato("dDVTrans", "dv");
        tr.dato("iTipIDTrans", "tipoDocumento");
        tr.dato("dNumIDTrans", "numeroDocumento");
        tr.dato("cNacTrans", "nacionalidad");
        tr.dato("dDomFisc", "domicilioFiscal");
        tr.dato("dNumIDChof", "documentoChofer");
        tr.dato("dNomChof", "nombreChofer");
        tr.dato("dDirChof", "direccionChofer");
        tr.dato("dNombAg", "nombreAgente");
        tr.dato("dRucAg", "rucAgente");
        tr.dato("dDVAg", "dvAgente");
        tr.dato("dDirAge", "direccionAgente");
    }

    /** Un local de salida ({@code Sal}) o de entrega ({@code Ent}). */
    private static void local(Armado l, String sufijo) {
        l.dato("dDirLoc" + sufijo, "direccion");
        l.dato("dNumCas" + sufijo, "numeroCasa");
        l.dato("dComp1" + sufijo, "complementoDireccion1");
        l.dato("dComp2" + sufijo, "complementoDireccion2");
        ubicacion(l, sufijo);
        l.dato("dTel" + sufijo, "telefono");
    }

    private static void pago(Armado p) {
        p.dato("iTiPago", "tipo");
        p.dato("dDesTiPag", "descripcion");
        p.dato("dMonTiPag", "monto");
        p.dato("cMoneTiPag", "moneda");
        p.dato("dTiCamTiPag", "tipoCambio");
        Armado t = p.grupo("gPagTarCD", "tarjeta", true);
        t.dato("iDenTarj", "denominacion");
        t.dato("dDesDenTarj", "descripcionDenominacion");
        t.dato("dRSProTar", "razonSocialProcesadora");
        t.dato("dRUCProTar", "rucProcesadora");
        t.dato("dDVProTar", "dvProcesadora");
        t.dato("iForProPa", "formaProcesamiento");
        t.dato("dCodAuOpe", "codigoAutorizacion");
        t.dato("dNomTit", "titular");
        t.dato("dNumTarj", "ultimosDigitos");
        Armado c = p.grupo("gPagCheq", "cheque", true);
        c.dato("dNumCheq", "numero");
        c.dato("dBcoEmi", "banco");
    }

    private static void credito(Armado c) {
        c.dato("iCondCred", "");
        c.dato("dPlazoCre", "plazo");
        c.dato("dCuotas", "cantidadCuotas");
        c.dato("dMonEnt", "entregaInicial");
        Armado cuotas = c.lista("gCuotas", "cuotas");
        cuotas.dato("dMonCuota", "monto");
        cuotas.dato("dVencCuo", "vencimiento");
        cuotas.dato("cMoneCuo", "credito.monedaCuotas").absoluta = true;
    }

    private static void item(Armado i) {
        i.dato("dCodInt", "codigo");
        i.dato("dDesProSer", "descripcion");
        i.dato("cUniMed", "unidadMedida");
        i.dato("dCantProSer", "cantidad");
        i.dato("dParAranc", "partidaArancelaria");
        i.dato("dNCM", "ncm");
        i.dato("dGtin", "gtin");
        i.dato("dGtinPq", "gtinPaquete");
        i.dato("cPaisOrig", "paisOrigen");
        i.dato("dInfItem", "info");
        i.dato("cRelMerc", "relevanciaMercaderia");
        i.dato("dCanQuiMer", "cantidadQuiebraMerma");
        i.dato("dPorQuiMer", "porcentajeQuiebraMerma");
        i.dato("dCDCAnticipo", "cdcAnticipo");
        Armado valor = i.grupo("gValorItem", "", true);
        valor.alFinal = "precioUnitario";
        valor.dato("dPUniProSer", "precioUnitario");
        valor.dato("dTiCamIt", "tipoCambio");
        Armado resta = valor.grupo("gValorRestaItem", "", false);
        resta.dato("dDescItem", "descuento");
        resta.dato("dDescGloItem", "descuentoGlobal");
        resta.dato("dAntPreUniIt", "anticipo");
        resta.dato("dAntGloPreUniIt", "anticipoGlobal");
        Armado iva = i.grupo("gCamIVA", "", true);
        iva.alFinal = "afectacionIva";
        iva.dato("iAfecIVA", "afectacionIva");
        iva.dato("dTasaIVA", "tasaIva");
        iva.dato("dPropIVA", "proporcionIva");
    }

    private static void documentoAsociado(Armado d) {
        d.dato("iTipDocAso", "");
        d.dato("dCdCDERef", "cdc");
        d.dato("dNTimDI", "timbrado");
        d.dato("dEstDocAso", "establecimiento");
        d.dato("dPExpDocAso", "punto");
        d.dato("dNumDocAso", "numero");
        d.dato("iTipoDocAso", "tipoDocumentoImpreso");
        d.dato("dFecEmiDI", "fecha");
        d.dato("iTipCons", "tipoConstancia");
        d.dato("dNumCons", "numeroConstancia");
        d.dato("dNumControl", "numeroControl");
    }
}
