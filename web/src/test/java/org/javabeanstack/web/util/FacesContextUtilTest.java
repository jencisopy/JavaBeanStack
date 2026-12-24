/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2017 - 2027 Jorge Enciso
* Email: jorge.enciso.r@gmail.com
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
package org.javabeanstack.web.util;

import jakarta.faces.application.Application;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.component.UIViewRoot;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.context.ResponseStream;
import jakarta.faces.context.ResponseWriter;
import jakarta.faces.lifecycle.Lifecycle;
import jakarta.faces.render.RenderKit;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import org.javabeanstack.error.ErrorInfo;
import org.javabeanstack.error.IErrorInfo;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias de FacesContextUtil. Solo se cubre el formato de los
 * mensajes con número, que no depende de un FacesContext activo.
 *
 * @author Jorge Enciso
 */
public class FacesContextUtilTest {

    private static IErrorInfo error(int number, String message) {
        IErrorInfo error = new ErrorInfo();
        error.setErrorNumber(number);
        error.setMessage(message);
        return error;
    }

    /**
     * El número del catálogo va al final, en el formato {@code mensaje - (nro)}.
     */
    @Test
    public void testMessageWithNumber() {
        assertEquals("Ud. no esta asignado a ninguna caja - (50241)",
                FacesContextUtil.messageWithNumber(error(50241, "Ud. no esta asignado a ninguna caja")));
        assertEquals(" - (51406)", FacesContextUtil.messageWithNumber(error(51406, null)));
    }

    /**
     * Sin número (cero) o sin registro no se agrega nada.
     */
    @Test
    public void testMessageWithoutNumber() {
        assertEquals("Sin número", FacesContextUtil.messageWithNumber(error(0, "Sin número")));
        assertEquals("", FacesContextUtil.messageWithNumber(null));
    }

    /**
     * Dos advertencias del mismo campo se asocian al campo, sin el número que
     * distingue sus claves ({@code taxid#2}), y los errores no se muestran.
     */
    @Test
    public void testShowWarnRemovesKeyNumber() {
        MessagesContext context = new MessagesContext();
        FacesContextUtil util = new FacesContextUtil() {
            @Override
            public FacesContext getFacesContext() {
                return context;
            }
        };
        Map<String, IErrorInfo> warnings = new LinkedHashMap<>();
        warnings.put("taxid", warning("Aviso uno"));
        warnings.put("taxid#2", warning("Aviso dos"));
        warnings.put("codigo", error(50000, "Es un error"));

        util.showWarn("Aviso", warnings);

        assertEquals(List.of("taxid|Aviso en taxid|Aviso uno", "taxid|Aviso en taxid|Aviso dos"), context.added);
    }

    /**
     * El título lleva el rótulo asignado; el mensaje sigue asociado al nombre
     * del campo. Sin rótulo, o si se quita, se muestra el nombre.
     */
    @Test
    public void testFieldLabel() {
        MessagesContext context = new MessagesContext();
        FacesContextUtil util = new FacesContextUtil() {
            @Override
            public FacesContext getFacesContext() {
                return context;
            }
        };
        util.setFieldLabel("taxidType", "Tipo de identificador");
        util.showError("Error", Map.of("taxidtype", error(52213, "Falta")));
        util.showWarn("Aviso", Map.of("taxidtype#2", warning("Otro")));
        util.showError("Error", Map.of("taxid", error(0, "Mal")));
        util.setFieldLabel("taxidType", null);
        util.showError("Error", Map.of("taxidtype", error(0, "Falta")));

        assertEquals(List.of("taxidtype|Error en Tipo de identificador|Falta - (52213)",
                "taxidtype|Aviso en Tipo de identificador|Otro",
                "taxid|Error en taxid|Mal",
                "taxidtype|Error en taxidtype|Falta"), context.added);
    }

    private static IErrorInfo warning(String message) {
        IErrorInfo warning = error(0, message);
        warning.setWarning(true);
        return warning;
    }

    /** Contexto que solo registra los mensajes agregados. */
    private static final class MessagesContext extends FacesContext {

        private final List<String> added = new ArrayList<>();

        @Override
        public void addMessage(String clientId, FacesMessage message) {
            added.add(clientId + "|" + message.getSummary() + "|" + message.getDetail());
        }

        @Override
        public Application getApplication() {
            return null;
        }

        @Override
        public Iterator<String> getClientIdsWithMessages() {
            return Collections.emptyIterator();
        }

        @Override
        public ExternalContext getExternalContext() {
            return null;
        }

        @Override
        public FacesMessage.Severity getMaximumSeverity() {
            return null;
        }

        @Override
        public Iterator<FacesMessage> getMessages() {
            return Collections.emptyIterator();
        }

        @Override
        public Iterator<FacesMessage> getMessages(String clientId) {
            return Collections.emptyIterator();
        }

        @Override
        public RenderKit getRenderKit() {
            return null;
        }

        @Override
        public boolean getRenderResponse() {
            return false;
        }

        @Override
        public boolean getResponseComplete() {
            return false;
        }

        @Override
        public ResponseStream getResponseStream() {
            return null;
        }

        @Override
        public void setResponseStream(ResponseStream responseStream) {
        }

        @Override
        public ResponseWriter getResponseWriter() {
            return null;
        }

        @Override
        public void setResponseWriter(ResponseWriter responseWriter) {
        }

        @Override
        public UIViewRoot getViewRoot() {
            return null;
        }

        @Override
        public void setViewRoot(UIViewRoot root) {
        }

        @Override
        public Lifecycle getLifecycle() {
            return null;
        }

        @Override
        public void release() {
        }

        @Override
        public void renderResponse() {
        }

        @Override
        public void responseComplete() {
        }
    }
}
