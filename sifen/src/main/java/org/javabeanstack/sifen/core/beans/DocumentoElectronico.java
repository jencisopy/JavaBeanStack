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
package org.javabeanstack.sifen.core.beans;

import org.javabeanstack.sifen.Sifen;
import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.core.exceptions.Operation;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.fields.request.de.*;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.internal.response.SifenObjectBase;
import org.javabeanstack.sifen.internal.facade.DEPipeline;
import org.javabeanstack.sifen.internal.facade.Operations;

import jakarta.xml.soap.*;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Clase que representa un Documento Electrónico, incluyendo todos los campos disponibles en un DE en formato XML.
 */
public class DocumentoElectronico extends SifenObjectBase {
    private String Id;
    // dDVId no tiene setter: lo entregan calcularCDC y la lectura, y se guarda en la base (plan JBSSIF, §7.2.4, I7-74)
    private LocalDateTime dFecFirma;   // se debe serializar en el formato: yyyy-mm-ddThh:mi:ss
    private short dSisFact;             // sistema que factura (1. Sistema del Cliente, 2. Sistema de facturación gratuita de la SET)

    private TgOpeDE gOpeDE;             // campos de operación del documento electrónico
    private TgTimb gTimb;               // campos del timbrado del documento
    private TdDatGralOpe gDatGralOpe;   // datos generales de la operación
    private TgDtipDE gDtipDE;
    private TgTotSub gTotSub;
    private TgCamGen gCamGen;
    private List<TgCamDEAsoc> gCamDEAsocList;

    private String enlaceQR;
    // signedXml (el rDE firmado por generateSignedXml; null si se volvió a firmar por el camino heredado) no tiene
    // setter: se guarda en la base y lo lee getSignedXml (plan JBSSIF, §7.2.6, I7-121)
    private static final Logger LOGGER = LogManager.getLogger(DocumentoElectronico.class);

    /**
     * Constructor base del Documento Electrónico.
     */
    public DocumentoElectronico() {
    }

    /**
     * Construye un Documento Electrónico en base a un XML.
     *
     * <p>Lee con el parser endurecido de la librería: un XML con DOCTYPE se rechaza con {@code JBS-XML-03}
     * (E4-02). El redondeo SEDECO se deduce del XML: {@code dRedon} ≠ 0 ⇒ con redondeo (§4.2, I4-09). Releer
     * y regenerar sin cambios da el mismo documento; quien lo lee, le cambia ítems o importes y lo regenera
     * fija antes el redondeo que corresponda con {@link #setRedondeo(Boolean)}, porque un DE redondeado cuyo
     * total era múltiplo de 50 Gs (o de 0,50) se lee como «sin redondeo».</p>
     *
     * @param xml XML a ser utilizado para la generación del Documento Electrónico.
     * @throws SifenException Si el XML tiene un formato inválido o, si algún dato necesario para la generación del DE
     *                        no pudo ser encontrado.
     */
    public DocumentoElectronico(String xml) throws SifenException {
        Operations.execute(Operation.READ_XML, this::getId, () -> {
            leer(xml);
            try {
                this.calcularCDC();
            } catch (SifenException e) {
                // §3.8: al XML le falta un dato del CDC (la línea base: i402). La NPE con que se detecta
                // queda solo en el detalle: es un dato de entrada, no una falla interna.
                throw SifenException.of(ErrorCode.JBS_XML_04, e.getTechnicalDetail(), null);
            }
            return null;
        });
    }

    /**
     * Construye un Documento Electrónico en base a un XML, con el CDC recibido.
     *
     * @param xml         XML a ser utilizado para la generación del Documento Electrónico.
     * @param CDCrecibido CDC que se le asigna en lugar de calcularlo.
     * @throws SifenException Si el XML tiene un formato inválido (§3.8: {@code JBS-XML-*}).
     */
    public DocumentoElectronico(String xml, String CDCrecibido) throws SifenException {
        Operations.execute(Operation.READ_XML, () -> CDCrecibido, () -> {
            leer(xml);
            this.obtenerCDC(CDCrecibido);
            return null;
        });
    }

    /**
     * Lee el XML en este objeto (§3.8): XML vacío ⇒ {@code JBS-XML-01}, mal formado ⇒
     * {@code JBS-XML-03} (antes {@code i403}), sin nodo {@code DE} ⇒ {@code JBS-XML-02} (antes
     * {@code NullPointerException}); un valor no convertible lo traduce la fachada a
     * {@code JBS-XML-05} con la ruta del nodo.
     *
     * <p>El cuerpo es {@code DEPipeline.read} (plan JBSSIF, Fase 7, §7.2.6, I7-118): la lectura pasa por el
     * armado, como la escritura.</p>
     */
    private void leer(String xml) throws SifenException {
        DEPipeline.read(xml, this);
    }

    /**
     * Calcula el CDC del Documento Electrónico en cuestión y lo retorna. Además de lo anterior, también establece los
     * valores en el lugar correspondiente dentro del objeto.
     *
     * @return CDC calculado del Documento Electrónico.
     * @throws SifenException Si alguno de los campos necesarios para el cálculo del CDC no se encuentra.
     */
    public String obtenerCDC() throws SifenException {
        return Operations.execute(Operation.COMPUTE_CDC, null, this::calcularCDC);
    }

    /**
     * Cálculo del CDC, sin el envoltorio de la fachada (lo usan la lectura del XML y {@link #obtenerCDC()}). Lo
     * calcula y lo guarda en el documento {@code DEPipeline.computeCdc} (plan JBSSIF, Fase 7, §7.2.6, I7-155): el
     * dígito verificador en la base y el {@code Id} con {@link #setId(String)}.
     */
    private String calcularCDC() throws SifenException {
        return DEPipeline.computeCdc(this);
    }

    public String obtenerCDC(String ReceivedCDC) throws SifenException {
        this.Id = ReceivedCDC;
        return this.Id;
    }

    /**
     * Genera un XML completo en base al Documento Electrónico actual.
     *
     * @return XML del Documento Electrónico.
     * @throws SifenException Si la configuración de Sifen no fue establecida o, si algún dato necesario para la
     *                        generación del XML no pudo ser encontrado o, si la firma digital del DE falla.
     */
    public String generarXml(GenerationCtx generationCtx) throws SifenException {
        return Operations.execute(Operation.GENERATE_XML, this::getId,
                () -> this.generarXml(generationCtx, generationCtx.getSifenConfig()));
    }

    /**
     * Genera un XML completo en base al Documento Electrónico actual.
     *
     * @param sifenConfig Configuración de Sifen a ser utilizada para la generación del XML.
     * @return XML del Documento Electrónico.
     * @throws SifenException Si la configuración de Sifen no fue establecida o, si algún dato necesario para la
     *                        generación del XML no pudo ser encontrado o, si la firma digital del DE falla.
     */
    public String generarXml(GenerationCtx generationCtx, SifenConfig sifenConfig) throws SifenException {
        return Operations.execute(Operation.GENERATE_XML, this::getId, () -> generar(generationCtx, sifenConfig));
    }

    /** Cuerpo de {@code generarXml} (§3.8: nunca devuelve {@code null}). */
    private String generar(GenerationCtx generationCtx, SifenConfig sifenConfig) throws SifenException {
        return DEPipeline.generate(this, generationCtx, sifenConfig);
    }

    /**
     * Arma el {@code rDE}, lo firma <b>una</b> vez y devuelve su XML: el que se guarda y el que se envía tal
     * cual (plan JBSSIF, §4.1, E0-01, M0-01). Es el paso «firmar» de la emisión en dos pasos; lo usa
     * {@code ISifenClient.sign} (§10.3) y la aplicación no lo llama directamente.
     *
     * <p>Valida como {@code generarXml} (según {@code isPreValidationEnabled()}), calcula el CDC, arma el QR
     * desde esta firma y conserva el resultado en {@link #getSignedXml()} y {@link #getEnlaceQR()}. A
     * diferencia de {@code generarXml}, devuelve el {@code rDE} solo —con sus espacios de nombres
     * declarados—, sin el sobre {@code rEnviDe} ni el {@code dId}, y sin tocar los espacios entre etiquetas:
     * el texto es exactamente el que se firmó. No completa {@code dFecFirma} ni {@code dCodSeg}: los pone
     * quien llama.</p>
     *
     * @param sifenConfig configuración con el certificado, el CSC y el ambiente.
     * @return el {@code rDE} firmado (UTF-8, sin declaración XML).
     * @throws SifenException {@code JBS-CFG-01} sin configuración; {@code SifenValidationException} si la
     *                        validación previa falla; {@code JBS-FIRMA-*} si falla la firma o el QR.
     */
    public String generateSignedXml(SifenConfig sifenConfig) throws SifenException {
        return Operations.execute(Operation.SIGN, this::getId, () -> DEPipeline.sign(this, sifenConfig));
    }

    /**
     * Devuelve el {@code rDE} firmado por el último {@link #generateSignedXml(SifenConfig)}: el que se guarda y
     * se envía (§4.1). Firmar otra vez por el camino heredado ({@code generarXml}, {@code setupDE}, el envío
     * de {@code Sifen}) lo deja en {@code null}, porque esa firma es otra.
     *
     * @return el XML firmado, o {@code null} si no hay uno vigente.
     */
    public String getSignedXml() {
        return internalRead("signedXml", String.class);
    }

    /**
     * Genera un XML completo en base al Documento Electrónico actual, y lo guarda como archivo en la ruta definida.
     *
     * @param rutaDestino Ruta absoluta (con nombre de archivo y extensión incluidos) en la que será creada el archivo
     *                    XML.<br> Ejemplo: "C:\Users\Roshka\Documents\de.xml"
     * @return <strong>true</strong> si el archivo fue creado correctamente, <strong>false</strong> de lo contrario.
     * @throws SifenException Si la configuración de Sifen no fue establecida o, si algún dato necesario para la
     *                        generación del XML no pudo ser encontrado o, si la firma digital del DE falla.
     */
    public boolean generarXml(GenerationCtx generationCtx, String rutaDestino) throws SifenException {
        return Operations.execute(Operation.GENERATE_XML, this::getId,
                () -> this.generarXml(generationCtx, rutaDestino, Sifen.getSifenConfig()));
    }

    /**
     * Genera un XML completo en base al Documento Electrónico actual, y lo guarda como archivo en la ruta definida.
     *
     * @param rutaDestino Ruta absoluta (con nombre de archivo y extensión incluidos) en la que será creada el archivo
     *                    XML.<br> Ejemplo: "C:\Users\Roshka\Documents\de.xml"
     * @param sifenConfig Configuración de Sifen a ser utilizada para la generación del XML.
     * @return <strong>true</strong> si el archivo fue creado correctamente, <strong>false</strong> de lo contrario.
     * @throws SifenException Si la configuración de Sifen no fue establecida o, si algún dato necesario para la
     *                        generación del XML no pudo ser encontrado o, si la firma digital del DE falla.
     */
    public boolean generarXml(GenerationCtx generationCtx, String rutaDestino, SifenConfig sifenConfig) throws SifenException {
        return Operations.execute(Operation.GENERATE_XML, this::getId, () -> {
            // Obtenemos el xml en string
            String xml = this.generarXml(generationCtx, sifenConfig);

            // Creamos o modificamos el archivo, y escribimos en él el xml.
            boolean res = false;
            try {
                FileWriter fileWriter = new FileWriter(rutaDestino, false);
                fileWriter.write(xml);
                fileWriter.close();
                res = true;
            } catch (IOException e) {
                // contrato: false si no se pudo escribir (sin printStackTrace, §3.8)
                LOGGER.warn("Se produjo un error al escribir en el archivo especificado: {}", e.getClass().getName());
            }

            return res;
        });
    }

    /**
     * Método interno, no usar.
     *
     * @param dId         -
     * @param sifenConfig -
     * @return -
     * @throws SOAPException  -
     * @throws SifenException -
     * @deprecated desde la 2.2.0; se retira en la 3.0. Lo reemplaza {@code ISifenClient.sign}, que arma y firma el DE,
     *             y {@code ISifenClient.send}, que lo envía.
     */
    @Deprecated
    public SOAPMessage setupSOAPElements(GenerationCtx generationCtx, long dId, SifenConfig sifenConfig) throws SOAPException, SifenException {
        return DEPipeline.envelope(this, generationCtx, dId, sifenConfig);
    }

    /**
     * Método interno, no usar.
     *
     * @param parentNode  -
     * @param sifenConfig -
     * @throws SOAPException  -
     * @throws SifenException -
     * @deprecated desde la 2.2.0; se retira en la 3.0. Lo reemplaza {@code ISifenClient.sign}, que arma y firma el DE,
     *             y {@code ISifenClient.send}, que lo envía.
     */
    @Deprecated
    public void setupDE(GenerationCtx generationCtx, SOAPElement parentNode, SifenConfig sifenConfig, String receivedCDC) throws SOAPException, SifenException {
        DEPipeline.assemble(this, generationCtx, parentNode, sifenConfig, receivedCDC);
    }

    /**
     * Método interno, no usar.
     *
     * @param generationCtx -
     * @param parentNode    -
     * @param sifenConfig   -
     * @throws SOAPException  -
     * @throws SifenException -
     * @deprecated desde la 2.2.0; se retira en la 3.0. Lo reemplaza {@code ISifenClient.sign}, que arma y firma el DE,
     *             y {@code ISifenClient.send}, que lo envía.
     */
    @Deprecated
    public void setupDE(GenerationCtx generationCtx, SOAPElement parentNode, SifenConfig sifenConfig) throws SOAPException, SifenException {
        DEPipeline.assemble(this, generationCtx, parentNode, sifenConfig);
    }

    public String getId() {
        return Id;
    }

    public void setId(String id) {
        Id = id;
    }

    public String getdDVId() {
        return internalRead("dDVId", String.class);
    }

    /**
     * Devuelve la fecha y hora de la firma ({@code dFecFirma}, A004): la hora civil de Asunción, sin zona, que es la que
     * escribe el XML (M3-23).
     *
     * @return la fecha de la firma, o {@code null} si no se cargó.
     */
    public LocalDateTime getdFecFirma() {
        return dFecFirma;
    }

    /**
     * Fija la fecha y hora de la firma ({@code dFecFirma}, A004). La librería la toma como hora civil de Asunción, sin
     * zona y sin convertirla: el valor se escribe tal cual en el XML (M3-23).
     *
     * @param dFecFirma la fecha de la firma en hora de Asunción, o {@code null} para que la complete el cliente al firmar.
     */
    public void setdFecFirma(LocalDateTime dFecFirma) {
        this.dFecFirma = dFecFirma;
    }

    public short getdSisFact() {
        return dSisFact;
    }

    public void setdSisFact(short dSisFact) {
        this.dSisFact = dSisFact;
    }

    public TgOpeDE getgOpeDE() {
        return gOpeDE;
    }

    public void setgOpeDE(TgOpeDE gOpeDE) {
        this.gOpeDE = gOpeDE;
    }

    public TgTimb getgTimb() {
        return gTimb;
    }

    public void setgTimb(TgTimb gTimb) {
        this.gTimb = gTimb;
    }

    public TdDatGralOpe getgDatGralOpe() {
        return gDatGralOpe;
    }

    public void setgDatGralOpe(TdDatGralOpe gDatGralOpe) {
        this.gDatGralOpe = gDatGralOpe;
    }

    public TgDtipDE getgDtipDE() {
        return gDtipDE;
    }

    public void setgDtipDE(TgDtipDE gDtipDE) {
        this.gDtipDE = gDtipDE;
    }

    public TgTotSub getgTotSub() {
        return gTotSub;
    }

    public void setgTotSub(TgTotSub gTotSub) {
        this.gTotSub = gTotSub;
    }

    /**
     * Fija si se aplica el redondeo SEDECO a {@code dTotGralOpe} (plan JBSSIF, §4.2, M0-02): atajo de
     * {@link TgTotSub#setRedondeo(Boolean)} que crea el grupo {@code gTotSub} si todavía no está. Por
     * omisión se redondea; al leer el DE de un XML vale lo que dice su {@code dRedon}.
     *
     * @param redondeo {@code true} redondea; {@code false} no; {@code null} equivale a {@code true}.
     */
    public void setRedondeo(Boolean redondeo) {
        if (this.gTotSub == null) {
            this.gTotSub = new TgTotSub();
        }
        this.gTotSub.setRedondeo(redondeo);
    }

    public TgCamGen getgCamGen() {
        return gCamGen;
    }

    public void setgCamGen(TgCamGen gCamGen) {
        this.gCamGen = gCamGen;
    }

    public List<TgCamDEAsoc> getgCamDEAsocList() {
        return gCamDEAsocList;
    }

    public void setgCamDEAsocList(List<TgCamDEAsoc> gCamDEAsocList) {
        this.gCamDEAsocList = gCamDEAsocList;
    }

    /**
     * Devuelve la URL del QR ({@code dCarQR}) del documento: la de la última firma, o la del XML firmado del
     * que se leyó el documento (§4.4, E0-02; antes quedaba en {@code null} al leer).
     *
     * @return la URL del QR, o {@code null} si el documento no se firmó ni se leyó de un XML firmado.
     */
    public String getEnlaceQR() {
        return enlaceQR;
    }

    public void setEnlaceQR(String enlaceQR) {
        this.enlaceQR = enlaceQR;
    }

}