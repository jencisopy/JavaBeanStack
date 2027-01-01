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
package org.javabeanstack.xml.form;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.javabeanstack.xml.DomW3cParser;
import org.w3c.dom.Element;

/**
 * Campo de un formulario definido en XML ({@link XmlFormDefinition}): un
 * {@code <field>} con los atributos que en HTML tiene su control. No cambia
 * después de leído y no tiene el valor cargado, que está en
 * {@link XmlFormData}.
 *
 * @author Jorge Enciso
 */
public final class XmlFormField implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * Control con que se carga el campo. En la definición va en minúsculas.
     */
    public enum InputType {
        /** Texto de un renglón. */
        TEXT,
        /** Texto de varios renglones. */
        TEXTAREA,
        /** Número. */
        NUMBER,
        /** Fecha sin hora. */
        DATE,
        /** Lista de opciones. */
        SELECT
    }

    private static final Set<String> ATTRIBUTES = Set.of("id", "label", "inputType", "value",
            "retired", "required", "maxlength", "min", "max", "step", "style", "class", "rows",
            "placeholder", "title", "readonly", "colspan");
    private static final Set<String> OPTION_ATTRIBUTES = Set.of("value", "label");
    /**
     * Largo máximo de un número escrito. Convertir un texto a número cuesta
     * cada vez más según sus dígitos: con un millón, varios segundos.
     */
    static final int MAX_NUMBER_LENGTH = 100;
    private static final String NUMBER_FORMAT = "-?[0-9]+(\\.[0-9]+)?";
    private static final String DATE_FORMAT = "[0-9]{4}-[0-9]{2}-[0-9]{2}";

    private final String id;
    private final String label;
    private final InputType inputType;
    private final String value;
    private final boolean retired;
    private final boolean required;
    private final Integer maxlength;
    private final String min;
    private final String max;
    private final String step;
    private final String style;
    private final String styleClass;
    private final Integer rows;
    private final String placeholder;
    private final String title;
    private final boolean readonly;
    private final int colspan;
    private final Map<String, String> options;

    /**
     * Lee el campo de su {@code <field>}.
     *
     * @param node elemento {@code <field>}.
     * @throws IllegalArgumentException si la definición del campo está mal.
     */
    XmlFormField(Element node) {
        XmlFormDefinition.checkAttributes(node, ATTRIBUTES);
        id = DomW3cParser.getRequiredAttribute(node, "id");
        label = DomW3cParser.getRequiredAttribute(node, "label");
        inputType = toInputType(DomW3cParser.getRequiredAttribute(node, "inputType"));
        value = getText(node, "value");
        retired = DomW3cParser.getBooleanAttribute(node, "retired");
        required = DomW3cParser.getBooleanAttribute(node, "required");
        maxlength = XmlFormDefinition.getPositiveInteger(node, "maxlength");
        min = getText(node, "min");
        max = getText(node, "max");
        step = getText(node, "step");
        style = getText(node, "style");
        styleClass = getText(node, "class");
        rows = XmlFormDefinition.getPositiveInteger(node, "rows");
        placeholder = getText(node, "placeholder");
        title = getText(node, "title");
        readonly = DomW3cParser.getBooleanAttribute(node, "readonly");
        Integer columns = XmlFormDefinition.getPositiveInteger(node, "colspan");
        colspan = columns == null ? 1 : columns;
        options = Collections.unmodifiableMap(readOptions(node));
        checkLimits();
        if (value != null && check(value) != null) {
            throw new IllegalArgumentException("El valor inicial no cumple la definición del campo: " + value);
        }
    }

    /**
     * Crea un campo de texto sin controles, para mostrar un valor guardado que
     * no tiene lugar en la definición vigente.
     *
     * @param id identificador del campo.
     * @param label rótulo.
     * @param colspan columnas que ocupa.
     */
    XmlFormField(String id, String label, int colspan) {
        this.id = id;
        this.label = label;
        this.colspan = colspan;
        inputType = InputType.TEXTAREA;
        value = null;
        retired = false;
        required = false;
        maxlength = null;
        min = null;
        max = null;
        step = null;
        style = null;
        styleClass = null;
        rows = null;
        placeholder = null;
        title = null;
        readonly = false;
        options = Map.of();
    }

    private static InputType toInputType(String name) {
        for (InputType type : InputType.values()) {
            if (type.name().toLowerCase(Locale.ROOT).equals(name)) {
                return type;
            }
        }
        throw new IllegalArgumentException("inputType desconocido: " + name);
    }

    private static String getText(Element node, String name) {
        String text = node.getAttribute(name);
        return isBlank(text) ? null : text;
    }

    private Map<String, String> readOptions(Element node) {
        Map<String, String> result = new LinkedHashMap<>();
        for (Element option : DomW3cParser.getChildren(node)) {
            if (inputType != InputType.SELECT || !"option".equals(option.getTagName())) {
                throw new IllegalArgumentException("Elemento no admitido: <" + option.getTagName() + ">");
            }
            XmlFormDefinition.checkAttributes(option, OPTION_ATTRIBUTES);
            String optionValue = DomW3cParser.getRequiredAttribute(option, "value");
            String optionLabel = DomW3cParser.getRequiredAttribute(option, "label");
            if (result.put(optionValue, optionLabel) != null) {
                throw new IllegalArgumentException("Opción repetida: " + optionValue);
            }
        }
        if (inputType == InputType.SELECT && result.isEmpty()) {
            throw new IllegalArgumentException("La lista no tiene opciones");
        }
        return result;
    }

    /**
     * Comprueba que {@code min}, {@code max} y {@code step} estén solo donde
     * corresponden y sean del tipo del campo.
     */
    private void checkLimits() {
        if (step != null && (inputType != InputType.NUMBER || toNumber(step) == null || toNumber(step).signum() <= 0)) {
            throw new IllegalArgumentException("step no admitido: " + step);
        }
        for (String limit : new String[]{min, max}) {
            if (limit != null && (inputType != InputType.NUMBER || toNumber(limit) == null)
                    && (inputType != InputType.DATE || toDate(limit) == null)) {
                throw new IllegalArgumentException("Límite no admitido: " + limit);
            }
        }
        if (min != null && max != null && compare(min, max) > 0) {
            throw new IllegalArgumentException("min es mayor que max");
        }
    }

    /**
     * Valida un valor contra lo que el campo exige.
     *
     * @param text valor; null si está vacío.
     * @return el primer problema que encuentra; null si no hay ninguno.
     */
    XmlFormProblem.Type check(String text) {
        if (text == null) {
            return required && !retired ? XmlFormProblem.Type.REQUIRED : null;
        }
        if (inputType == InputType.NUMBER && toNumber(text) == null) {
            return XmlFormProblem.Type.NOT_A_NUMBER;
        }
        if (inputType == InputType.DATE && toDate(text) == null) {
            return XmlFormProblem.Type.NOT_A_DATE;
        }
        if (inputType == InputType.SELECT && !options.containsKey(text)) {
            return XmlFormProblem.Type.NOT_AN_OPTION;
        }
        //length() cuenta igual que el maxlength del navegador
        if (maxlength != null && text.length() > maxlength) {
            return XmlFormProblem.Type.TOO_LONG;
        }
        if (min != null && compare(text, min) < 0 || max != null && compare(text, max) > 0 || !isOnStep(text)) {
            return XmlFormProblem.Type.OUT_OF_RANGE;
        }
        return null;
    }

    private int compare(String text, String limit) {
        if (inputType == InputType.DATE) {
            return toDate(text).compareTo(toDate(limit));
        }
        return toNumber(text).compareTo(toNumber(limit));
    }

    private boolean isOnStep(String text) {
        if (step == null) {
            return true;
        }
        BigDecimal base = min == null ? BigDecimal.ZERO : toNumber(min);
        return toNumber(text).subtract(base).remainder(toNumber(step)).signum() == 0;
    }

    /**
     * Dice si el control del campo puede mostrar un valor tal como está.
     *
     * @param text valor; null si está vacío.
     * @return falso si el control lo mostraría vacío, cambiado o daría error.
     */
    boolean canShow(String text) {
        if (text == null) {
            return true;
        }
        return switch (inputType) {
            case TEXT -> text.indexOf('\n') < 0;
            case TEXTAREA -> true;
            case NUMBER -> toNumber(text) != null;
            case DATE -> toDate(text) != null;
            case SELECT -> options.containsKey(text);
        };
    }

    /**
     * Convierte un número en su forma canónica.
     *
     * @param text texto a convertir.
     * @return el número; null si no lo es.
     */
    static BigDecimal toNumber(String text) {
        return text != null && text.matches(NUMBER_FORMAT) ? toDecimal(text) : null;
    }

    /**
     * Convierte un número escrito de cualquier forma que admita
     * {@link BigDecimal}, también con exponente. Es el único lugar que
     * convierte, para que el tope de largo rija siempre.
     *
     * @param text texto a convertir.
     * @return el número; null si no lo es o es demasiado largo.
     */
    static BigDecimal toDecimal(String text) {
        if (text.length() > MAX_NUMBER_LENGTH) {
            return null;
        }
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * Convierte una fecha {@code yyyy-MM-dd}.
     *
     * @param text texto a convertir.
     * @return la fecha; null si no lo es.
     */
    static LocalDate toDate(String text) {
        if (text == null || !text.matches(DATE_FORMAT)) {
            return null;
        }
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    /**
     * Dice si un texto está vacío o tiene solo espacios. Cuenta también el
     * espacio duro, que {@link String#isBlank()} no toma como espacio.
     *
     * @param text texto.
     * @return verdadero si no tiene nada visible.
     */
    static boolean isBlank(String text) {
        return text == null || text.chars().allMatch(c -> Character.isWhitespace(c) || Character.isSpaceChar(c));
    }

    /**
     * @return nombre interno; es la clave del valor en el JSON.
     */
    public String getId() {
        return id;
    }

    /**
     * @return rótulo.
     */
    public String getLabel() {
        return label;
    }

    /**
     * @return control con que se carga.
     */
    public InputType getInputType() {
        return inputType;
    }

    /**
     * @return valor inicial de la definición; null si no tiene.
     */
    public String getValue() {
        return value;
    }

    /**
     * @return verdadero si el campo ya no se usa: no se carga ni se exige.
     */
    public boolean isRetired() {
        return retired;
    }

    /**
     * @return verdadero si es obligatorio.
     */
    public boolean isRequired() {
        return required;
    }

    /**
     * @return largo máximo; null si no tiene.
     */
    public Integer getMaxlength() {
        return maxlength;
    }

    /**
     * @return valor mínimo de un número o de una fecha; null si no tiene.
     */
    public String getMin() {
        return min;
    }

    /**
     * @return valor máximo de un número o de una fecha; null si no tiene.
     */
    public String getMax() {
        return max;
    }

    /**
     * @return salto entre dos números admitidos, contado desde {@code min} o,
     * si falta, desde cero; null si se admite cualquiera.
     */
    public String getStep() {
        return step;
    }

    /**
     * @return estilo CSS; null si no tiene.
     */
    public String getStyle() {
        return style;
    }

    /**
     * @return clases CSS (atributo {@code class}); null si no tiene.
     */
    public String getStyleClass() {
        return styleClass;
    }

    /**
     * @return cantidad de renglones visibles; null si no se indicó.
     */
    public Integer getRows() {
        return rows;
    }

    /**
     * @return texto que se ve con el control vacío; null si no tiene.
     */
    public String getPlaceholder() {
        return placeholder;
    }

    /**
     * @return ayuda del campo; null si no tiene.
     */
    public String getTitle() {
        return title;
    }

    /**
     * @return verdadero si se muestra pero no se puede escribir. Es solo de la
     * pantalla: no cambia lo que se valida.
     */
    public boolean isReadonly() {
        return readonly;
    }

    /**
     * @return columnas del formulario que ocupa; 1 si no se indicó.
     */
    public int getColspan() {
        return colspan;
    }

    /**
     * @return opciones de la lista, valor y rótulo, en el orden de la
     * definición; vacío si el campo no es una lista.
     */
    public Map<String, String> getOptions() {
        return options;
    }
}
