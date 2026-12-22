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
package org.javabeanstack.io;

import java.io.ByteArrayOutputStream;
import java.io.Closeable;
import java.io.Flushable;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Escritor de texto delimitado (tabulaciones, comas, punto y coma u otro
 * separador): una fila por registro y un valor por columna.
 *
 * <p>Lo que garantiza:</p>
 * <ul>
 *   <li><b>Ningún valor rompe la estructura</b>: el separador, los saltos de
 *       línea ({@code \r}, {@code \n}) y cualquier otro carácter de control que
 *       venga dentro de un valor se reemplazan por el texto de reemplazo (un
 *       espacio por omisión). No se usan comillas ni secuencias de escape, así
 *       que el archivo lo lee cualquier importador que separe por el
 *       delimitador.</li>
 *   <li><b>El fin de línea separa filas</b>: va entre una fila y la siguiente,
 *       sin línea vacía al principio. Al final de la última fila solo se escribe
 *       si se pide con {@link Builder#terminateLastLine(boolean)}.</li>
 *   <li><b>Juego de caracteres explícito y sin BOM</b>: UTF-8 por omisión; la
 *       marca de orden de bytes se escribe solo si se pide con
 *       {@link Builder#byteOrderMark(boolean)}.</li>
 *   <li>Un valor nulo se escribe vacío; cualquier otro, con su
 *       {@code toString()}. Dar formato a números y fechas es tarea de quien
 *       llama.</li>
 * </ul>
 *
 * <p>Uso típico, en memoria:</p>
 * <pre>{@code
 * DelimitedTextWriter.Builder builder = DelimitedTextWriter.builder()
 *         .separator(DelimitedTextWriter.TAB)
 *         .lineSeparator(DelimitedTextWriter.CRLF);
 * byte[] content = builder.toBytes(rows);
 * }</pre>
 *
 * <p>O sobre un flujo propio, fila por fila ({@link #writeRow(List)}), cerrando el
 * escritor al terminar. El escritor no es seguro entre hilos.</p>
 *
 * @author Jorge Enciso
 */
public final class DelimitedTextWriter implements Closeable, Flushable {

    /** Separador de tabulación. */
    public static final String TAB = "\t";
    /** Separador de coma. */
    public static final String COMMA = ",";
    /** Separador de punto y coma. */
    public static final String SEMICOLON = ";";
    /** Fin de línea de Windows. */
    public static final String CRLF = "\r\n";
    /** Fin de línea de Unix. */
    public static final String LF = "\n";

    private static final char BOM = '\uFEFF';

    private final Writer writer;
    private final String separator;
    private final String lineSeparator;
    private final String replacement;
    private final boolean terminateLastLine;
    private long rowCount;

    private DelimitedTextWriter(OutputStream out, Builder builder) throws IOException {
        Objects.requireNonNull(out, "out");
        this.writer = new OutputStreamWriter(out, builder.charset);
        this.separator = builder.separator;
        this.lineSeparator = builder.lineSeparator;
        this.replacement = builder.replacement;
        this.terminateLastLine = builder.terminateLastLine;
        if (builder.byteOrderMark) {
            writer.write(BOM);
        }
    }

    /**
     * Crea un constructor de opciones con los valores por omisión: tabulación,
     * {@code CRLF} entre filas, UTF-8 sin BOM, reemplazo por un espacio y sin fin
     * de línea después de la última fila.
     *
     * @return el constructor de opciones.
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Escribe una fila con los valores dados, en orden.
     *
     * @param values valores de la fila; una lista vacía escribe una fila vacía.
     * @throws IOException si falla la escritura.
     */
    public void writeRow(List<?> values) throws IOException {
        Objects.requireNonNull(values, "values");
        if (rowCount > 0) {
            writer.write(lineSeparator);
        }
        boolean first = true;
        for (Object value : values) {
            if (!first) {
                writer.write(separator);
            }
            writer.write(sanitize(value));
            first = false;
        }
        rowCount++;
    }

    /**
     * Escribe una fila con los valores dados, en orden.
     *
     * @param values valores de la fila.
     * @throws IOException si falla la escritura.
     */
    public void writeRow(Object... values) throws IOException {
        writeRow(values == null ? List.of() : Arrays.asList(values));
    }

    /**
     * Cantidad de filas escritas hasta el momento.
     *
     * @return cantidad de filas.
     */
    public long getRowCount() {
        return rowCount;
    }

    /**
     * Texto que se escribe para un valor: vacío si es nulo; si no, su
     * {@code toString()} con el separador y los caracteres de control
     * reemplazados.
     *
     * @param value valor de la columna.
     * @return texto seguro para escribir en la fila.
     */
    public String sanitize(Object value) {
        return sanitize(value, separator, replacement);
    }

    /**
     * Texto seguro para un archivo delimitado: vacío si el valor es nulo; si
     * no, su {@code toString()} con cada aparición del separador y cada carácter
     * de control ({@link Character#isISOControl(char)}: saltos de línea,
     * tabulaciones, retornos y el resto) reemplazados por {@code replacement}.
     * Un {@code \r\n} cuenta como un solo salto.
     *
     * @param value valor de la columna.
     * @param separator separador de columnas; no puede ser nulo ni vacío.
     * @param replacement texto de reemplazo; nulo equivale a vacío.
     * @return texto seguro.
     */
    public static String sanitize(Object value, String separator, String replacement) {
        if (value == null) {
            return "";
        }
        if (separator == null || separator.isEmpty()) {
            throw new IllegalArgumentException("El separador no puede ser nulo ni vacío");
        }
        String rep = replacement == null ? "" : replacement;
        String text = value.toString();
        StringBuilder sb = new StringBuilder(text.length());
        int i = 0;
        while (i < text.length()) {
            if (text.startsWith(separator, i)) {
                sb.append(rep);
                i += separator.length();
                continue;
            }
            char c = text.charAt(i);
            if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                sb.append(rep);
                i += 2;
                continue;
            }
            if (Character.isISOControl(c)) {
                sb.append(rep);
            } else {
                sb.append(c);
            }
            i++;
        }
        return sb.toString();
    }

    /**
     * Vuelca al flujo lo escrito hasta el momento.
     *
     * @throws IOException si falla la escritura.
     */
    @Override
    public void flush() throws IOException {
        writer.flush();
    }

    /**
     * Escribe el fin de línea final si se pidió y cierra el escritor y el flujo
     * de salida.
     *
     * @throws IOException si falla la escritura.
     */
    @Override
    public void close() throws IOException {
        if (terminateLastLine && rowCount > 0) {
            writer.write(lineSeparator);
        }
        writer.close();
    }

    /**
     * Opciones del escritor. Cada método devuelve el mismo constructor para
     * encadenar las llamadas.
     */
    public static final class Builder {

        private String separator = TAB;
        private String lineSeparator = CRLF;
        private Charset charset = StandardCharsets.UTF_8;
        private String replacement = " ";
        private boolean terminateLastLine = false;
        private boolean byteOrderMark = false;

        private Builder() {
        }

        /**
         * Separador de columnas ({@link #TAB} por omisión).
         *
         * @param separator separador; no puede ser nulo ni vacío.
         * @return este constructor.
         */
        public Builder separator(String separator) {
            if (separator == null || separator.isEmpty()) {
                throw new IllegalArgumentException("El separador no puede ser nulo ni vacío");
            }
            this.separator = separator;
            return this;
        }

        /**
         * Fin de línea entre filas ({@link #CRLF} por omisión).
         *
         * @param lineSeparator fin de línea; no puede ser nulo ni vacío.
         * @return este constructor.
         */
        public Builder lineSeparator(String lineSeparator) {
            if (lineSeparator == null || lineSeparator.isEmpty()) {
                throw new IllegalArgumentException("El fin de línea no puede ser nulo ni vacío");
            }
            this.lineSeparator = lineSeparator;
            return this;
        }

        /**
         * Juego de caracteres del archivo (UTF-8 por omisión).
         *
         * @param charset juego de caracteres; no puede ser nulo.
         * @return este constructor.
         */
        public Builder charset(Charset charset) {
            this.charset = Objects.requireNonNull(charset, "charset");
            return this;
        }

        /**
         * Texto que reemplaza al separador y a los caracteres de control dentro
         * de un valor (un espacio por omisión).
         *
         * @param replacement texto de reemplazo; nulo equivale a vacío. No puede
         * contener el separador ni caracteres de control.
         * @return este constructor.
         */
        public Builder replacement(String replacement) {
            String rep = replacement == null ? "" : replacement;
            for (int i = 0; i < rep.length(); i++) {
                if (Character.isISOControl(rep.charAt(i))) {
                    throw new IllegalArgumentException("El reemplazo no puede tener caracteres de control");
                }
            }
            if (rep.contains(separator)) {
                throw new IllegalArgumentException("El reemplazo no puede contener el separador");
            }
            this.replacement = rep;
            return this;
        }

        /**
         * Indica si después de la última fila se escribe también el fin de línea
         * (no, por omisión).
         *
         * @param terminateLastLine verdadero para terminar la última fila.
         * @return este constructor.
         */
        public Builder terminateLastLine(boolean terminateLastLine) {
            this.terminateLastLine = terminateLastLine;
            return this;
        }

        /**
         * Indica si el archivo empieza con la marca de orden de bytes (no, por
         * omisión).
         *
         * @param byteOrderMark verdadero para escribir la marca.
         * @return este constructor.
         */
        public Builder byteOrderMark(boolean byteOrderMark) {
            this.byteOrderMark = byteOrderMark;
            return this;
        }

        /**
         * Crea el escritor sobre un flujo de salida. Cerrar el escritor cierra
         * el flujo.
         *
         * @param out flujo de salida.
         * @return el escritor.
         * @throws IOException si falla la escritura de la marca de orden de
         * bytes.
         */
        public DelimitedTextWriter build(OutputStream out) throws IOException {
            if (replacement.contains(separator)) {
                throw new IllegalArgumentException("El reemplazo no puede contener el separador");
            }
            return new DelimitedTextWriter(out, this);
        }

        /**
         * Escribe todas las filas en memoria y devuelve el contenido.
         *
         * @param rows filas, cada una con sus valores en orden.
         * @return el contenido del archivo.
         * @throws IOException si falla la escritura.
         */
        public byte[] toBytes(List<? extends List<?>> rows) throws IOException {
            Objects.requireNonNull(rows, "rows");
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (DelimitedTextWriter w = build(bytes)) {
                for (List<?> row : rows) {
                    w.writeRow(row);
                }
            }
            return bytes.toByteArray();
        }
    }
}
