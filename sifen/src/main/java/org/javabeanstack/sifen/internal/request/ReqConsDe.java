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
package org.javabeanstack.sifen.internal.request;

import org.javabeanstack.sifen.core.SifenConfig;
import org.javabeanstack.sifen.core.beans.response.RespuestaConsultaDE;
import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.internal.Constants;
import org.javabeanstack.sifen.internal.SOAPResponse;
import org.javabeanstack.sifen.internal.ctx.GenerationCtx;
import org.javabeanstack.sifen.internal.response.BaseResponse;
import org.javabeanstack.sifen.internal.xml.response.RespuestaConsultaDEXml;
import org.w3c.dom.Document;
import org.w3c.dom.Node;

import javax.xml.namespace.QName;
import jakarta.xml.soap.SOAPBody;
import jakarta.xml.soap.SOAPBodyElement;
import jakarta.xml.soap.SOAPException;
import jakarta.xml.soap.SOAPMessage;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Clase encargada de la Consulta de Documentos Electrónicos.
 */
public class ReqConsDe extends BaseRequest {
    private String dCDC;
    private static final Logger LOGGER = LogManager.getLogger(ReqConsDe.class);

    public ReqConsDe(long dId, SifenConfig sifenConfig) {
        super(dId, sifenConfig);
    }

    @Override
    SOAPMessage setupSoapMessage(GenerationCtx generationCtx) throws SifenException {
        try {
            // Main Element
            SOAPMessage message = SoapHelper.createSoapMessage();
            SOAPBody soapBody = message.getSOAPBody();
            SOAPBodyElement rEnviConsDeRequest = soapBody.addBodyElement(new QName(Constants.SIFEN_NS_URI, "rEnviConsDeRequest"));

            // Elements
            rEnviConsDeRequest.addChildElement("dId").setTextContent(String.valueOf(this.getdId()));
            rEnviConsDeRequest.addChildElement("dCDC").setTextContent(this.dCDC);

            return message;
        } catch (SOAPException e) {
            throw SifenException.of(ErrorCode.JBS_INT_01, "Ocurrió un error al preparar el cuerpo de la petición SOAP: " + e.getClass().getName(), e);
        }
    }

    @Override
    BaseResponse processResponse(SOAPResponse soapResponse) throws SifenException {
        // §3.8: Fault, cuerpo vacío o nodo distinto lanzan JBS-RESP-01/02 (antes: WARN y respuesta vacía)
        // §7.2.8 (E3-13): sin desescape ni relectura; el xContenDE escapado se lee aparte (RespuestaConsultaDEXml)
        Node rEnviConsDe = SoapHelper.getMainNode(soapResponse.getSoapResponse(), "rEnviConsDeResponse");

        RespuestaConsultaDE respuestaConsultaDE = new RespuestaConsultaDE();
        if (rEnviConsDe != null) {
            respuestaConsultaDE = RespuestaConsultaDEXml.read(rEnviConsDe);
        }

        respuestaConsultaDE.setCodigoEstado(soapResponse.getStatus());
        // §7.2.8 (I7-199): lo recibido, decodificado con la codificación de la declaración del sobre o, si no tiene,
        // con la que detectó el parser (UTF-8 si no se conoce)
        respuestaConsultaDE.setRespuestaBruta(new String(soapResponse.getRawData(), charsetOf(soapResponse)));
        return respuestaConsultaDE;
    }

    /**
     * Codificación con la que el parser leyó el sobre (§7.2.8): la de su declaración si la tiene (el parser
     * detecta la familia por los primeros bytes y lee con la declarada) y, si no, la que detectó; UTF-8 si no informa una
     * que se conozca.
     */
    private static Charset charsetOf(SOAPResponse soapResponse) {
        Document leido = soapResponse.getSoapResponse();
        String nombre = leido == null ? null : leido.getXmlEncoding() != null ? leido.getXmlEncoding()
                : leido.getInputEncoding();
        try {
            return nombre == null ? StandardCharsets.UTF_8 : Charset.forName(nombre);
        } catch (IllegalArgumentException e) {
            return StandardCharsets.UTF_8;
        }
    }

    public void setdCDC(String dCDC) {
        this.dCDC = dCDC;
    }

    /** §3.8: sin código de resultado ⇒ {@code JBS-RESP-04}; aprobado o recibido sin su número ⇒ {@code JBS-RESP-07}. */
    @Override
    void verificarRespuesta(BaseResponse respuesta) throws SifenException {
        exigirCodigo(((RespuestaConsultaDE) respuesta).getdCodRes(), "dCodRes", respuesta.getCodigoEstado());
    }

    /** §5.2 (D41): una consulta se puede reintentar ante una falla rápida de transporte. */
    @Override
    boolean isRetryable() {
        return true;
    }
}
