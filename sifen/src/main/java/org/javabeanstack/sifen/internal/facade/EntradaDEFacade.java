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
import org.javabeanstack.sifen.api.entrada.EntradaDE;
import org.javabeanstack.sifen.core.beans.DocumentoElectronico;
import org.javabeanstack.sifen.core.exceptions.ErrorCode;
import org.javabeanstack.sifen.core.exceptions.SifenException;
import org.javabeanstack.sifen.core.validation.DEValidator;
import org.javabeanstack.sifen.internal.util.Traces;

/**
 * Punto de entrada de {@code ISifenClient.toDocument(EntradaDE)} (plan JBSENT, §3.2; diseño, «{@code toDocument} y
 * {@code validate}»): convierte la entrada neutra con {@link EntradaDEConverter} y, con {@code contadoEfectivo()},
 * completa el pago con {@link EntradaDECashPayment}.
 *
 * <p>Excepciones (D43): con la entrada nula, la misma {@code SifenValidationException} con {@code JBS-VAL-01} que
 * {@code sign(null)}; una falla interna no prevista ({@code RuntimeException}), {@code SifenException} con
 * {@code JBS-INT-00}, la causa y el id de correlación, nunca la excepción del JDK. El contenido de la entrada nunca
 * lanza: lo que no se puede cargar queda sin cargar y lo informa la validación.</p>
 *
 * <p>Público solo porque el cliente está en otro paquete; es interno ({@code internal.*}) y no es contrato.</p>
 */
public final class EntradaDEFacade {
    private static final Logger LOGGER = LogManager.getLogger(EntradaDEFacade.class);

    private EntradaDEFacade() {
    }

    /**
     * Convierte la entrada en un {@code DocumentoElectronico} nuevo, sin validar ni firmar.
     *
     * @param entrada la entrada neutra.
     * @return el documento; nunca {@code null}.
     * @throws SifenException {@code JBS-VAL-01} si {@code entrada} es {@code null}; {@code JBS-INT-00} ante una falla
     *                        interna no prevista.
     */
    public static DocumentoElectronico toDocument(EntradaDE entrada) throws SifenException {
        return toDocument(entrada, EntradaDEFacade::convertir);
    }

    /**
     * Lo mismo que {@link #toDocument(EntradaDE)} con otro paso de conversión: lo usan los tests para provocar una
     * falla interna y comprobar su traducción (D43).
     *
     * @param entrada   la entrada neutra.
     * @param conversor la conversión completa.
     * @return el documento.
     * @throws SifenException como {@link #toDocument(EntradaDE)}.
     */
    static DocumentoElectronico toDocument(EntradaDE entrada, Function<EntradaDE, DocumentoElectronico> conversor)
            throws SifenException {
        if (entrada == null) {
            DEValidator.standard().validate(null, null).throwIfInvalid();   // JBS-VAL-01, como sign(null)
        }
        try {
            return conversor.apply(entrada);
        } catch (RuntimeException e) {
            String id = Operations.newId();
            SifenException x = SifenException.of(ErrorCode.JBS_INT_00, Operations.detail(e), e).withContext(null, null, id);
            LOGGER.error("[{}] {} al convertir la entrada neutra: {} ({})", id, x.getCode(), x.getUserMessage(),
                    e.getClass().getName(), Traces.withoutMessage(e));
            throw x;
        }
    }

    /** El conversor y, con {@code contadoEfectivo()}, el monto del pago. */
    private static DocumentoElectronico convertir(EntradaDE entrada) {
        DocumentoElectronico documento = EntradaDEConverter.convert(entrada);
        if (entrada.isContadoEfectivo()) {
            EntradaDECashPayment.complete(documento);
        }
        return documento;
    }
}
