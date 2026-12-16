/*
* JavaBeanStack FrameWork
*
* Copyright (C) 2018 - 2027 Jorge Enciso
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
package org.javabeanstack.web.jsf.converters;

import jakarta.el.ELContext;
import jakarta.faces.application.Application;
import jakarta.faces.application.FacesMessage;
import jakarta.faces.component.UIViewRoot;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.faces.context.ResponseStream;
import jakarta.faces.context.ResponseWriter;
import jakarta.faces.convert.ConverterException;
import jakarta.faces.lifecycle.Lifecycle;
import jakarta.faces.render.RenderKit;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.primefaces.component.datepicker.DatePicker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pruebas unitarias de {@link LocalDateTimeConverter} (plan {@code REGFMT},
 * §1.2.2, {@code RF3}, {@code D3}, {@code CA1-03}, {@code M0-01}).
 *
 * @author Jorge Enciso
 */
public class LocalDateTimeConverterTest {

    private static final class StubFacesContext extends FacesContext {
        private final Map<Object, Object> attrs = new HashMap<>();
        private UIViewRoot viewRoot;

        StubFacesContext(Locale locale) {
            setCurrentInstance(this);
            this.viewRoot = new UIViewRoot() {
                @Override
                public Locale getLocale() {
                    return locale;
                }
            };
        }

        @Override
        public Map<Object, Object> getAttributes() {
            return attrs;
        }

        @Override
        public ELContext getELContext() {
            return null;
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
        public Lifecycle getLifecycle() {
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
            return viewRoot;
        }

        @Override
        public void setViewRoot(UIViewRoot root) {
            this.viewRoot = root;
        }

        @Override
        public void addMessage(String clientId, FacesMessage message) {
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

        void instalar() {
            setCurrentInstance(this);
        }

        static void limpiar() {
            setCurrentInstance(null);
        }
    }

    private static DatePicker datePicker(String patron, Locale locale) {
        return new DatePicker() {
            @Override
            public String calculatePattern() {
                return patron;
            }

            @Override
            public Locale calculateLocale(FacesContext facesContext) {
                return locale;
            }
        };
    }

    private LocalDateTimeConverter converter;
    private StubFacesContext ctx;

    @BeforeEach
    void preparar() {
        converter = new LocalDateTimeConverter();
        ctx = new StubFacesContext(Locale.of("es"));
        ctx.instalar();
    }

    @AfterEach
    void limpiar() {
        StubFacesContext.limpiar();
    }

    @Test
    @DisplayName("Valores nulos o vacíos en getAsString y getAsObject")
    public void testValoresVaciosYNulos() {
        assertEquals("", converter.getAsString(null, null, null));
        assertEquals("", converter.getAsString(null, null, ""));
        assertEquals("", converter.getAsString(null, null, "   "));
        assertEquals("25/12/2026", converter.getAsString(null, null, "25/12/2026"));

        assertNull(converter.getAsObject(null, null, null));
        assertNull(converter.getAsObject(null, null, ""));
        assertNull(converter.getAsObject(null, null, "   "));
    }

    @Test
    @DisplayName("CA1-03: fechas solas en dd/MM/yyyy, MM/dd/yyyy, yyyy-MM-dd y dd.MM.yyyy (es, en_US, pt_BR)")
    void testFechasSolasMultiFormatoYLocale() {
        LocalDateTime esperado = LocalDateTime.of(2026, 12, 25, 0, 0, 0);

        Object[][] casos = {
            {"dd/MM/yyyy", Locale.of("es"), "25/12/2026"},
            {"dd/MM/yyyy", Locale.forLanguageTag("pt-BR"), "25/12/2026"},
            {"MM/dd/yyyy", Locale.US, "12/25/2026"},
            {"yyyy-MM-dd", Locale.of("es"), "2026-12-25"},
            {"dd.MM.yyyy", Locale.GERMANY, "25.12.2026"}
        };

        for (Object[] caso : casos) {
            String patron = (String) caso[0];
            Locale loc = (Locale) caso[1];
            String texto = (String) caso[2];
            DatePicker dp = datePicker(patron, loc);

            assertEquals(esperado, converter.getAsObject(ctx, dp, texto), patron + " " + loc);
            assertEquals(texto, converter.getAsString(ctx, dp, esperado), patron + " " + loc);
        }
    }

    @Test
    @DisplayName("CA1-03 / M0-01: round-trip 24h (HH:mm, HH:mm:ss) y C6 (yyyy-MM-dd HH:mm)")
    void testFechaHora24hYC6() {
        LocalDateTime conSeg = LocalDateTime.of(2026, 12, 25, 14, 35, 9);
        LocalDateTime sinSeg = LocalDateTime.of(2026, 12, 25, 14, 35, 0);

        // C1 (es-PY): dd/MM/yyyy HH:mm:ss
        DatePicker dpC1Full = datePicker("dd/MM/yyyy HH:mm:ss", Locale.forLanguageTag("es-PY"));
        String txtC1Full = converter.getAsString(ctx, dpC1Full, conSeg);
        assertEquals("25/12/2026 14:35:09", txtC1Full);
        assertEquals(conSeg, converter.getAsObject(ctx, dpC1Full, txtC1Full));

        // dd/MM/yyyy HH:mm (sin segundos: debe defaultear segundos a 0)
        DatePicker dpC1Min = datePicker("dd/MM/yyyy HH:mm", Locale.of("es"));
        String txtC1Min = converter.getAsString(ctx, dpC1Min, sinSeg);
        assertEquals("25/12/2026 14:35", txtC1Min);
        assertEquals(sinSeg, converter.getAsObject(ctx, dpC1Min, txtC1Min));

        // C3 (pt-BR): dd/MM/yyyy HH:mm:ss
        DatePicker dpPt = datePicker("dd/MM/yyyy HH:mm:ss", Locale.forLanguageTag("pt-BR"));
        assertEquals("25/12/2026 14:35:09", converter.getAsString(ctx, dpPt, conSeg));
        assertEquals(conSeg, converter.getAsObject(ctx, dpPt, "25/12/2026 14:35:09"));

        // C6: yyyy-MM-dd HH:mm (round-trip explícito M0-01)
        DatePicker dpC6 = datePicker("yyyy-MM-dd HH:mm", Locale.forLanguageTag("es-BO"));
        String txtC6 = converter.getAsString(ctx, dpC6, sinSeg);
        assertEquals("2026-12-25 14:35", txtC6);
        assertEquals(sinSeg, converter.getAsObject(ctx, dpC6, txtC6));

        // Europeo con puntos: dd.MM.yyyy HH:mm:ss
        DatePicker dpEu = datePicker("dd.MM.yyyy HH:mm:ss", Locale.GERMANY);
        assertEquals("25.12.2026 14:35:09", converter.getAsString(ctx, dpEu, conSeg));
        assertEquals(conSeg, converter.getAsObject(ctx, dpEu, "25.12.2026 14:35:09"));
    }

    @Test
    @DisplayName("CA1-03 / M0-01: round-trip 12h AM/PM (C5 en-US, hh:mm a y hh:mm:ss a, case-insensitive)")
    void testFechaHora12hAmPm() {
        LocalDateTime tardeConSeg = LocalDateTime.of(2026, 12, 25, 14, 35, 9);
        LocalDateTime manianaConSeg = LocalDateTime.of(2026, 12, 25, 9, 5, 3);
        LocalDateTime medianoche = LocalDateTime.of(2026, 12, 25, 0, 15, 0);
        LocalDateTime mediodia = LocalDateTime.of(2026, 12, 25, 12, 0, 0);

        // C5 completo: MM/dd/yyyy hh:mm:ss a (en_US)
        DatePicker dpC5Full = datePicker("MM/dd/yyyy hh:mm:ss a", Locale.US);
        String txtTarde = converter.getAsString(ctx, dpC5Full, tardeConSeg);
        assertEquals("12/25/2026 02:35:09 PM", txtTarde);
        assertEquals(tardeConSeg, converter.getAsObject(ctx, dpC5Full, txtTarde));
        // Case-insensitive: "pm" en minúsculas
        assertEquals(tardeConSeg, converter.getAsObject(ctx, dpC5Full, "12/25/2026 02:35:09 pm"));

        String txtManiana = converter.getAsString(ctx, dpC5Full, manianaConSeg);
        assertEquals("12/25/2026 09:05:03 AM", txtManiana);
        assertEquals(manianaConSeg, converter.getAsObject(ctx, dpC5Full, txtManiana));

        // C5 sin segundos: MM/dd/yyyy hh:mm a
        DatePicker dpC5Min = datePicker("MM/dd/yyyy hh:mm a", Locale.US);
        assertEquals("12/25/2026 12:15 AM", converter.getAsString(ctx, dpC5Min, medianoche));
        assertEquals(medianoche, converter.getAsObject(ctx, dpC5Min, "12/25/2026 12:15 AM"));
        assertEquals("12/25/2026 12:00 PM", converter.getAsString(ctx, dpC5Min, mediodia));
        assertEquals(mediodia, converter.getAsObject(ctx, dpC5Min, "12/25/2026 12:00 pm"));

        // 12h en es y pt_BR (round-trip con el marcador AM/PM del propio locale)
        for (Locale loc : new Locale[]{Locale.of("es"), Locale.forLanguageTag("pt-BR")}) {
            DatePicker dpLoc = datePicker("dd/MM/yyyy hh:mm:ss a", loc);
            String formatted = converter.getAsString(ctx, dpLoc, tardeConSeg);
            assertEquals(tardeConSeg, converter.getAsObject(ctx, dpLoc, formatted), "Round-trip 12h en " + loc);
        }
    }

    @Test
    @DisplayName("M1-01: en locales españoles 12h acepta espacio ASCII (U+0020), U+00A0 y U+202F en a. m. / p. m.")
    void testAmPmEspanolConEspacioAsciiYNoBreak() {
        LocalDateTime tarde = LocalDateTime.of(2026, 12, 25, 14, 35, 9);
        LocalDateTime maniana = LocalDateTime.of(2026, 12, 25, 9, 5, 3);
        LocalDateTime sinSeg = LocalDateTime.of(2026, 12, 25, 14, 35, 0);

        for (Locale loc : new Locale[]{Locale.of("es"), Locale.forLanguageTag("es-PY"), Locale.forLanguageTag("es-ES")}) {
            DatePicker dpFull = datePicker("dd/MM/yyyy hh:mm:ss a", loc);
            // Espacio ASCII U+0020 (tecleado manualmente por el usuario)
            assertEquals(tarde, converter.getAsObject(ctx, dpFull, "25/12/2026 02:35:09 p. m."), "ASCII pm en " + loc);
            assertEquals(maniana, converter.getAsObject(ctx, dpFull, "25/12/2026 09:05:03 a. m."), "ASCII am en " + loc);
            assertEquals(tarde, converter.getAsObject(ctx, dpFull, "25/12/2026 02:35:09 P. M."), "ASCII PM en " + loc);
            // Espacio duro U+00A0 (CLDR JDK 25) y fino U+202F
            assertEquals(tarde, converter.getAsObject(ctx, dpFull, "25/12/2026 02:35:09 p.\u00A0m."), "NBSP en " + loc);
            assertEquals(maniana, converter.getAsObject(ctx, dpFull, "25/12/2026 09:05:03 a.\u202Fm."), "NNBSP en " + loc);

            // Sin segundos
            DatePicker dpMin = datePicker("dd/MM/yyyy hh:mm a", loc);
            assertEquals(sinSeg, converter.getAsObject(ctx, dpMin, "25/12/2026 02:35 p. m."), "Sin seg ASCII en " + loc);
        }
    }

    @Test
    @DisplayName("CA1-03: getAsString soporta LocalDate, java.sql.Date, Timestamp y java.util.Date")
    void testGetAsStringTodosLosTiposTemporales() {
        LocalDate ld = LocalDate.of(2026, 12, 25);
        LocalDateTime ldt = LocalDateTime.of(2026, 12, 25, 14, 35, 9);
        java.sql.Date sqlDate = java.sql.Date.valueOf(ld);
        Timestamp ts = Timestamp.valueOf(ldt);
        Date utilDate = Date.from(ldt.atZone(ZoneId.systemDefault()).toInstant());

        DatePicker dpFecha = datePicker("MM/dd/yyyy", Locale.US);
        DatePicker dpFechaHora = datePicker("MM/dd/yyyy hh:mm:ss a", Locale.US);

        assertEquals("12/25/2026", converter.getAsString(ctx, dpFecha, ld));
        assertEquals("12/25/2026", converter.getAsString(ctx, dpFecha, sqlDate));
        assertEquals("12/25/2026", converter.getAsString(ctx, dpFecha, ts));
        assertEquals("12/25/2026", converter.getAsString(ctx, dpFecha, utilDate));

        assertEquals("12/25/2026 12:00:00 AM", converter.getAsString(ctx, dpFechaHora, ld));
        assertEquals("12/25/2026 12:00:00 AM", converter.getAsString(ctx, dpFechaHora, sqlDate));
        assertEquals("12/25/2026 02:35:09 PM", converter.getAsString(ctx, dpFechaHora, ts));
        assertEquals("12/25/2026 02:35:09 PM", converter.getAsString(ctx, dpFechaHora, utilDate));
    }

    @Test
    @DisplayName("CA1-03: respaldo sin componente (dd/MM/yyyy + locale de vista) y ConverterException en inválidos")
    void testRespaldoYErrores() {
        // Sin componente cae a dd/MM/yyyy
        LocalDateTime esperado = LocalDateTime.of(2026, 12, 25, 0, 0, 0);
        assertEquals(esperado, converter.getAsObject(ctx, null, "25/12/2026"));
        assertEquals("25/12/2026", converter.getAsString(ctx, null, esperado));

        // Valor inválido lanza ConverterException con FacesMessage de error
        DatePicker dpUs = datePicker("MM/dd/yyyy hh:mm:ss a", Locale.US);
        ConverterException ex = assertThrows(ConverterException.class,
                () -> converter.getAsObject(ctx, dpUs, "no-es-fecha"));
        assertNotNull(ex.getFacesMessage());
        assertEquals(FacesMessage.SEVERITY_ERROR, ex.getFacesMessage().getSeverity());
        assertTrue(ex.getFacesMessage().getDetail().contains("MM/dd/yyyy hh:mm:ss a"));

        // Mes inválido (25/12/2026 contra MM/dd/yyyy) lanza ConverterException
        assertThrows(ConverterException.class, () -> converter.getAsObject(ctx, dpUs, "25/12/2026 02:35:09 PM"));

        // Tipo no soportado en getAsString lanza ConverterException
        assertThrows(ConverterException.class, () -> converter.getAsString(ctx, dpUs, 12345));

        // tieneHora ignora literales entre comillas simples
        assertFalse(LocalDateTimeConverter.tieneHora("dd/MM/yyyy"));
        assertFalse(LocalDateTimeConverter.tieneHora("dd/MM/yyyy 'a'"));
        assertTrue(LocalDateTimeConverter.tieneHora("MM/dd/yyyy hh:mm a"));
        assertTrue(LocalDateTimeConverter.tieneHora("yyyy-MM-dd HH:mm"));
    }
}
