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

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import org.javabeanstack.sifen.Provisional;

/**
 * Los datos de una exportación que la nota técnica 007 pide informar en {@code dInfoFisc} (B006), y el texto que se
 * arma con ellos: una factura electrónica común a un receptor del exterior lleva ahí lo que en el formulario impreso
 * va en sus casilleros propios.
 *
 * <p>{@link #toText()} escribe los datos en el orden de la nota, cada uno como «Rótulo: valor», separados por punto y
 * espacio y con un punto al final, en <b>una sola línea</b>; el que no se cargó no sale. Lo que la nota no pide va al
 * final, en «Otros», con {@link Builder#other(String)} o {@link Builder#other(String, String)}:</p>
 *
 * <pre>{@code
 * String texto = ExportInfo.builder().operationType("Exportación").destinationCountry("Brasil")
 *         .paymentInstructions("Transferencia bancaria al contado").build().toText();
 * // Tipo de operación: Exportación. País de destino: Brasil. Instrucciones de pago: Transferencia bancaria al contado.
 * }</pre>
 *
 * <p>Los valores entran limpios: los saltos de línea, las tabulaciones y las seguidillas de espacios quedan en un
 * espacio, y los caracteres de control y los que el XML no admite se quitan. Lo demás ({@code &}, {@code <}, comillas,
 * tildes) pasa tal cual: lo escapa el armado del XML. No decide qué datos son obligatorios: eso es de la aplicación.</p>
 *
 * <p>Inmutable. Como el resto del paquete, {@link Builder#build()} no lanza; el texto que pasa de
 * {@value #MAX_LENGTH} caracteres lo rechaza {@link #toText()}, y {@link #getLength()} dice cuánto mide sin lanzar.
 * Su {@code toString} muestra solo el largo.</p>
 */
@Provisional
public final class ExportInfo {
    /** Largo máximo de {@code dInfoFisc}, en caracteres. */
    public static final int MAX_LENGTH = 3000;

    /** Los datos de la nota técnica 007, en su orden, con el rótulo con que salen en el texto. */
    private enum Section {
        OPERATION_TYPE("Tipo de operación"),
        TRADE_TERM("Condición de negociación"),
        DESTINATION_COUNTRY("País de destino"),
        CARRIER_OR_EXPORTER("Empresa fletera o exportador nacional"),
        TRANSPORT_AGENT("Agente de transporte"),
        PAYMENT_INSTRUCTIONS("Instrucciones de pago"),
        BILL_OF_LADING("Conocimiento de embarque"),
        CARGO_MANIFEST("Manifiesto internacional de carga"),
        BARGE_OR_TUG("Barcaza o remolcador"),
        OTHER("Otros");

        private final String label;

        Section(String label) {
            this.label = label;
        }
    }

    private final String text;

    private ExportInfo(Map<Section, String> values) {
        StringBuilder sb = new StringBuilder();
        values.forEach((section, value) -> append(sb, section.label, value));
        this.text = sb.toString();
    }

    /**
     * Empieza los datos de una exportación.
     *
     * @return el <i>builder</i>, vacío.
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Devuelve el texto para {@code dInfoFisc}.
     *
     * @return el texto, en una línea; vacío si no se cargó ningún dato.
     * @throws IllegalStateException si pasa de {@value #MAX_LENGTH} caracteres: SIFEN no lo admite y cortarlo dejaría
     * un dato por la mitad.
     */
    public String toText() {
        if (text.length() > MAX_LENGTH) {
            throw new IllegalStateException("ExportInfo.toText: el texto de la exportación mide " + text.length()
                    + " caracteres y dInfoFisc admite " + MAX_LENGTH + "; acorte los datos cargados");
        }
        return text;
    }

    /**
     * Devuelve el largo del texto, también cuando pasa del máximo.
     *
     * @return el largo, en caracteres.
     */
    public int getLength() {
        return text.length();
    }

    /** Agrega «rótulo: valor» y su punto, sin repetirlo si el valor ya termina en uno («S.A.»). */
    private static void append(StringBuilder sb, String label, String value) {
        if (sb.length() > 0) {
            sb.append(' ');
        }
        sb.append(label).append(": ").append(value);
        if (!value.endsWith(".")) {
            sb.append('.');
        }
    }

    /**
     * Deja un valor en una línea y con caracteres que el XML admite.
     *
     * @param value el valor cargado.
     * @return el valor limpio, o vacío si no queda nada.
     */
    private static String clean(String value) {
        StringBuilder sb = new StringBuilder();
        boolean space = false;
        int[] codePoints = value == null ? new int[0] : value.codePoints().toArray();
        for (int c : codePoints) {
            if (Character.isWhitespace(c) || Character.isSpaceChar(c) || c == 0x85) {
                space = true;
            } else if (isPrintable(c)) {
                if (space && sb.length() > 0) {
                    sb.append(' ');
                }
                space = false;
                sb.appendCodePoint(c);
            }
        }
        return sb.toString();
    }

    /** Si es un carácter del XML 1.0 y no es de control. */
    private static boolean isPrintable(int c) {
        return !Character.isISOControl(c) && (c <= 0xD7FF || c >= 0xE000 && c <= 0xFFFD || c >= 0x10000);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ExportInfo && text.equals(((ExportInfo) o).text);
    }

    @Override
    public int hashCode() {
        return Objects.hash(text);
    }

    @Override
    public String toString() {
        return "ExportInfo[" + text.length() + " caracteres]";
    }

    /**
     * <i>Builder</i> de {@link ExportInfo}. Cada método devuelve el mismo <i>builder</i>; la última llamada gana y
     * {@code null} o un texto en blanco es «no cargado». La excepción es {@link #other(String, String)}, que acumula.
     * No es seguro entre hilos.
     */
    public static final class Builder {
        private final Map<Section, String> values = new EnumMap<>(Section.class);
        private final StringBuilder labeled = new StringBuilder();

        private Builder() {
        }

        private Builder set(Section section, String value) {
            String v = clean(value);
            if (v.isEmpty()) {
                values.remove(section);
            } else {
                values.put(section, v);
            }
            return this;
        }

        /**
         * Carga el tipo de operación.
         *
         * @param value el tipo («Exportación»).
         * @return este <i>builder</i>.
         */
        public Builder operationType(String value) {
            return set(Section.OPERATION_TYPE, value);
        }

        /**
         * Carga la condición de negociación.
         *
         * @param value el código Incoterms («FOB»).
         * @return este <i>builder</i>.
         */
        public Builder tradeTerm(String value) {
            return set(Section.TRADE_TERM, value);
        }

        /**
         * Carga el país de destino.
         *
         * @param value el nombre del país.
         * @return este <i>builder</i>.
         */
        public Builder destinationCountry(String value) {
            return set(Section.DESTINATION_COUNTRY, value);
        }

        /**
         * Carga la empresa fletera o el exportador nacional.
         *
         * @param value el nombre de la empresa.
         * @return este <i>builder</i>.
         */
        public Builder carrierOrExporter(String value) {
            return set(Section.CARRIER_OR_EXPORTER, value);
        }

        /**
         * Carga el agente de transporte.
         *
         * @param value el nombre del agente.
         * @return este <i>builder</i>.
         */
        public Builder transportAgent(String value) {
            return set(Section.TRANSPORT_AGENT, value);
        }

        /**
         * Carga las instrucciones de pago.
         *
         * @param value el beneficiario, el banco, la cuenta y lo demás que haga falta.
         * @return este <i>builder</i>.
         */
        public Builder paymentInstructions(String value) {
            return set(Section.PAYMENT_INSTRUCTIONS, value);
        }

        /**
         * Carga el conocimiento de embarque.
         *
         * @param value el número.
         * @return este <i>builder</i>.
         */
        public Builder billOfLading(String value) {
            return set(Section.BILL_OF_LADING, value);
        }

        /**
         * Carga el manifiesto internacional de carga.
         *
         * @param value el número.
         * @return este <i>builder</i>.
         */
        public Builder cargoManifest(String value) {
            return set(Section.CARGO_MANIFEST, value);
        }

        /**
         * Carga la barcaza o el remolcador, para el transporte fluvial.
         *
         * @param value el número, la descripción y la cantidad de bienes.
         * @return este <i>builder</i>.
         */
        public Builder bargeOrTug(String value) {
            return set(Section.BARGE_OR_TUG, value);
        }

        /**
         * Carga el texto libre de «Otros», que va antes de los datos con rótulo propio.
         *
         * @param value el texto.
         * @return este <i>builder</i>.
         */
        public Builder other(String value) {
            return set(Section.OTHER, value);
        }

        /**
         * Agrega a «Otros» un dato que la nota no pide, como «rótulo: valor». Acumula, en el orden en que se cargan.
         *
         * @param label el rótulo; sin rótulo, va solo el valor.
         * @param value el valor; en blanco, no se agrega nada.
         * @return este <i>builder</i>.
         */
        public Builder other(String label, String value) {
            String l = clean(label);
            String v = clean(value);
            if (!v.isEmpty()) {
                if (labeled.length() > 0) {
                    labeled.append(labeled.charAt(labeled.length() - 1) == '.' ? " " : ". ");
                }
                labeled.append(l.isEmpty() ? v : l + ": " + v);
            }
            return this;
        }

        /**
         * Construye los datos de la exportación. No valida ni lanza.
         *
         * @return los datos.
         */
        public ExportInfo build() {
            Map<Section, String> all = new EnumMap<>(values);
            if (labeled.length() > 0) {
                all.merge(Section.OTHER, labeled.toString(), (free, more) -> free + (free.endsWith(".") ? " " : ". ") + more);
            }
            return new ExportInfo(all);
        }
    }
}
