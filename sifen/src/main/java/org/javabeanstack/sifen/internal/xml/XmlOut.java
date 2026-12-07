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
package org.javabeanstack.sifen.internal.xml;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.w3c.dom.Attr;

import jakarta.xml.soap.SOAPElement;
import jakarta.xml.soap.SOAPException;
import org.javabeanstack.sifen.internal.calc.FieldRuleException;
import org.javabeanstack.sifen.internal.calc.Scales;

/**
 * Escritura de elementos del XML (plan JBSSIF, Fase 7, §7.2.3): el único lugar que crea elementos, da formato a
 * los valores y decide qué pasa con un nulo.
 *
 * <p>En §7.2 reproduce lo que hacían los {@code setupSOAPElements}, sin cambios (regla «mueve, no corrige»):</p>
 * <ul>
 * <li>las mismas llamadas de SAAJ: {@link SOAPElement#addChildElement(String)} y
 * {@link org.w3c.dom.Node#setTextContent(String)};</li>
 * <li>dos tratos del nulo, que hoy conviven y no se unifican: {@link #text} lo pasa tal cual a
 * {@code setTextContent}, y {@link #value} lo escribe como el texto {@code "null"}, que es lo que da
 * {@link String#valueOf(Object)};</li>
 * <li>las fechas con el formato de cada campo: {@link #date} con {@link LocalDate#toString()} y {@link #dateTime}
 * con el patrón {@code yyyy-MM-dd'T'HH:mm:ss}. Una fecha nula da {@code NullPointerException}, como hoy;</li>
 * <li>desde el lote (d), {@code dRedon} con {@link #rounding}, el formato de {@code FieldFormatUtil.formattdCRed}, y el
 * atributo {@code Id} de un evento con {@link #idAttribute}, marcado como identificador para la firma.</li>
 * </ul>
 *
 * <p><b>El orden de evaluación es el de antes.</b> El armado de hoy creaba el elemento y después calculaba su texto
 * ({@code padre.addChildElement("x").setTextContent(valor)}); si el valor lanzaba, el elemento ya estaba en el
 * árbol. Para conservarlo, el elemento se crea con {@link #add} y se pasa como primer argumento:
 * {@code out.text(out.add(padre, "x"), valor)}. Java evalúa los argumentos de izquierda a derecha, así que
 * {@code add} corre antes que la expresión del valor.</p>
 *
 * <p>No tiene estado: una instancia sirve para cualquier documento y cualquier hilo. En §7.3 cada escritura pasa a
 * declararse obligatoria u opcional (E3-02, E3-03, E3-06), y eso se resuelve acá.</p>
 *
 * <p>Desde §7.8 (tanda de defectos, E3-03) está {@link #required}: la escritura obligatoria, con el código de la regla y
 * la ruta del campo, y {@link #requiredNonZero} para los primitivos sin cargar (E3-04). La usan solo los sitios de los
 * defectos corregidos; {@link #value} y {@link #text} no cambian (las demás escrituras siguen como estaban hasta el paso
 * §7.3.6 del ADR).</p>
 *
 * <p>Única excepción, desde E7-10 (plan JBSSIF, 2026-12-07): {@link #value} escribe un {@link BigDecimal} con
 * {@link BigDecimal#toPlainString()}, sin exponente, porque {@code xs:decimal} no lo admite. Con escala de 0 a 6 da el
 * mismo texto que antes; cambia solo con escala negativa ({@code 1E+3} → {@code 1000}) o con más de 6 decimales y un
 * valor absoluto menor que 0,000001, el cero incluido ({@code 1E-8} → {@code 0.00000001}, {@code 0E-8} →
 * {@code 0.00000000}). El nulo y los demás tipos siguen igual.</p>
 */
public final class XmlOut {

    /** Formato de {@code dFeEmiDE} (D002), el de {@code TdDatGralOpe}: sin zona ni fracción de segundo. */
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    /** Crea el escritor. */
    public XmlOut() {
    }

    /**
     * Agrega un elemento hijo vacío.
     *
     * @param parent elemento padre.
     * @param name   nombre local del elemento, sin prefijo.
     * @return el elemento nuevo, ya agregado al padre.
     * @throws SOAPException si SAAJ no lo puede crear, como hoy.
     */
    public SOAPElement add(SOAPElement parent, String name) throws SOAPException {
        return parent.addChildElement(name);
    }

    /**
     * Fija el texto de un elemento tal cual: un {@code null} se pasa a {@code setTextContent} sin convertir, como
     * hacía el armado con los campos de texto ({@code dEst}, {@code dTelEmi}, …).
     *
     * @param element elemento, creado con {@link #add}.
     * @param value   texto; puede ser {@code null}.
     */
    public void text(SOAPElement element, String value) {
        element.setTextContent(value);
    }

    /**
     * Fija el texto de un elemento con {@link String#valueOf(Object)}: un número o un código queda con su
     * {@code toString()}, y un {@code null}, como el texto {@code "null"} (así lo hacía el armado con
     * {@code String.valueOf(campo)}). Para un primitivo da el mismo texto que la sobrecarga primitiva de
     * {@code String.valueOf}.
     *
     * <p>Un {@link BigDecimal} se escribe con {@link BigDecimal#toPlainString()} (plan JBSSIF, E7-10): su
     * {@code toString()} usa exponente con escala negativa ({@code 1E+3}) o con más de 6 decimales y un valor absoluto
     * menor que 0,000001 ({@code 1E-8}, {@code 0E-8}), y {@code xs:decimal} no lo admite. En los demás casos los dos dan
     * el mismo texto. Fuera del tope de los cálculos ({@code Scales.calculable}), con {@code toString()}, como antes: es
     * corto (ciclo 2 de E7-10, con la validación previa apagada).</p>
     *
     * @param element elemento, creado con {@link #add}.
     * @param value   valor; puede ser {@code null}.
     */
    public void value(SOAPElement element, Object value) {
        element.setTextContent(value instanceof BigDecimal number ? plain(number) : String.valueOf(value));
    }

    /**
     * Texto de un importe: {@code toPlainString()} (E7-10), salvo que esté fuera del tope de los cálculos
     * ({@code Scales.calculable}); entonces {@code toString()}, como antes de E7-10. Solo llega al armado así con la
     * validación previa apagada (la activa lo rechaza): con {@code 1E+2000000000} el texto plano no entraba en la memoria.
     *
     * @param number importe; no nulo.
     * @return el texto.
     */
    private static String plain(BigDecimal number) {
        return Scales.calculable(number) ? number.toPlainString() : number.toString();
    }

    /**
     * Escritura obligatoria (plan JBSSIF, §7.8, E3-03): con un valor, agrega el elemento y fija su texto como
     * {@link #value}; sin valor, no agrega nada y lanza {@link FieldRuleException} con el código de la regla que da la
     * validación previa para ese dato y su ruta. Antes el {@code null} salía como el texto {@code "null"}.
     *
     * @param parent elemento padre.
     * @param name   nombre local del elemento, sin prefijo.
     * @param value  valor; {@code null} es un dato que falta.
     * @param rule   código de la regla de presencia ({@code D018}, {@code JBS-E-32}…).
     * @param path   ruta del campo, sin índices ({@code gDatGralOpe.gOpeCom.dTiCam}).
     * @throws SOAPException       si SAAJ no puede crear el elemento.
     * @throws FieldRuleException  si el valor es {@code null}.
     */
    public void required(SOAPElement parent, String name, Object value, String rule, String path) throws SOAPException {
        if (value == null) {
            throw new FieldRuleException(rule, path);
        }
        value(add(parent, name), value);
    }

    /**
     * Escritura obligatoria de un primitivo (plan JBSSIF, §7.8, E3-04): un campo {@code int} o {@code short} sin cargar
     * vale 0, y en los campos que la usan el XSD vigente no admite el 0 ({@code positiveInteger}, una enumeración sin
     * 0 o un patrón de dígitos), así que 0 es «no informado», como lo toma la validación previa. Con un valor distinto
     * de 0 agrega el elemento y fija su texto como {@link #value}; con 0, no agrega nada y lanza
     * {@link FieldRuleException}. Antes el 0 se escribía. No se usa en los dígitos verificadores, donde 0 es válido.
     *
     * @param parent elemento padre.
     * @param name   nombre local del elemento, sin prefijo.
     * @param value  valor del primitivo.
     * @param rule   código de la regla de presencia ({@code JBS-D-23}, {@code JBS-C-04}…).
     * @param path   ruta del campo, sin índices.
     * @throws SOAPException       si SAAJ no puede crear el elemento.
     * @throws FieldRuleException  si el valor es 0.
     */
    public void requiredNonZero(SOAPElement parent, String name, Number value, String rule, String path) throws SOAPException {
        if (value.longValue() == 0) {
            throw new FieldRuleException(rule, path);
        }
        value(add(parent, name), value);
    }

    /**
     * Fija una fecha con {@link LocalDate#toString()} ({@code aaaa-mm-dd}), como {@code dFeIniT} (C008).
     *
     * @param element elemento, creado con {@link #add}.
     * @param value   fecha.
     * @throws NullPointerException si la fecha es {@code null}, como hoy.
     */
    public void date(SOAPElement element, LocalDate value) {
        element.setTextContent(value.toString());
    }

    /**
     * Fija una fecha y hora con el patrón {@code yyyy-MM-dd'T'HH:mm:ss}, como {@code dFeEmiDE} (D002).
     *
     * @param element elemento, creado con {@link #add}.
     * @param value   fecha y hora.
     * @throws NullPointerException si la fecha es {@code null}, como hoy.
     */
    public void dateTime(SOAPElement element, LocalDateTime value) {
        element.setTextContent(value.format(DATE_TIME));
    }

    /**
     * Fija un atributo y lo marca como identificador del elemento, como el {@code Id} de {@code rEve}: es lo que deja a
     * la firma resolver la referencia {@code #Id}. Son las tres llamadas que hacía el armado: {@code setAttribute},
     * {@code getAttributeNode} y {@code setIdAttributeNode(…, true)}, sin cambiar el trato de un valor nulo.
     *
     * @param element elemento, creado con {@link #add}.
     * @param name    nombre del atributo.
     * @param value   valor; puede ser {@code null}, como hoy.
     */
    public void idAttribute(SOAPElement element, String name, String value) {
        element.setAttribute(name, value);
        Attr attribute = element.getAttributeNode(name);
        element.setIdAttributeNode(attribute, true);
    }

    /**
     * Fija el texto de {@code dRedon} (F013) con {@link #roundingText}.
     *
     * @param element elemento, creado con {@link #add}.
     * @param value   valor.
     * @throws IllegalArgumentException si el valor es {@code null}, como hoy ({@code DecimalFormat} no formatea un
     *                                  nulo).
     */
    public void rounding(SOAPElement element, BigDecimal value) {
        element.setTextContent(roundingText(value));
    }

    /**
     * Texto de {@code dRedon} (F013): hasta 4 decimales y 4 enteros, sin separador de miles ni punto decimal si no hay
     * decimales ({@code 0.100} → {@code "0.1"}, {@code 39} → {@code "39"}). Es el formato de
     * {@code core.fields.util.FieldFormatUtil.formattdCRed}, sin cambios: un formateador nuevo por llamada, así que es
     * seguro entre hilos (E3-09), y los símbolos de {@link Locale#ROOT} con el punto decimal. Desde que el lote (d)
     * de §7.2.3 delega, {@code formattdCRed} llama a este método.
     *
     * @param value valor.
     * @return el texto del campo.
     * @throws IllegalArgumentException si el valor es {@code null}, como hoy.
     */
    public static String roundingText(BigDecimal value) {
        return newRoundingFormat().format(value);
    }

    /**
     * Formateador de {@code dRedon}, uno nuevo por llamada (E3-09), con la configuración de {@code formattdCRed}.
     *
     * @return un formateador nuevo.
     */
    private static DecimalFormat newRoundingFormat() {
        DecimalFormatSymbols dfs = DecimalFormatSymbols.getInstance(Locale.ROOT);
        dfs.setDecimalSeparator('.');
        DecimalFormat format = (DecimalFormat) DecimalFormat.getInstance(Locale.ROOT);
        format.setDecimalSeparatorAlwaysShown(false);
        format.setGroupingUsed(false);
        format.setMaximumFractionDigits(4);
        format.setMaximumIntegerDigits(4);
        format.setDecimalFormatSymbols(dfs);
        return format;
    }
}
