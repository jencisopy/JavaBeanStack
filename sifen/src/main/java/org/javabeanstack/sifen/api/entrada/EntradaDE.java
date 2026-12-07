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
package org.javabeanstack.sifen.api.entrada;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.javabeanstack.sifen.Provisional;
import org.javabeanstack.sifen.core.types.CMondT;
import org.javabeanstack.sifen.core.types.TTiDE;
import org.javabeanstack.sifen.core.types.TTImp;
import org.javabeanstack.sifen.core.types.TTipEmi;
import org.javabeanstack.sifen.core.types.TTipTra;
import org.javabeanstack.sifen.core.types.TiCondAnt;
import org.javabeanstack.sifen.core.types.TiIndPres;
import org.javabeanstack.sifen.core.types.TiMotEmi;
import org.javabeanstack.sifen.core.types.TiMotivTras;
import org.javabeanstack.sifen.core.types.TiRespEmiNR;

/**
 * Un documento electrónico en la entrada neutra de {@code jbs-sifen}: timbrado, numeración, fechas,
 * moneda, emisor, receptor, ítems, condición de pago, datos propios del tipo de documento y documentos asociados.
 * La aplicación lo arma sin tocar el grafo {@code Tg*} y el cliente lo convierte al {@code DocumentoElectronico} de
 * siempre.
 *
 * <p>Inmutable y apto para compartir entre hilos. Se arma con una fábrica por tipo de documento, que fija
 * {@code iTiDE} y el grupo propio ({@link #factura()}, {@link #autofactura()}, {@link #notaCredito()},
 * {@link #notaDebito()}, {@link #notaRemision()}), y su {@link Builder}: un solo <i>builder</i> para los cinco tipos
 * (D15). Un dato que no corresponde al tipo de documento se carga igual y lo informa la validación (S13, DA14): el
 * conversor crea su grupo si se cargó alguno de sus datos (un valor no admitido solo no lo crea: lo informa la
 * validación como valor no admitido); los datos de la remisión fuera de ella dan el error E500a, y
 * los de la factura, la autofactura o las notas fuera de su tipo dan los avisos E010a, E300a y E400a, que dejan la
 * entrada válida y no salen en el XML: hay que revisar {@code EntradaValidada.getAvisos()}. La nota de crédito o de
 * débito se puede empezar desde la factura que corrige
 * ({@link #notaCredito(EntradaDE, String)}, {@link #notaDebito(EntradaDE, String)}; D20, D33).</p>
 *
 * <p>{@link Builder#build()} no valida ni lanza por contenido: aplica las normalizaciones (D12), pone los valores por
 * omisión (D40) y resuelve las cuotas generadas (D34). Los getters devuelven lo que va a ir al XML: lo cargado, ya
 * normalizado, o su valor por omisión. Lo que calcula la librería (totales, IVA, CDC, QR, descripciones, la fecha de
 * firma que pone {@code sign}) no está en los getters. Un dato que no se puede cargar en el modelo queda en
 * {@link #getValoresNoAdmitidos()} (D26) y la validación lo informa.</p>
 *
 * <p><b>Nota de remisión</b> (D42, DA1). En la remisión no se aplican los valores por omisión del tipo de impuesto ni
 * del redondeo ({@link #getTipoImpuesto()} y {@link #getRedondeoSedeco()} quedan {@code null} si no se cargan), y cada
 * ítem que no trae ninguno de los tres datos de la relevancia de la mercadería recibe «sin tolerancia»: 1 (tolerancia
 * de quiebra), 0 y 0, que {@link #getItems()} muestra. Si el ítem trae alguno, no se completa nada y lo que falte lo
 * informa la validación (E715, E717).</p>
 *
 * <p><b>Código de seguridad.</b> Si no se carga con {@code codigoSeguridad(...)}, {@code build()} genera uno al azar
 * una vez y queda en la entrada: convertir varias veces la misma entrada da el mismo CDC, pero dos {@code build()}
 * sin {@code codigoSeguridad(...)} dan entradas con códigos distintos (y otro CDC).</p>
 *
 * <p><b>Objetos leídos de otra entrada.</b> {@link #getItems()}, {@link #getPagos()} y {@link #getCredito()}
 * devuelven las instancias resueltas por {@code build()}, con los valores por omisión, que viajan como cargados si se
 * las pasa a otra entrada: la relevancia de la mercadería de una remisión llega así a una factura, donde JBS-E-75 la
 * prohíbe (M1-24). Su {@code toString} muestra el tipo de documento, la numeración, la fecha de emisión, la
 * moneda y la cantidad de ítems, sin datos de personas.</p>
 */
@Provisional
public final class EntradaDE {
    private static final Logger LOGGER = LogManager.getLogger(EntradaDE.class);
    /** Sistema de facturación por omisión ({@code dSisFact} = 1, D40). */
    private static final int SISTEMA_FACTURACION = 1;
    /** Largo del establecimiento y del punto de expedición ({@code dEst}, {@code dPunExp}). */
    private static final int LARGO_ESTABLECIMIENTO = 3;
    /** Largo del número del documento ({@code dNumDoc}). */
    private static final int LARGO_NUMERO = 7;

    /** Condición de la operación cargada en el <i>builder</i>. */
    private enum Condicion {
        CONTADO, CONTADO_EFECTIVO, CREDITO
    }

    private final TTiDE tipoDocumento;
    private final Integer numeroTimbrado;
    private final LocalDate inicioTimbrado;
    private final String establecimiento;
    private final String punto;
    private final String numero;
    private final String serie;
    private final LocalDateTime fechaEmision;
    private final TTipEmi tipoEmision;
    private final String codigoSeguridad;
    private final String infoEmisor;
    private final String infoFisco;
    private final LocalDateTime fechaFirma;
    private final Integer sistemaFacturacion;
    private final TTipTra tipoTransaccion;
    private final TTImp tipoImpuesto;
    private final CMondT moneda;
    private final BigDecimal tipoCambio;
    private final boolean tipoCambioPorItem;
    private final TiCondAnt condicionAnticipo;
    private final Emisor emisor;
    private final Receptor receptor;
    private final TiIndPres indicadorPresencia;
    private final String descripcionPresencia;
    private final LocalDate fechaEmisionRemision;
    private final TiMotEmi motivo;
    private final List<Item> items;
    private final Condicion condicion;
    private final List<Pago> pagos;
    private final Credito credito;
    private final List<DocumentoAsociado> documentosAsociados;
    private final Boolean redondeoSedeco;
    private final BigDecimal comision;
    private final TiMotivTras motivoTraslado;
    private final String descripcionMotivoTraslado;
    private final TiRespEmiNR responsableEmision;
    private final Integer kilometros;
    private final LocalDate fechaFactura;
    private final Transporte transporte;
    private final Vendedor vendedor;
    private final Map<String, String> noAdmitidos;
    /** Los valores no admitidos propios de la entrada, sin los de sus objetos: para volver a reunirlos en la copia. */
    private final Map<String, String> noAdmitidosPropios;
    /** Lo que hizo el gestor de eventos; fuera de {@code equals}, {@code hashCode} y {@code toString} (D46). */
    private final List<Ajuste> ajustes;

    private EntradaDE(Builder b) {
        Carga c = b.carga;
        boolean remision = b.tipoDocumento == TTiDE.NOTA_DE_REMISION_ELECTRONICA;
        this.tipoDocumento = b.tipoDocumento;
        this.numeroTimbrado = b.numeroTimbrado;
        this.inicioTimbrado = b.inicioTimbrado;
        this.establecimiento = b.establecimiento;
        this.punto = b.punto;
        this.numero = b.numero;
        this.serie = b.serie;
        this.fechaEmision = b.fechaEmision;
        this.tipoEmision = b.tipoEmision == null && !c.esNoAdmitido("tipoEmision") ? TTipEmi.NORMAL : b.tipoEmision;
        this.codigoSeguridad = b.codigoSeguridad == null ? Valores.codigoSeguridad() : b.codigoSeguridad;
        this.infoEmisor = b.infoEmisor;
        this.infoFisco = b.infoFisco;
        this.fechaFirma = b.fechaFirma;
        this.sistemaFacturacion = b.sistemaFacturacion == null && !c.esNoAdmitido("sistemaFacturacion")
                ? Integer.valueOf(SISTEMA_FACTURACION) : b.sistemaFacturacion;
        this.tipoTransaccion = b.tipoTransaccion;
        // DA1: en la remisión no hay gOpeCom por omisión, así que tampoco iTImp por omisión
        this.tipoImpuesto = !remision && b.tipoImpuesto == null && !c.esNoAdmitido("tipoImpuesto") ? TTImp.IVA
                : b.tipoImpuesto;
        this.moneda = b.moneda;
        this.tipoCambio = b.tipoCambio;
        this.tipoCambioPorItem = b.tipoCambioPorItem;
        this.condicionAnticipo = b.condicionAnticipo;
        this.emisor = b.emisor;
        this.receptor = b.receptor;
        this.indicadorPresencia = b.indicadorPresencia;
        this.descripcionPresencia = b.descripcionPresencia;
        this.fechaEmisionRemision = b.fechaEmisionRemision;
        this.motivo = b.motivo;
        this.items = Valores.lista(remision ? conRelevanciaPorOmision(b.items) : b.items);
        this.condicion = b.condicion;
        List<Pago> resueltos = new ArrayList<>(b.pagos.size());
        for (Pago p : b.pagos) {
            resueltos.add(p.conMoneda(b.moneda));
        }
        this.pagos = Valores.lista(resueltos);
        this.credito = b.credito == null ? null : b.credito.conCuotasGeneradas(b.moneda);
        this.documentosAsociados = Valores.lista(b.documentosAsociados);
        // DA1: en la remisión no hay gTotSub por omisión, así que tampoco redondeo por omisión
        this.redondeoSedeco = !remision && b.redondeoSedeco == null ? Boolean.TRUE : b.redondeoSedeco;
        this.comision = b.comision;
        this.motivoTraslado = b.motivoTraslado;
        this.descripcionMotivoTraslado = b.descripcionMotivoTraslado;
        this.responsableEmision = b.responsableEmision;
        this.kilometros = b.kilometros;
        this.fechaFactura = b.fechaFactura;
        this.transporte = b.transporte;
        this.vendedor = b.vendedor;
        this.noAdmitidosPropios = Valores.mapa(c.mapa());
        this.noAdmitidos = Valores.mapa(reunirNoAdmitidos(noAdmitidosPropios));
        this.ajustes = List.of();
    }

    /**
     * Entrada final del gestor de eventos (diseño, «Orden dentro de {@code build()}», paso 5): copia la del paso 1 sin
     * recalcular nada (el código de seguridad, los ítems, los pagos y el crédito ya resueltos), con los objetos que
     * rearmó el gestor y sus ajustes, y vuelve a reunir los valores no admitidos.
     */
    private EntradaDE(EntradaDE o, String infoEmisor, Emisor emisor, Receptor receptor, Transporte transporte,
            List<Ajuste> ajustes) {
        this.tipoDocumento = o.tipoDocumento;
        this.numeroTimbrado = o.numeroTimbrado;
        this.inicioTimbrado = o.inicioTimbrado;
        this.establecimiento = o.establecimiento;
        this.punto = o.punto;
        this.numero = o.numero;
        this.serie = o.serie;
        this.fechaEmision = o.fechaEmision;
        this.tipoEmision = o.tipoEmision;
        this.codigoSeguridad = o.codigoSeguridad;
        this.infoEmisor = infoEmisor;
        this.infoFisco = o.infoFisco;
        this.fechaFirma = o.fechaFirma;
        this.sistemaFacturacion = o.sistemaFacturacion;
        this.tipoTransaccion = o.tipoTransaccion;
        this.tipoImpuesto = o.tipoImpuesto;
        this.moneda = o.moneda;
        this.tipoCambio = o.tipoCambio;
        this.tipoCambioPorItem = o.tipoCambioPorItem;
        this.condicionAnticipo = o.condicionAnticipo;
        this.emisor = emisor;
        this.receptor = receptor;
        this.indicadorPresencia = o.indicadorPresencia;
        this.descripcionPresencia = o.descripcionPresencia;
        this.fechaEmisionRemision = o.fechaEmisionRemision;
        this.motivo = o.motivo;
        this.items = o.items;
        this.condicion = o.condicion;
        this.pagos = o.pagos;
        this.credito = o.credito;
        this.documentosAsociados = o.documentosAsociados;
        this.redondeoSedeco = o.redondeoSedeco;
        this.comision = o.comision;
        this.motivoTraslado = o.motivoTraslado;
        this.descripcionMotivoTraslado = o.descripcionMotivoTraslado;
        this.responsableEmision = o.responsableEmision;
        this.kilometros = o.kilometros;
        this.fechaFactura = o.fechaFactura;
        this.transporte = transporte;
        this.vendedor = o.vendedor;
        this.noAdmitidosPropios = o.noAdmitidosPropios;
        this.noAdmitidos = Valores.mapa(reunirNoAdmitidos(noAdmitidosPropios));
        this.ajustes = List.copyOf(ajustes);
    }

    /**
     * Pasos 2 a 5 del gestor de eventos sobre esta entrada, que es la del paso 1 (diseño, «Orden dentro de
     * {@code build()}»): {@code beforeBuild}, cierre de la vista con copia de lo escrito, aplicación sobre instancias
     * nuevas y entrada final por copia. Si el gestor lanza, se descarta todo y queda un único ajuste
     * {@code GESTOR_FALLIDO} (D47).
     */
    private EntradaDE conGestor(IGestorEntrada gestor, PoliticaEntrada politica) {
        VistaEntrada vista = new VistaEntrada(this, politica);
        boolean termino = false;
        try {
            gestor.beforeBuild(vista);
            termino = true;
        } catch (Exception e) {
            vista.descartar();
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();   // se atrapa, pero el hilo conserva la marca de interrupción
            }
            LOGGER.warn("El gestor de eventos de la entrada {} lanzó {}: se descartan sus cambios (GESTOR_FALLIDO).",
                    gestor.getClass().getName(), e.getClass().getName());
            LOGGER.debug("Detalle de la excepción del gestor de eventos de la entrada.", e);
            return new EntradaDE(this, infoEmisor, emisor, receptor, transporte, List.of(Ajuste.fallido(e)));
        } finally {
            if (!termino) {
                vista.descartar();   // también ante un Error, que no se atrapa: la vista queda cerrada
            }
        }
        VistaEntrada.Escritura escrito = vista.cerrar();
        if (escrito.ajustes().isEmpty()) {
            return this;
        }
        String info = infoEmisor;
        Emisor em = emisor;
        Receptor re = receptor;
        Transporte tr = transporte;
        for (Map.Entry<String, Object> c : escrito.cambios().entrySet()) {
            String ruta = c.getKey();
            Object v = c.getValue();
            switch (Techo.forma(ruta)) {
                case "infoEmisor" -> info = (String) v;
                case "emisor.nombreFantasia" -> em = em.conNombreFantasia((String) v);
                case "emisor.complementoDireccion1" -> em = em.conComplementoDireccion1((String) v);
                case "emisor.complementoDireccion2" -> em = em.conComplementoDireccion2((String) v);
                case "emisor.sucursal" -> em = em.conSucursal((String) v);
                case "receptor.nombreFantasia" -> re = re.conNombreFantasia((String) v);
                case "receptor.direccion" -> re = re.conDireccion((String) v);
                case "receptor.numeroCasa" -> re = re.conNumeroCasa((Integer) v);
                case "receptor.ubicacion" -> re = re.conUbicacion((Ubicacion) v);
                case "receptor.telefono" -> re = re.conTelefono((String) v);
                case "receptor.celular" -> re = re.conCelular((String) v);
                case "receptor.email" -> re = re.conEmail((String) v);
                case "receptor.codigoCliente" -> re = re.conCodigoCliente((String) v);
                case "transporte.salida.telefono" -> tr = tr.conSalida(tr.getSalida().conTelefono((String) v));
                case "transporte.entregas[].telefono" -> {
                    int i = Techo.indice(ruta);
                    tr = tr.conEntrega(i, tr.getEntregas().get(i).conTelefono((String) v));
                }
                default -> {
                    // inalcanzable: la vista solo aplica rutas del techo, y cada una tiene su caso
                }
            }
        }
        return new EntradaDE(this, info, em, re, tr, escrito.ajustes());
    }

    /**
     * Los ítems de la remisión con la relevancia de la mercadería «sin tolerancia» en los que no traen ninguno de los
     * tres datos (D42): instancias nuevas; los ítems cargados no cambian.
     */
    private static List<Item> conRelevanciaPorOmision(List<Item> cargados) {
        List<Item> resueltos = new ArrayList<>(cargados.size());
        for (Item i : cargados) {
            resueltos.add(i.conRelevanciaPorOmision());
        }
        return resueltos;
    }

    /** Los valores no admitidos de la entrada y de todos sus objetos, con la ruta completa (D26). */
    private Map<String, String> reunirNoAdmitidos(Map<String, String> propios) {
        Map<String, String> todos = new LinkedHashMap<>(propios);
        if (emisor != null) {
            Valores.conPrefijo(todos, "emisor", emisor.getValoresNoAdmitidos());
        }
        if (receptor != null) {
            Valores.conPrefijo(todos, "receptor", receptor.getValoresNoAdmitidos());
        }
        for (int i = 0; i < items.size(); i++) {
            Valores.conPrefijo(todos, "items[" + i + "]", items.get(i).getValoresNoAdmitidos());
        }
        for (int i = 0; i < pagos.size(); i++) {
            Valores.conPrefijo(todos, "pagos[" + i + "]", pagos.get(i).getValoresNoAdmitidos());
        }
        if (credito != null) {
            Valores.conPrefijo(todos, "credito", credito.getValoresNoAdmitidos());
        }
        for (int i = 0; i < documentosAsociados.size(); i++) {
            Valores.conPrefijo(todos, "documentosAsociados[" + i + "]", documentosAsociados.get(i).getValoresNoAdmitidos());
        }
        if (transporte != null) {
            Valores.conPrefijo(todos, "transporte", transporte.getValoresNoAdmitidos());
        }
        if (vendedor != null) {
            Valores.conPrefijo(todos, "vendedor", vendedor.getValoresNoAdmitidos());
        }
        return todos;
    }

    /**
     * Empieza una factura electrónica ({@code iTiDE} = 1, con {@code gCamFE}).
     *
     * @return el <i>builder</i>.
     */
    public static Builder factura() {
        return new Builder(TTiDE.FACTURA_ELECTRONICA);
    }

    /**
     * Empieza una autofactura electrónica ({@code iTiDE} = 4, con {@code gCamAE}). El vendedor y el lugar de la
     * transacción van con {@link Builder#vendedor(Vendedor)}; el receptor es el propio emisor y lo carga la aplicación
     * con {@code Receptor.contribuyente(...)}, y la constancia va con {@code DocumentoAsociado.constancia(...)} (D17).
     *
     * @return el <i>builder</i>.
     */
    public static Builder autofactura() {
        return new Builder(TTiDE.AUTOFACTURA_ELECTRONICA);
    }

    /**
     * Empieza una nota de crédito electrónica ({@code iTiDE} = 5, con {@code gCamNCDE}).
     *
     * @return el <i>builder</i>.
     */
    public static Builder notaCredito() {
        return new Builder(TTiDE.NOTA_DE_CREDITO_ELECTRONICA);
    }

    /**
     * Empieza una nota de débito electrónica ({@code iTiDE} = 6, con {@code gCamNCDE}).
     *
     * @return el <i>builder</i>.
     */
    public static Builder notaDebito() {
        return new Builder(TTiDE.NOTA_DE_DEBITO_ELECTRONICA);
    }

    /**
     * Empieza una nota de remisión electrónica ({@code iTiDE} = 7, con {@code gCamNRE}). Sin {@code gOpeCom} ni
     * {@code gTotSub}, salvo que se cargue alguno de sus datos (S3, S4); el transporte va con
     * {@link Builder#transporte(Transporte)}. {@code build()} no pone el tipo de impuesto ni el redondeo por omisión
     * (DA1) y completa la relevancia de la mercadería de los ítems que no traen ninguno de sus tres datos (D42).
     *
     * @return el <i>builder</i>.
     */
    public static Builder notaRemision() {
        return new Builder(TTiDE.NOTA_DE_REMISION_ELECTRONICA);
    }

    /**
     * Empieza una nota de crédito desde la factura que corrige (D20, D33). Copia el emisor, el receptor, el tipo de
     * impuesto, la moneda y el tipo de cambio (global o la marca de cambio por ítem), y carga el documento asociado
     * electrónico con el CDC. No copia timbrado, numeración, fecha, motivo, pagos ni ítems: la nota total es
     * {@code notaCredito(factura, cdc).items(factura.getItems())}. También copia los valores no admitidos de
     * {@code moneda}, {@code tipoImpuesto} y {@code tipoCambio} (DA6): la nota no recibe {@code IVA} por omisión donde
     * la factura traía un código inválido. Todo se puede cambiar después: una carga válida posterior en el
     * <i>builder</i> borra el valor no admitido copiado.
     *
     * @param factura la entrada de la factura que se corrige.
     * @param cdc el CDC de la factura (de {@code SignedDocument.getCdc()}); nulo deja el documento asociado sin CDC.
     * @return el <i>builder</i> de la nota.
     * @throws IllegalArgumentException si {@code factura} es {@code null} (D43).
     */
    public static Builder notaCredito(EntradaDE factura, String cdc) {
        if (factura == null) {
            throw new IllegalArgumentException(mensajeFacturaNula("notaCredito"));
        }
        return notaCredito().desdeFactura(factura, cdc);
    }

    /**
     * Empieza una nota de débito desde la factura que corrige (D20, D33). Copia lo mismo que
     * {@link #notaCredito(EntradaDE, String)}, incluidos los valores no admitidos de {@code moneda},
     * {@code tipoImpuesto} y {@code tipoCambio} (DA6), que una carga válida posterior en el <i>builder</i> borra.
     *
     * @param factura la entrada de la factura que se corrige.
     * @param cdc el CDC de la factura (de {@code SignedDocument.getCdc()}); nulo deja el documento asociado sin CDC.
     * @return el <i>builder</i> de la nota.
     * @throws IllegalArgumentException si {@code factura} es {@code null} (D43).
     */
    public static Builder notaDebito(EntradaDE factura, String cdc) {
        if (factura == null) {
            throw new IllegalArgumentException(mensajeFacturaNula("notaDebito"));
        }
        return notaDebito().desdeFactura(factura, cdc);
    }

    /**
     * Traduce una ruta del MT (la de {@code ValidationError.getPath()}) a la de la entrada (diseño, «Tabla de rutas de
     * {@code pathOf}»): {@code gDtipDE.gCamItem[2].dCantProSer} es {@code items[2].cantidad}.
     *
     * <ul>
     *   <li>Los índices se conservan; {@code []} sin índice se conserva en medio de la ruta
     *       ({@code items[].cantidad}) y, al final, la ruta nombra la lista entera, sin corchetes ({@code items}).</li>
     *   <li>La ruta de un grupo que en la entrada es un objeto se traduce al objeto ({@code gDatGralOpe.gEmis} es
     *       {@code emisor}); la del dato que fija la fábrica, también ({@code gDatGralOpe.gDatRec.iNatRec} es
     *       {@code receptor}).</li>
     *   <li>Una ruta sin equivalente en la entrada (un envoltorio, una descripción que deriva la librería, un importe
     *       calculado, un grupo que se completa por {@code Tg*}) se devuelve igual.</li>
     * </ul>
     *
     * <p>Traduce los grupos de los cinco tipos de documento: los de la factura y las notas, la remisión
     * ({@code gDtipDE.gCamNRE.dKmR} es {@code kilometros}), el transporte ({@code gDtipDE.gTransp.gCamEnt[0].dDirLocEnt}
     * es {@code transporte.entregas[0].direccion}) y la autofactura ({@code gDtipDE.gCamAE.dNomVen} es
     * {@code vendedor.nombre}).</p>
     *
     * @param ruta la ruta del MT.
     * @return la ruta de la entrada, la misma si no tiene equivalente, o {@code null} si {@code ruta} es {@code null}.
     *         Nunca lanza.
     */
    public static String pathOf(String ruta) {
        return Rutas.traducir(ruta);
    }

    /** Mensaje de D43 para la factura nula, sin datos de personas. */
    private static String mensajeFacturaNula(String metodo) {
        return "EntradaDE." + metodo + ": el parámetro \"factura\" es nulo. Pase la EntradaDE de la factura que se "
                + "corrige; si no la tiene, use EntradaDE." + metodo + "() sin parámetros y cargue el emisor, el "
                + "receptor y el documento asociado.";
    }

    /**
     * Devuelve el tipo de documento ({@code iTiDE}), que fija la fábrica.
     *
     * @return el tipo de documento.
     */
    public TTiDE getTipoDocumento() {
        return tipoDocumento;
    }

    /**
     * Devuelve el número de timbrado ({@code dNumTim}).
     *
     * @return el número, o {@code null} si no se cargó.
     */
    public Integer getNumeroTimbrado() {
        return numeroTimbrado;
    }

    /**
     * Devuelve el inicio de vigencia del timbrado ({@code dFeIniT}).
     *
     * @return la fecha, o {@code null} si no se cargó.
     */
    public LocalDate getInicioTimbrado() {
        return inicioTimbrado;
    }

    /**
     * Devuelve el establecimiento ({@code dEst}), ya normalizado (N1).
     *
     * @return el establecimiento, o {@code null} si no se cargó.
     */
    public String getEstablecimiento() {
        return establecimiento;
    }

    /**
     * Devuelve el punto de expedición ({@code dPunExp}), ya normalizado (N1).
     *
     * @return el punto, o {@code null} si no se cargó.
     */
    public String getPunto() {
        return punto;
    }

    /**
     * Devuelve el número del documento ({@code dNumDoc}), ya normalizado (N1): {@code "0000001"}.
     *
     * @return el número, o {@code null} si no se cargó.
     */
    public String getNumero() {
        return numero;
    }

    /**
     * Devuelve la serie ({@code dSerieNum}).
     *
     * @return la serie, o {@code null} si no se cargó.
     */
    public String getSerie() {
        return serie;
    }

    /**
     * Devuelve la fecha de emisión ({@code dFeEmiDE}), en hora de Asunción y sin fracciones de segundo (N3).
     *
     * @return la fecha, o {@code null} si no se cargó o no es admitida.
     */
    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    /**
     * Devuelve el tipo de emisión ({@code iTipEmi}): el cargado o {@code NORMAL} (D40).
     *
     * @return el tipo, o {@code null} si se cargó un código no admitido.
     */
    public TTipEmi getTipoEmision() {
        return tipoEmision;
    }

    /**
     * Devuelve el código de seguridad ({@code dCodSeg}): el cargado o el que generó {@code build()} al azar, de nueve
     * dígitos (D40). Es el mismo en todas las conversiones de esta entrada.
     *
     * @return el código.
     */
    public String getCodigoSeguridad() {
        return codigoSeguridad;
    }

    /**
     * Devuelve la información de interés del emisor ({@code dInfoEmi}).
     *
     * @return el texto, o {@code null} si no se cargó.
     */
    public String getInfoEmisor() {
        return infoEmisor;
    }

    /**
     * Devuelve la información de interés del fisco ({@code dInfoFisc}).
     *
     * @return el texto, o {@code null} si no se cargó.
     */
    public String getInfoFisco() {
        return infoFisco;
    }

    /**
     * Devuelve la fecha de firma cargada ({@code dFecFirma}). Si no se cargó, la pone {@code sign} y no está acá.
     *
     * @return la fecha, o {@code null} si no se cargó o no es admitida.
     */
    public LocalDateTime getFechaFirma() {
        return fechaFirma;
    }

    /**
     * Devuelve el sistema de facturación ({@code dSisFact}): el cargado o 1 (D40).
     *
     * @return el código, o {@code null} si se cargó uno no admitido.
     */
    public Integer getSistemaFacturacion() {
        return sistemaFacturacion;
    }

    /**
     * Devuelve el tipo de transacción ({@code iTipTra}).
     *
     * @return el tipo, o {@code null} si no se cargó o no es admitido.
     */
    public TTipTra getTipoTransaccion() {
        return tipoTransaccion;
    }

    /**
     * Devuelve el tipo de impuesto afectado ({@code iTImp}): el cargado o {@code IVA} (D40). En la nota de remisión no
     * hay valor por omisión (DA1).
     *
     * @return el tipo, o {@code null} si se cargó un código no admitido o, en la remisión, si no se cargó.
     */
    public TTImp getTipoImpuesto() {
        return tipoImpuesto;
    }

    /**
     * Devuelve la moneda de la operación ({@code cMoneOpe}).
     *
     * @return la moneda, o {@code null} si no se cargó o no es admitida.
     */
    public CMondT getMoneda() {
        return moneda;
    }

    /**
     * Devuelve el tipo de cambio global ({@code dTiCam}).
     *
     * @return el tipo de cambio, o {@code null} si no se cargó o no es admitido.
     */
    public BigDecimal getTipoCambio() {
        return tipoCambio;
    }

    /**
     * Devuelve si el tipo de cambio va en cada ítem ({@code dCondTiCam} = 2).
     *
     * @return {@code true} después de {@code tipoCambioPorItem()}.
     */
    public boolean isTipoCambioPorItem() {
        return tipoCambioPorItem;
    }

    /**
     * Devuelve la condición del anticipo ({@code iCondAnt}).
     *
     * @return la condición, o {@code null} si no se cargó o no es admitida.
     */
    public TiCondAnt getCondicionAnticipo() {
        return condicionAnticipo;
    }

    /**
     * Devuelve el emisor ({@code gEmis}).
     *
     * @return el emisor, o {@code null} si no se cargó.
     */
    public Emisor getEmisor() {
        return emisor;
    }

    /**
     * Devuelve el receptor ({@code gDatRec}).
     *
     * @return el receptor, o {@code null} si no se cargó.
     */
    public Receptor getReceptor() {
        return receptor;
    }

    /**
     * Devuelve el indicador de presencia ({@code iIndPres}).
     *
     * @return el indicador, o {@code null} si no se cargó o no es admitido.
     */
    public TiIndPres getIndicadorPresencia() {
        return indicadorPresencia;
    }

    /**
     * Devuelve la descripción del indicador de presencia ({@code dDesIndPres}).
     *
     * @return la descripción, o {@code null} si no se cargó.
     */
    public String getDescripcionPresencia() {
        return descripcionPresencia;
    }

    /**
     * Devuelve la fecha futura de emisión de la nota de remisión ({@code dFecEmNR}, en la factura).
     *
     * @return la fecha, o {@code null} si no se cargó.
     */
    public LocalDate getFechaEmisionRemision() {
        return fechaEmisionRemision;
    }

    /**
     * Devuelve el motivo de emisión de la nota ({@code iMotEmi}).
     *
     * @return el motivo, o {@code null} si no se cargó o no es admitido.
     */
    public TiMotEmi getMotivo() {
        return motivo;
    }

    /**
     * Devuelve los ítems ({@code gCamItem}), en el orden de carga.
     *
     * @return una lista inmodificable; vacía si no hay ninguno.
     */
    public List<Item> getItems() {
        return items;
    }

    /**
     * Devuelve si la operación es al contado ({@code iCondOpe} = 1): después de {@code contado(...)} o
     * {@code contadoEfectivo()}.
     *
     * @return {@code true} si es al contado; {@code false} si es a crédito o no se cargó la condición.
     */
    public boolean isContado() {
        return condicion == Condicion.CONTADO || condicion == Condicion.CONTADO_EFECTIVO;
    }

    /**
     * Devuelve si la operación es al contado en efectivo por el total ({@code contadoEfectivo()}, D21): el pago lo
     * arma el conversor, con el monto que calcula la librería, y {@link #getPagos()} está vacía.
     *
     * @return {@code true} después de {@code contadoEfectivo()}.
     */
    public boolean isContadoEfectivo() {
        return condicion == Condicion.CONTADO_EFECTIVO;
    }

    /**
     * Devuelve si la operación es a crédito ({@code iCondOpe} = 2): después de {@code credito(...)}.
     *
     * @return {@code true} si es a crédito.
     */
    public boolean isCredito() {
        return condicion == Condicion.CREDITO;
    }

    /**
     * Devuelve los pagos del contado o de la entrega inicial ({@code gPaConEIni}), resueltos por {@code build()}: sin
     * moneda propia, con la de la operación (D40).
     *
     * @return una lista inmodificable; vacía si no hay ninguno o con {@code contadoEfectivo()}.
     */
    public List<Pago> getPagos() {
        return pagos;
    }

    /**
     * Devuelve el crédito ({@code gPagCred}), resuelto por {@code build()}: con las cuotas generadas, la moneda de las
     * cuotas y {@code dCuotas} (D34, D40).
     *
     * @return el crédito, o {@code null} si no se cargó.
     */
    public Credito getCredito() {
        return credito;
    }

    /**
     * Devuelve los documentos asociados ({@code gCamDEAsoc}), en el orden de carga.
     *
     * @return una lista inmodificable; vacía si no hay ninguno.
     */
    public List<DocumentoAsociado> getDocumentosAsociados() {
        return documentosAsociados;
    }

    /**
     * Devuelve si se aplica el redondeo de la librería ({@code TgTotSub.setRedondeo}): el cargado o {@code true}
     * (D40). En la nota de remisión no hay valor por omisión (DA1).
     *
     * @return el redondeo; {@code null} en la remisión si no se cargó.
     */
    public Boolean getRedondeoSedeco() {
        return redondeoSedeco;
    }

    /**
     * Devuelve la comisión ({@code dComi}).
     *
     * @return la comisión, o {@code null} si no se cargó o no es admitida.
     */
    public BigDecimal getComision() {
        return comision;
    }

    /**
     * Devuelve el motivo del traslado de la nota de remisión ({@code iMotEmiNR}).
     *
     * @return el motivo, o {@code null} si no se cargó o no es admitido.
     */
    public TiMotivTras getMotivoTraslado() {
        return motivoTraslado;
    }

    /**
     * Devuelve la descripción del motivo del traslado ({@code dDesMotEmiNR}).
     *
     * @return la descripción, o {@code null} si no se cargó.
     */
    public String getDescripcionMotivoTraslado() {
        return descripcionMotivoTraslado;
    }

    /**
     * Devuelve el responsable de la emisión de la nota de remisión ({@code iRespEmiNR}).
     *
     * @return el responsable, o {@code null} si no se cargó o no es admitido.
     */
    public TiRespEmiNR getResponsableEmision() {
        return responsableEmision;
    }

    /**
     * Devuelve los kilómetros estimados del recorrido ({@code dKmR}).
     *
     * @return los kilómetros, o {@code null} si no se cargaron.
     */
    public Integer getKilometros() {
        return kilometros;
    }

    /**
     * Devuelve la fecha estimada de la factura de la nota de remisión ({@code dFecEm}).
     *
     * @return la fecha, o {@code null} si no se cargó.
     */
    public LocalDate getFechaFactura() {
        return fechaFactura;
    }

    /**
     * Devuelve el transporte ({@code gTransp}): obligatorio en la remisión, opcional en la factura.
     *
     * @return el transporte, o {@code null} si no se cargó.
     */
    public Transporte getTransporte() {
        return transporte;
    }

    /**
     * Devuelve el vendedor y el lugar de la transacción de la autofactura ({@code gCamAE}).
     *
     * @return el vendedor, o {@code null} si no se cargó.
     */
    public Vendedor getVendedor() {
        return vendedor;
    }

    /**
     * Devuelve los valores no admitidos (D26) de la entrada y de todos sus objetos, con la ruta completa
     * ({@code moneda}, {@code items[2].unidadMedida}, {@code receptor.ubicacion.distrito},
     * {@code pagos[0].tarjeta.denominacion}, {@code transporte.entregas[0].numeroCasa}, {@code vendedor.tipoDocumento})
     * y el valor original. La validación los informa siempre como error.
     *
     * <p>El orden es fijo (I4-03): primero los propios de la entrada, en el orden de carga, y después los del emisor, el
     * receptor, los ítems, los pagos, el crédito, los documentos asociados, el transporte y el vendedor, cada uno en su
     * orden de carga. Es el orden en que {@code EntradaValidada.getErrores()} los informa.</p>
     *
     * @return un mapa inmodificable; vacío si no hay ninguno.
     */
    public Map<String, String> getValoresNoAdmitidos() {
        return noAdmitidos;
    }

    /**
     * Devuelve lo que hizo el gestor de eventos ({@code Builder.gestor(...)}, D46): un {@link Ajuste} por cada campo
     * que cambió ({@code ASIGNADO}, {@code MODIFICADO}, {@code VACIADO}), uno por cada escritura que no se pudo hacer
     * ({@code IGNORADO_NO_PERMITIDO}, con su motivo) o, si el gestor lanzó una excepción, un único
     * {@code GESTOR_FALLIDO}. Orden: las rutas por su primera escritura y, dentro de una ruta, primero lo aplicado.
     *
     * <p>Los ajustes no entran en {@code equals}, {@code hashCode} ni {@code toString}: dos entradas con los mismos
     * datos son iguales, haya pasado o no un gestor. Una entrada armada desde otra ({@code notaCredito(factura, cdc)})
     * no los hereda, ni hereda el gestor ni la política.</p>
     *
     * @return una lista inmodificable; vacía sin gestor o si el gestor no tocó nada.
     */
    public List<Ajuste> getAjustes() {
        return ajustes;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof EntradaDE)) {
            return false;
        }
        EntradaDE e = (EntradaDE) o;
        return tipoDocumento == e.tipoDocumento && Objects.equals(numeroTimbrado, e.numeroTimbrado)
                && Objects.equals(inicioTimbrado, e.inicioTimbrado) && Objects.equals(establecimiento, e.establecimiento)
                && Objects.equals(punto, e.punto) && Objects.equals(numero, e.numero) && Objects.equals(serie, e.serie)
                && Objects.equals(fechaEmision, e.fechaEmision) && tipoEmision == e.tipoEmision
                && Objects.equals(codigoSeguridad, e.codigoSeguridad) && Objects.equals(infoEmisor, e.infoEmisor)
                && Objects.equals(infoFisco, e.infoFisco) && Objects.equals(fechaFirma, e.fechaFirma)
                && Objects.equals(sistemaFacturacion, e.sistemaFacturacion) && tipoTransaccion == e.tipoTransaccion
                && tipoImpuesto == e.tipoImpuesto && moneda == e.moneda && Objects.equals(tipoCambio, e.tipoCambio)
                && tipoCambioPorItem == e.tipoCambioPorItem && condicionAnticipo == e.condicionAnticipo
                && Objects.equals(emisor, e.emisor) && Objects.equals(receptor, e.receptor)
                && indicadorPresencia == e.indicadorPresencia
                && Objects.equals(descripcionPresencia, e.descripcionPresencia)
                && Objects.equals(fechaEmisionRemision, e.fechaEmisionRemision) && motivo == e.motivo
                && items.equals(e.items) && condicion == e.condicion && pagos.equals(e.pagos)
                && Objects.equals(credito, e.credito) && documentosAsociados.equals(e.documentosAsociados)
                && Objects.equals(redondeoSedeco, e.redondeoSedeco) && Objects.equals(comision, e.comision)
                && motivoTraslado == e.motivoTraslado
                && Objects.equals(descripcionMotivoTraslado, e.descripcionMotivoTraslado)
                && responsableEmision == e.responsableEmision && Objects.equals(kilometros, e.kilometros)
                && Objects.equals(fechaFactura, e.fechaFactura) && Objects.equals(transporte, e.transporte)
                && Objects.equals(vendedor, e.vendedor) && noAdmitidos.equals(e.noAdmitidos);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tipoDocumento, numeroTimbrado, inicioTimbrado, establecimiento, punto, numero, serie,
                fechaEmision, tipoEmision, codigoSeguridad, infoEmisor, infoFisco, fechaFirma, sistemaFacturacion,
                tipoTransaccion, tipoImpuesto, moneda, tipoCambio, tipoCambioPorItem, condicionAnticipo, emisor,
                receptor, indicadorPresencia, descripcionPresencia, fechaEmisionRemision, motivo, items, condicion,
                pagos, credito, documentosAsociados, redondeoSedeco, comision, motivoTraslado, descripcionMotivoTraslado,
                responsableEmision, kilometros, fechaFactura, transporte, vendedor, noAdmitidos);
    }

    @Override
    public String toString() {
        return "EntradaDE[tipoDocumento=" + Valores.nombre(tipoDocumento) + ", establecimiento=" + establecimiento + ", punto=" + punto
                + ", numero=" + numero + ", fechaEmision=" + fechaEmision + ", moneda=" + Valores.nombre(moneda) + ", items="
                + items.size() + Valores.claves(noAdmitidos) + "]";
    }

    /**
     * <i>Builder</i> de {@link EntradaDE}. Cada método devuelve el mismo <i>builder</i>; la última llamada gana y
     * {@code null} es «no cargado»: deja el dato sin cargar y descarta lo anterior de ese dato, incluido un valor no
     * admitido; es la única diferencia con no llamar al método (DA2). {@code contado(...)} y {@code credito(...)} fijan
     * la condición aunque lleguen {@code null}: «contado sin pagos» o «crédito sin datos» ({@code isCredito()}
     * verdadero con {@code getCredito()} nulo, que la validación informa con E640). {@code item(...)}, {@code items(...)} y {@code documentoAsociado(...)} acumulan;
     * {@code contado(...)}, {@code contadoEfectivo()} y {@code credito(...)} reemplazan la condición anterior. Un
     * {@code null} literal en un método con varias firmas no compila: se pasa una variable tipada. No es seguro entre
     * hilos; cada {@link #build()} da un objeto independiente.
     */
    public static final class Builder {
        private final Carga carga = new Carga();
        private final TTiDE tipoDocumento;
        private final List<Item> items = new ArrayList<>();
        private final List<Pago> pagos = new ArrayList<>();
        private final List<DocumentoAsociado> documentosAsociados = new ArrayList<>();
        private Integer numeroTimbrado;
        private LocalDate inicioTimbrado;
        private String establecimiento;
        private String punto;
        private String numero;
        private String serie;
        private LocalDateTime fechaEmision;
        private TTipEmi tipoEmision;
        private String codigoSeguridad;
        private String infoEmisor;
        private String infoFisco;
        private LocalDateTime fechaFirma;
        private Integer sistemaFacturacion;
        private TTipTra tipoTransaccion;
        private TTImp tipoImpuesto;
        private CMondT moneda;
        private BigDecimal tipoCambio;
        private boolean tipoCambioPorItem;
        private TiCondAnt condicionAnticipo;
        private Emisor emisor;
        private Receptor receptor;
        private TiIndPres indicadorPresencia;
        private String descripcionPresencia;
        private LocalDate fechaEmisionRemision;
        private TiMotEmi motivo;
        private Condicion condicion;
        private Credito credito;
        private Boolean redondeoSedeco;
        private BigDecimal comision;
        private TiMotivTras motivoTraslado;
        private String descripcionMotivoTraslado;
        private TiRespEmiNR responsableEmision;
        private Integer kilometros;
        private LocalDate fechaFactura;
        private Transporte transporte;
        private Vendedor vendedor;
        private IGestorEntrada gestor;
        private PoliticaEntrada politica;

        /** Lo usan las fábricas de {@link EntradaDE}, que fijan el tipo de documento. */
        private Builder(TTiDE tipoDocumento) {
            this.tipoDocumento = tipoDocumento;
        }

        /** Copia de la factura lo que dice D33 y agrega el documento asociado electrónico. */
        private Builder desdeFactura(EntradaDE factura, String cdc) {
            this.emisor = factura.emisor;
            this.receptor = factura.receptor;
            this.tipoImpuesto = factura.tipoImpuesto;
            this.moneda = factura.moneda;
            this.tipoCambio = factura.tipoCambio;
            this.tipoCambioPorItem = factura.tipoCambioPorItem;
            for (String clave : List.of("tipoImpuesto", "moneda", "tipoCambio")) {
                String original = factura.noAdmitidos.get(clave);
                if (original != null) {
                    carga.noAdmitido(clave, original);
                }
            }
            return documentoAsociado(DocumentoAsociado.electronico(cdc));
        }

        /**
         * Carga el timbrado ({@code dNumTim}, {@code dFeIniT}; obligatorios, JBS-C-04, JBS-C-13).
         *
         * @param numero el número de timbrado.
         * @param inicioVigencia el inicio de vigencia del timbrado ({@code inicioTimbrado}). Una fecha con año fuera
         *        de 1 a 9999 no se carga: queda como valor no admitido (DA16).
         * @return este <i>builder</i>.
         */
        public Builder timbrado(Integer numero, LocalDate inicioVigencia) {
            this.numeroTimbrado = carga.entero("numeroTimbrado", numero);
            this.inicioTimbrado = carga.fecha("inicioTimbrado", inicioVigencia);
            return this;
        }

        /**
         * Carga la numeración ({@code dEst}, {@code dPunExp}, {@code dNumDoc}; obligatorios, JBS-C-06, -08, -10). Con
         * solo dígitos, se completa con ceros a la izquierda (N1): 3, 3 y 7. Un texto con otro carácter o más largo
         * pasa tal cual.
         *
         * @param establecimiento el establecimiento.
         * @param punto el punto de expedición.
         * @param numero el número del documento.
         * @return este <i>builder</i>.
         */
        public Builder numero(String establecimiento, String punto, String numero) {
            this.establecimiento = Valores.ceros(establecimiento, LARGO_ESTABLECIMIENTO);
            this.punto = Valores.ceros(punto, LARGO_ESTABLECIMIENTO);
            this.numero = Valores.ceros(numero, LARGO_NUMERO);
            return this;
        }

        /**
         * Carga la numeración como números, completada con ceros a la izquierda (N1): {@code numero(1, 1, 1)} es
         * {@code "001"}, {@code "001"} y {@code "0000001"}.
         *
         * @param establecimiento el establecimiento.
         * @param punto el punto de expedición.
         * @param numero el número del documento.
         * @return este <i>builder</i>.
         */
        public Builder numero(Integer establecimiento, Integer punto, Integer numero) {
            this.establecimiento = Valores.ceros(establecimiento, LARGO_ESTABLECIMIENTO);
            this.punto = Valores.ceros(punto, LARGO_ESTABLECIMIENTO);
            this.numero = Valores.ceros(numero, LARGO_NUMERO);
            return this;
        }

        /**
         * Carga la serie ({@code dSerieNum}).
         *
         * @param serie la serie.
         * @return este <i>builder</i>.
         */
        public Builder serie(String serie) {
            this.serie = Valores.texto(serie);
            return this;
        }

        /**
         * Carga la fecha de emisión ({@code dFeEmiDE}; obligatoria, JBS-D-02). Se toma como hora de Asunción y se le
         * quitan las fracciones de segundo (N3, D37).
         *
         * @param fecha la fecha y hora. Una fecha con año fuera de 1 a 9999 no se carga: queda como valor no admitido
         *        (DA16).
         * @return este <i>builder</i>.
         */
        public Builder fechaEmision(LocalDateTime fecha) {
            this.fechaEmision = carga.fecha("fechaEmision", fecha);
            return this;
        }

        /**
         * Carga la fecha de emisión desde una fecha con zona: pasa a la hora de Asunción, sin fracciones de segundo
         * (N3).
         *
         * @param fecha la fecha y hora con zona; el año se mira ya en la hora de Asunción. Una fecha con año fuera de
         *        1 a 9999 no se carga: queda como valor no admitido (DA16).
         * @return este <i>builder</i>.
         */
        public Builder fechaEmision(ZonedDateTime fecha) {
            this.fechaEmision = carga.fecha("fechaEmision", fecha);
            return this;
        }

        /**
         * Carga la fecha de emisión desde un instante: pasa a la hora de Asunción, sin fracciones de segundo (N3).
         *
         * @param fecha el instante; el año se mira ya en la hora de Asunción. Una fecha con año fuera de 1 a 9999 no
         *        se carga: queda como valor no admitido (DA16).
         * @return este <i>builder</i>.
         */
        public Builder fechaEmision(Instant fecha) {
            this.fechaEmision = carga.fecha("fechaEmision", fecha);
            return this;
        }

        /**
         * Carga el tipo de emisión ({@code iTipEmi}). Sin cargar, es {@code NORMAL} (D40).
         *
         * @param tipo el tipo.
         * @return este <i>builder</i>.
         */
        public Builder tipoEmision(TTipEmi tipo) {
            this.tipoEmision = carga.enumerado("tipoEmision", tipo);
            return this;
        }

        /**
         * Carga el tipo de emisión con su código del MT (N2). Un código que no existe es un valor no admitido y no
         * recibe {@code NORMAL}.
         *
         * @param tipo el código.
         * @return este <i>builder</i>.
         */
        public Builder tipoEmision(Integer tipo) {
            this.tipoEmision = carga.codigo("tipoEmision", TTipEmi.values(), tipo, TTipEmi::getVal);
            return this;
        }

        /**
         * Carga el código de seguridad ({@code dCodSeg}). Sin cargar, {@link #build()} genera uno al azar en cada
         * llamada; fijarlo repite el mismo CDC al volver a armar la entrada.
         *
         * @param codigo el código, de nueve dígitos.
         * @return este <i>builder</i>.
         */
        public Builder codigoSeguridad(String codigo) {
            this.codigoSeguridad = Valores.texto(codigo);
            return this;
        }

        /**
         * Carga la información de interés del emisor ({@code dInfoEmi}).
         *
         * @param texto el texto.
         * @return este <i>builder</i>.
         */
        public Builder infoEmisor(String texto) {
            this.infoEmisor = Valores.texto(texto);
            return this;
        }

        /**
         * Carga la información de interés del fisco ({@code dInfoFisc}; en la remisión, JBS-B-06).
         *
         * @param texto el texto.
         * @return este <i>builder</i>.
         */
        public Builder infoFisco(String texto) {
            this.infoFisco = Valores.texto(texto);
            return this;
        }

        /**
         * Carga la fecha de firma ({@code dFecFirma}). Sin cargar, la pone {@code sign}. Se toma como hora de Asunción
         * y se le quitan las fracciones de segundo (N3).
         *
         * @param fecha la fecha y hora. Una fecha con año fuera de 1 a 9999 no se carga: queda como valor no admitido
         *        (DA16).
         * @return este <i>builder</i>.
         */
        public Builder fechaFirma(LocalDateTime fecha) {
            this.fechaFirma = carga.fecha("fechaFirma", fecha);
            return this;
        }

        /**
         * Carga la fecha de firma desde una fecha con zona: pasa a la hora de Asunción, sin fracciones de segundo
         * (N3).
         *
         * @param fecha la fecha y hora con zona; el año se mira ya en la hora de Asunción. Una fecha con año fuera de
         *        1 a 9999 no se carga: queda como valor no admitido (DA16).
         * @return este <i>builder</i>.
         */
        public Builder fechaFirma(ZonedDateTime fecha) {
            this.fechaFirma = carga.fecha("fechaFirma", fecha);
            return this;
        }

        /**
         * Carga la fecha de firma desde un instante: pasa a la hora de Asunción, sin fracciones de segundo (N3).
         *
         * @param fecha el instante; el año se mira ya en la hora de Asunción. Una fecha con año fuera de 1 a 9999 no
         *        se carga: queda como valor no admitido (DA16).
         * @return este <i>builder</i>.
         */
        public Builder fechaFirma(Instant fecha) {
            this.fechaFirma = carga.fecha("fechaFirma", fecha);
            return this;
        }

        /**
         * Carga el sistema de facturación ({@code dSisFact}). Sin cargar, es 1 (D40).
         *
         * @param codigo el código; uno que no cabe en un {@code short} es un valor no admitido.
         * @return este <i>builder</i>.
         */
        public Builder sistemaFacturacion(Integer codigo) {
            this.sistemaFacturacion = carga.corto("sistemaFacturacion", codigo);
            return this;
        }

        /**
         * Carga el tipo de transacción ({@code iTipTra}; en factura y autofactura, D011).
         *
         * @param tipo el tipo.
         * @return este <i>builder</i>.
         */
        public Builder tipoTransaccion(TTipTra tipo) {
            this.tipoTransaccion = carga.enumerado("tipoTransaccion", tipo);
            return this;
        }

        /**
         * Carga el tipo de transacción con su código del MT (N2). Un código que no existe es un valor no admitido.
         *
         * @param tipo el código.
         * @return este <i>builder</i>.
         */
        public Builder tipoTransaccion(Integer tipo) {
            this.tipoTransaccion = carga.codigo("tipoTransaccion", TTipTra.values(), tipo, TTipTra::getVal);
            return this;
        }

        /**
         * Carga el tipo de impuesto afectado ({@code iTImp}). Sin cargar, es {@code IVA} (D40), salvo en la nota de
         * remisión, donde queda sin cargar (DA1).
         *
         * @param tipo el tipo.
         * @return este <i>builder</i>.
         */
        public Builder tipoImpuesto(TTImp tipo) {
            this.tipoImpuesto = carga.enumerado("tipoImpuesto", tipo);
            return this;
        }

        /**
         * Carga el tipo de impuesto con su código del MT (N2). Un código que no existe es un valor no admitido y no
         * recibe {@code IVA}.
         *
         * @param tipo el código.
         * @return este <i>builder</i>.
         */
        public Builder tipoImpuesto(Integer tipo) {
            this.tipoImpuesto = carga.codigo("tipoImpuesto", TTImp.values(), tipo, TTImp::getVal);
            return this;
        }

        /**
         * Carga la moneda de la operación ({@code cMoneOpe}; salvo en la remisión, JBS-D-04). Es también la de los
         * pagos y las cuotas que no tienen una propia (D40).
         *
         * @param moneda la moneda.
         * @return este <i>builder</i>.
         */
        public Builder moneda(CMondT moneda) {
            this.moneda = carga.enumerado("moneda", moneda);
            return this;
        }

        /**
         * Carga la moneda de la operación con su código del MT ({@code "PYG"}), con {@code trim()} y sin distinguir
         * mayúsculas (N2). Un código que no existe es un valor no admitido.
         *
         * @param moneda el código de la moneda.
         * @return este <i>builder</i>.
         */
        public Builder moneda(String moneda) {
            this.moneda = carga.codigo("moneda", CMondT.values(), moneda);
            return this;
        }

        /**
         * Carga el tipo de cambio global ({@code dTiCam}) y fija {@code dCondTiCam} = 1 (moneda distinta de PYG, D017,
         * D018). Un valor cargado, o uno no admitido, reemplaza a {@code tipoCambioPorItem()}; {@code null} (o el texto
         * vacío en el atajo {@code String}) deja el tipo de cambio global sin cargar y no toca esa marca (DA2).
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param tipoCambio el valor, con su escala; {@code null} es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder tipoCambio(BigDecimal tipoCambio) {
            this.tipoCambio = carga.importe("tipoCambio", tipoCambio);
            return conCambioGlobal();
        }

        /**
         * Atajo de texto (N5) de {@code tipoCambio(BigDecimal)}, con punto decimal. {@code "100.000"} es cien; un texto
         * con coma, separador de miles o letras no lanza: es un valor no admitido.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param tipoCambio el valor; {@code null} o vacío es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder tipoCambio(String tipoCambio) {
            this.tipoCambio = carga.importe("tipoCambio", tipoCambio);
            return conCambioGlobal();
        }

        /**
         * Atajo entero (N5) de {@code tipoCambio(BigDecimal)}, sin decimales. Un {@code Long} nulo lanza
         * {@code NullPointerException} al llamar, por el <i>unboxing</i>: para un valor que puede ser nulo, la firma
         * {@code BigDecimal}.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param tipoCambio el valor.
         * @return este <i>builder</i>.
         */
        public Builder tipoCambio(long tipoCambio) {
            this.tipoCambio = carga.importe("tipoCambio", tipoCambio);
            return conCambioGlobal();
        }

        /** Un tipo de cambio global cargado o no admitido quita la marca de cambio por ítem; {@code null} no (DA2). */
        private Builder conCambioGlobal() {
            if (tipoCambio != null || carga.esNoAdmitido("tipoCambio")) {
                this.tipoCambioPorItem = false;
            }
            return this;
        }

        /**
         * Marca el tipo de cambio por ítem ({@code dCondTiCam} = 2; D017): el cambio va en cada {@link Item}. Reemplaza
         * al tipo de cambio global.
         *
         * @return este <i>builder</i>.
         */
        public Builder tipoCambioPorItem() {
            this.tipoCambioPorItem = true;
            this.tipoCambio = carga.importe("tipoCambio", (BigDecimal) null);
            return this;
        }

        /**
         * Carga la condición del anticipo ({@code iCondAnt}).
         *
         * @param condicion la condición.
         * @return este <i>builder</i>.
         */
        public Builder condicionAnticipo(TiCondAnt condicion) {
            this.condicionAnticipo = carga.enumerado("condicionAnticipo", condicion);
            return this;
        }

        /**
         * Carga la condición del anticipo con su código del MT (N2). Un código que no existe es un valor no admitido.
         *
         * @param condicion el código.
         * @return este <i>builder</i>.
         */
        public Builder condicionAnticipo(Integer condicion) {
            this.condicionAnticipo = carga.codigo("condicionAnticipo", TiCondAnt.values(), condicion, TiCondAnt::getVal);
            return this;
        }

        /**
         * Carga el emisor ({@code gEmis}; obligatorio, JBS-D-06). Se arma una vez por empresa y se comparte.
         *
         * @param emisor el emisor.
         * @return este <i>builder</i>.
         */
        public Builder emisor(Emisor emisor) {
            this.emisor = emisor;
            return this;
        }

        /**
         * Carga el receptor ({@code gDatRec}; obligatorio, JBS-D-39).
         *
         * @param receptor el receptor.
         * @return este <i>builder</i>.
         */
        public Builder receptor(Receptor receptor) {
            this.receptor = receptor;
            return this;
        }

        /**
         * Carga el indicador de presencia ({@code iIndPres}; en la factura, JBS-E-02).
         *
         * <p>Fuera de su tipo de documento (la factura) se carga igual y lo informa la validación: crea {@code gCamFE}
         * y {@code validate} da el aviso E010a en {@code getAvisos()}; la entrada sigue válida y el dato no sale en el
         * XML (S13, DA14).</p>
         *
         * @param indicador el indicador.
         * @return este <i>builder</i>.
         */
        public Builder indicadorPresencia(TiIndPres indicador) {
            this.indicadorPresencia = carga.enumerado("indicadorPresencia", indicador);
            return this;
        }

        /**
         * Carga el indicador de presencia con su código del MT (N2). Un código que no existe es un valor no admitido.
         *
         * <p>Fuera de su tipo de documento (la factura) se carga igual y lo informa la validación: crea {@code gCamFE}
         * y {@code validate} da el aviso E010a en {@code getAvisos()}; la entrada sigue válida y el dato no sale en el
         * XML (S13, DA14).</p>
         *
         * @param indicador el código.
         * @return este <i>builder</i>.
         */
        public Builder indicadorPresencia(Integer indicador) {
            this.indicadorPresencia = carga.codigo("indicadorPresencia", TiIndPres.values(), indicador, TiIndPres::getVal);
            return this;
        }

        /**
         * Carga la descripción del indicador de presencia ({@code dDesIndPres}; con el código 9, E012).
         *
         * <p>Fuera de su tipo de documento (la factura) se carga igual y lo informa la validación: crea {@code gCamFE}
         * y {@code validate} da el aviso E010a en {@code getAvisos()}; la entrada sigue válida y el dato no sale en el
         * XML (S13, DA14).</p>
         *
         * @param texto la descripción.
         * @return este <i>builder</i>.
         */
        public Builder descripcionPresencia(String texto) {
            this.descripcionPresencia = Valores.texto(texto);
            return this;
        }

        /**
         * Carga la fecha futura de emisión de la nota de remisión ({@code dFecEmNR}, en la factura): cuando la
         * remisión se emite después.
         *
         * <p>Fuera de su tipo de documento (la factura) se carga igual y lo informa la validación: crea {@code gCamFE}
         * y {@code validate} da el aviso E010a en {@code getAvisos()}; la entrada sigue válida y el dato no sale en el
         * XML (S13, DA14).</p>
         *
         * @param fecha la fecha. Una fecha con año fuera de 1 a 9999 no se carga: queda como valor no admitido (DA16).
         * @return este <i>builder</i>.
         */
        public Builder fechaEmisionRemision(LocalDate fecha) {
            this.fechaEmisionRemision = carga.fecha("fechaEmisionRemision", fecha);
            return this;
        }

        /**
         * Carga el motivo de emisión de la nota ({@code iMotEmi}; en las notas, JBS-E-25).
         *
         * <p>Fuera de su tipo de documento (las notas de crédito y de débito) se carga igual y lo informa la
         * validación: crea {@code gCamNCDE} y {@code validate} da el aviso E400a en {@code getAvisos()}; la entrada
         * sigue válida y el dato no sale en el XML (S13, DA14).</p>
         *
         * @param motivo el motivo.
         * @return este <i>builder</i>.
         */
        public Builder motivo(TiMotEmi motivo) {
            this.motivo = carga.enumerado("motivo", motivo);
            return this;
        }

        /**
         * Carga el motivo de emisión con su código del MT (N2). Un código que no existe es un valor no admitido.
         *
         * <p>Fuera de su tipo de documento (las notas de crédito y de débito) se carga igual y lo informa la
         * validación: crea {@code gCamNCDE} y {@code validate} da el aviso E400a en {@code getAvisos()}; la entrada
         * sigue válida y el dato no sale en el XML (S13, DA14).</p>
         *
         * @param motivo el código.
         * @return este <i>builder</i>.
         */
        public Builder motivo(Integer motivo) {
            this.motivo = carga.codigo("motivo", TiMotEmi.values(), motivo, TiMotEmi::getVal);
            return this;
        }

        /**
         * Agrega un ítem ({@code gCamItem}; de 1 a 999, JBS-E-57). Acumula; {@code null} se ignora.
         *
         * @param item el ítem.
         * @return este <i>builder</i>.
         */
        public Builder item(Item item) {
            if (item != null) {
                items.add(item);
            }
            return this;
        }

        /**
         * Agrega varios ítems, en su orden: la nota total es {@code items(factura.getItems())}. Acumula; una colección
         * nula no agrega nada y sus elementos nulos se ignoran.
         *
         * @param items los ítems.
         * @return este <i>builder</i>.
         */
        public Builder items(Collection<Item> items) {
            Valores.agregar(this.items, items);
            return this;
        }

        /**
         * Carga la operación al contado ({@code iCondOpe} = 1) con sus pagos ({@code gPaConEIni}; en factura y
         * autofactura, E600, E605). Reemplaza la condición anterior. La llamada fija la condición aunque llegue
         * {@code null} (DA2, S5): un arreglo nulo es «al contado, sin pagos» y los elementos nulos se ignoran.
         *
         * @param pagos los pagos.
         * @return este <i>builder</i>.
         */
        public Builder contado(Pago... pagos) {
            return condicion(Condicion.CONTADO, null, pagos == null ? null : Arrays.asList(pagos));
        }

        /**
         * Carga la operación al contado ({@code iCondOpe} = 1) con una colección de pagos. Reemplaza la condición
         * anterior. La llamada fija la condición aunque llegue {@code null} (DA2, S5): una colección nula es «al contado,
         * sin pagos» y los elementos nulos se ignoran.
         *
         * @param pagos los pagos.
         * @return este <i>builder</i>.
         */
        public Builder contado(Collection<Pago> pagos) {
            return condicion(Condicion.CONTADO, null, pagos);
        }

        /**
         * Carga la operación al contado con un único pago en efectivo, en la moneda de la operación, por el total
         * general (comisión incluida) que calcula la librería al convertir (D21, D36). Reemplaza la condición
         * anterior. {@link EntradaDE#getPagos()} queda vacía. Si después se completa el documento por {@code Tg*}, el
         * monto no se actualiza.
         *
         * <p>Si el total no se puede calcular, el pago queda sin monto y la validación lo informa (JBS-E-32), sin
         * lanzar: cuando el cálculo falla por un dato que falta o no corresponde, en la remisión (que no tiene totales)
         * y <b>cuando la lista de ítems está vacía</b> (DA11). Esa es la única condición propia: un documento con ítems
         * que suma cero lleva el pago en cero, y eso lo informa JBS-E-33.</p>
         *
         * @return este <i>builder</i>.
         */
        public Builder contadoEfectivo() {
            return condicion(Condicion.CONTADO_EFECTIVO, null, null);
        }

        /**
         * Carga la operación a crédito ({@code iCondOpe} = 2; en la factura, E640) con el crédito ({@code gPagCred}) y
         * los pagos de la entrega inicial ({@code gPaConEIni}; E605a). Reemplaza la condición anterior. La llamada fija la
         * condición aunque llegue {@code null} (DA2, S5): con {@code credito} nulo es «crédito sin datos»,
         * {@link EntradaDE#isCredito()} es verdadero y {@link EntradaDE#getCredito()} es {@code null}, y la validación lo
         * informa con E640.
         *
         * @param credito el crédito; {@code null} es «a crédito, sin crédito cargado».
         * @param pagosEntregaInicial los pagos de la entrega inicial; un arreglo nulo es «sin pagos».
         * @return este <i>builder</i>.
         */
        public Builder credito(Credito credito, Pago... pagosEntregaInicial) {
            return condicion(Condicion.CREDITO, credito,
                    pagosEntregaInicial == null ? null : Arrays.asList(pagosEntregaInicial));
        }

        /**
         * Carga la operación a crédito con una colección de pagos de la entrega inicial. Reemplaza la condición
         * anterior y la fija aunque llegue {@code null} (DA2), como {@code credito(Credito, Pago...)}.
         *
         * @param credito el crédito; {@code null} es «a crédito, sin crédito cargado».
         * @param pagosEntregaInicial los pagos de la entrega inicial; una colección nula es «sin pagos».
         * @return este <i>builder</i>.
         */
        public Builder credito(Credito credito, Collection<Pago> pagosEntregaInicial) {
            return condicion(Condicion.CREDITO, credito, pagosEntregaInicial);
        }

        private Builder condicion(Condicion nueva, Credito nuevoCredito, Collection<Pago> nuevosPagos) {
            this.condicion = nueva;
            this.credito = nuevoCredito;
            this.pagos.clear();
            Valores.agregar(this.pagos, nuevosPagos);
            return this;
        }

        /**
         * Agrega un documento asociado ({@code gCamDEAsoc}; en autofactura y notas, H001). Acumula; {@code null} se
         * ignora.
         *
         * @param documento el documento asociado.
         * @return este <i>builder</i>.
         */
        public Builder documentoAsociado(DocumentoAsociado documento) {
            if (documento != null) {
                documentosAsociados.add(documento);
            }
            return this;
        }

        /**
         * Carga si se aplica el redondeo de la librería ({@code TgTotSub.setRedondeo}). Sin cargar, es {@code true}
         * (D40), salvo en la nota de remisión, donde queda sin cargar y no se crea {@code gTotSub} (DA1, S4).
         *
         * @param redondea {@code true} para redondear.
         * @return este <i>builder</i>.
         */
        public Builder redondeoSedeco(boolean redondea) {
            this.redondeoSedeco = redondea;
            return this;
        }

        /**
         * Carga la comisión ({@code dComi}).
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param comision el valor, con su escala; {@code null} es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder comision(BigDecimal comision) {
            this.comision = carga.importe("comision", comision);
            return this;
        }

        /**
         * Atajo de texto (N5) de {@code comision(BigDecimal)}, con punto decimal. {@code "100.000"} es cien; un texto
         * con coma, separador de miles o letras no lanza: es un valor no admitido.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param comision el valor; {@code null} o vacío es «no cargado».
         * @return este <i>builder</i>.
         */
        public Builder comision(String comision) {
            this.comision = carga.importe("comision", comision);
            return this;
        }

        /**
         * Atajo entero (N5) de {@code comision(BigDecimal)}, sin decimales. Un {@code Long} nulo lanza
         * {@code NullPointerException} al llamar, por el <i>unboxing</i>: para un valor que puede ser nulo, la firma
         * {@code BigDecimal}.
         *
         * <p>Un importe con más de 18 dígitos enteros o más de 18 decimales no se carga: queda como valor no
         * admitido (DA9).</p>
         *
         * @param comision el valor.
         * @return este <i>builder</i>.
         */
        public Builder comision(long comision) {
            this.comision = carga.importe("comision", comision);
            return this;
        }

        /**
         * Carga el motivo del traslado de la nota de remisión ({@code iMotEmiNR}; en la remisión, JBS-E-26).
         *
         * <p>Fuera de su tipo de documento (la nota de remisión) se carga igual y lo informa la validación: crea
         * {@code gCamNRE} y {@code validate} da el error E500a, así que la entrada no es válida (S13, DA14). Con el
         * motivo 5 (importación) y un transporte en una factura, el armado puede escribir {@code dNuDespImp} en el
         * {@code gTransp} de la factura (lee el motivo de {@code gCamNRE}); con la validación previa activa ese
         * documento no llega a firmarse, por E500a; si se firma con la validación apagada, el XML lleva ese
         * {@code dNuDespImp}. Es comportamiento del armado, no de la entrada.</p>
         *
         * @param motivo el motivo.
         * @return este <i>builder</i>.
         */
        public Builder motivoTraslado(TiMotivTras motivo) {
            this.motivoTraslado = carga.enumerado("motivoTraslado", motivo);
            return this;
        }

        /**
         * Carga el motivo del traslado con su código del MT (N2). Un código que no existe es un valor no admitido.
         *
         * <p>Fuera de su tipo de documento (la nota de remisión) se carga igual y lo informa la validación: crea
         * {@code gCamNRE} y {@code validate} da el error E500a, así que la entrada no es válida (S13, DA14). Con el
         * motivo 5 (importación) y un transporte en una factura, el armado puede escribir {@code dNuDespImp} en el
         * {@code gTransp} de la factura (lee el motivo de {@code gCamNRE}); con la validación previa activa ese
         * documento no llega a firmarse, por E500a; si se firma con la validación apagada, el XML lleva ese
         * {@code dNuDespImp}. Es comportamiento del armado, no de la entrada.</p>
         *
         * @param motivo el código.
         * @return este <i>builder</i>.
         */
        public Builder motivoTraslado(Integer motivo) {
            this.motivoTraslado = carga.codigo("motivoTraslado", TiMotivTras.values(), motivo, TiMotivTras::getVal);
            return this;
        }

        /**
         * Carga la descripción del motivo del traslado ({@code dDesMotEmiNR}; con el código 99, E502).
         *
         * <p>Fuera de su tipo de documento (la nota de remisión) se carga igual y lo informa la validación: crea
         * {@code gCamNRE} y {@code validate} da el error E500a, así que la entrada no es válida (S13, DA14).</p>
         *
         * @param texto la descripción.
         * @return este <i>builder</i>.
         */
        public Builder descripcionMotivoTraslado(String texto) {
            this.descripcionMotivoTraslado = Valores.texto(texto);
            return this;
        }

        /**
         * Carga el responsable de la emisión de la nota de remisión ({@code iRespEmiNR}; en la remisión, JBS-E-27).
         *
         * <p>Fuera de su tipo de documento (la nota de remisión) se carga igual y lo informa la validación: crea
         * {@code gCamNRE} y {@code validate} da el error E500a, así que la entrada no es válida (S13, DA14).</p>
         *
         * @param responsable el responsable.
         * @return este <i>builder</i>.
         */
        public Builder responsableEmision(TiRespEmiNR responsable) {
            this.responsableEmision = carga.enumerado("responsableEmision", responsable);
            return this;
        }

        /**
         * Carga el responsable de la emisión con su código del MT (N2). Un código que no existe es un valor no
         * admitido.
         *
         * <p>Fuera de su tipo de documento (la nota de remisión) se carga igual y lo informa la validación: crea
         * {@code gCamNRE} y {@code validate} da el error E500a, así que la entrada no es válida (S13, DA14).</p>
         *
         * @param responsable el código.
         * @return este <i>builder</i>.
         */
        public Builder responsableEmision(Integer responsable) {
            this.responsableEmision = carga.codigo("responsableEmision", TiRespEmiNR.values(), responsable,
                    TiRespEmiNR::getVal);
            return this;
        }

        /**
         * Carga los kilómetros estimados del recorrido ({@code dKmR}; en la remisión, JBS-E-28).
         *
         * <p>Fuera de su tipo de documento (la nota de remisión) se carga igual y lo informa la validación: crea
         * {@code gCamNRE} y {@code validate} da el error E500a, así que la entrada no es válida (S13, DA14).</p>
         *
         * @param kilometros los kilómetros.
         * @return este <i>builder</i>.
         */
        public Builder kilometros(Integer kilometros) {
            this.kilometros = carga.entero("kilometros", kilometros);
            return this;
        }

        /**
         * Carga la fecha estimada de la factura de la nota de remisión ({@code dFecEm}; con el motivo 1 y sin
         * documento asociado, E506a).
         *
         * <p>Fuera de su tipo de documento (la nota de remisión) se carga igual y lo informa la validación: crea
         * {@code gCamNRE} y {@code validate} da el error E500a, así que la entrada no es válida (S13, DA14).</p>
         *
         * @param fecha la fecha. Una fecha con año fuera de 1 a 9999 no se carga: queda como valor no admitido (DA16).
         * @return este <i>builder</i>.
         */
        public Builder fechaFactura(LocalDate fecha) {
            this.fechaFactura = carga.fecha("fechaFactura", fecha);
            return this;
        }

        /**
         * Carga el transporte ({@code gTransp}; obligatorio en la remisión, E900; opcional en la factura). El mismo
         * {@link Transporte} sirve a los dos (S9).
         *
         * @param transporte el transporte.
         * @return este <i>builder</i>.
         */
        public Builder transporte(Transporte transporte) {
            this.transporte = transporte;
            return this;
        }

        /**
         * Carga el vendedor y el lugar de la transacción de la autofactura ({@code gCamAE}; en la autofactura, E300).
         *
         * <p>Fuera de su tipo de documento (la autofactura) se carga igual y lo informa la validación: crea
         * {@code gCamAE} y {@code validate} da el aviso E300a en {@code getAvisos()}, con la ruta {@code vendedor}; la
         * entrada sigue válida y el dato no sale en el XML (S13, DA14).</p>
         *
         * @param vendedor el vendedor.
         * @return este <i>builder</i>.
         */
        public Builder vendedor(Vendedor vendedor) {
            this.vendedor = vendedor;
            return this;
        }

        /**
         * Asigna el gestor de eventos de la entrada (D44): {@link #build()} lo llama una vez, con
         * {@link IGestorEntrada#beforeBuild(VistaEntrada)}, sobre la entrada ya normalizada y con sus valores por
         * omisión. Puede escribir solo los campos del techo que deje la política ({@link #politica(PoliticaEntrada)});
         * lo que hizo queda en {@link EntradaDE#getAjustes()}. Una nota armada desde esta entrada no hereda el gestor.
         *
         * @param gestor el gestor; {@code null} es «sin gestor», como no llamar al método.
         * @return este <i>builder</i>.
         */
        public Builder gestor(IGestorEntrada gestor) {
            this.gestor = gestor;
            return this;
        }

        /**
         * Asigna la política del gestor de eventos (D45): qué campos del techo puede escribir en este documento. Sin
         * gestor no tiene efecto. Una nota armada desde esta entrada no hereda la política.
         *
         * @param politica la política; {@code null}, o no llamar al método, es {@link PoliticaEntrada#todoElTecho()}.
         * @return este <i>builder</i>.
         */
        public Builder politica(PoliticaEntrada politica) {
            this.politica = politica;
            return this;
        }

        /**
         * Construye la entrada: aplica las normalizaciones, pone los valores por omisión (D40) y resuelve los pagos y
         * el crédito con la moneda de la operación (instancias nuevas; los objetos cargados no cambian) y las cuotas
         * generadas (D34). En la nota de remisión no pone el tipo de impuesto ni el redondeo por omisión (DA1) y
         * completa con instancias nuevas la relevancia de la mercadería de los ítems que no traen ninguno de sus tres
         * datos (D42). Sin {@code codigoSeguridad(...)}, genera uno al azar en cada llamada. No valida ni lanza
         * por contenido.
         *
         * <p>Con un gestor de eventos ({@link #gestor(IGestorEntrada)}), después de lo anterior corre
         * {@code beforeBuild} y la entrada que devuelve es una copia de esa con lo que el gestor escribió, sobre
         * instancias nuevas del receptor, el emisor o el transporte (los objetos cargados no cambian), con el mismo
         * código de seguridad y sus ajustes. Si el gestor lanza, no lanza: devuelve la entrada como se cargó, con un
         * único ajuste {@code GESTOR_FALLIDO}.</p>
         *
         * @return la entrada.
         */
        public EntradaDE build() {
            EntradaDE paso1 = new EntradaDE(this);
            if (gestor == null) {
                return paso1;
            }
            return paso1.conGestor(gestor, politica == null ? PoliticaEntrada.todoElTecho() : politica);
        }
    }
}
