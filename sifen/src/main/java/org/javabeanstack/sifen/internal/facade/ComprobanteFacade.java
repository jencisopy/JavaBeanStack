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

import java.util.function.Function;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.javabeanstack.sifen.api.extended.Comprobante;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.validation.DEValidator;
import org.javabeanstack.sifen.internal.util.Traces;

/**
 * Punto de entrada de {@code ISifenClient.toDocument(Comprobante)} (diseño, «{@code toDocument} y
 * {@code validate}»): convierte la entrada neutra con {@link ComprobanteConverter} y, con {@code contadoEfectivo()},
 * completa el pago con {@link ComprobanteCashPayment}.
 *
 * <p>Excepciones (D43): con el comprobante nulo, la misma {@code SifenValidationException} con {@code JBS-VAL-01} que
 * {@code sign(null)}; una falla interna no prevista ({@code RuntimeException}), {@code SifenException} con
 * {@code JBS-INT-00}, la causa y el id de correlación, nunca la excepción del JDK. El contenido del comprobante nunca
 * lanza: lo que no se puede cargar queda sin cargar y lo informa la validación.</p>
 *
 * <p>Público solo porque el cliente está en otro paquete; es interno ({@code internal.*}) y no es contrato.</p>
 */
public final class ComprobanteFacade {
    private static final Logger LOGGER = LogManager.getLogger(ComprobanteFacade.class);

    private ComprobanteFacade() {
    }

    /**
     * Convierte el comprobante en un {@code DocumentoElectronico} nuevo, sin validar ni firmar.
     *
     * @param comprobante el comprobante de la entrada neutra.
     * @return el documento; nunca {@code null}.
     * @throws SifenException {@code JBS-VAL-01} si {@code comprobante} es {@code null}; {@code JBS-INT-00} ante una falla
     *                        interna no prevista.
     */
    public static DocumentoElectronico toDocument(Comprobante comprobante) throws SifenException {
        return toDocument(comprobante, ComprobanteFacade::convertir);
    }

    /**
     * Lo mismo que {@link #toDocument(Comprobante)} con otro paso de conversión: lo usan los tests para provocar una
     * falla interna y comprobar su traducción (D43).
     *
     * @param comprobante el comprobante de la entrada neutra.
     * @param conversor   la conversión completa.
     * @return el documento.
     * @throws SifenException como {@link #toDocument(Comprobante)}.
     */
    static DocumentoElectronico toDocument(Comprobante comprobante,
            Function<Comprobante, DocumentoElectronico> conversor) throws SifenException {
        if (comprobante == null) {
            DEValidator.standard().validate(null, null).throwIfInvalid();   // JBS-VAL-01, como sign(null)
        }
        try {
            return conversor.apply(comprobante);
        } catch (RuntimeException e) {
            String id = Operations.newId();
            SifenException x = SifenException.of(ErrorCode.JBS_INT_00, Operations.detail(e), e).withContext(null, null, id);
            LOGGER.error("[{}] {} al convertir la entrada neutra: {} ({})", id, x.getCode(), x.getUserMessage(),
                    e.getClass().getName(), Traces.withoutMessage(e));
            throw x;
        }
    }

    /** El conversor y, con {@code contadoEfectivo()}, el monto del pago. */
    private static DocumentoElectronico convertir(Comprobante comprobante) {
        DocumentoElectronico documento = ComprobanteConverter.convert(comprobante);
        if (comprobante.isContadoEfectivo()) {
            ComprobanteCashPayment.complete(documento);
        }
        return documento;
    }
}
