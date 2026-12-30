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

import jakarta.json.Json;
import jakarta.json.JsonObjectBuilder;
import jakarta.json.stream.JsonParser;
import jakarta.json.stream.JsonParserFactory;
import java.io.Serializable;
import java.io.StringReader;
import java.math.BigDecimal;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Valores cargados en un formulario definido en XML
 * ({@link XmlFormDefinition}). Cada valor es un texto en su forma canónica: el
 * número con punto decimal y la fecha {@code yyyy-MM-dd}. Un valor vacío o con
 * solo espacios es lo mismo que ninguno.
 *
 * <p>Se guarda en JSON, sin nada de la definición y sin los campos vacíos:</p>
 *
 * <pre>{@code
 * {"form":"demo.contact","version":1,"values":{"name":"Ana","channel":"mail"}}
 * }</pre>
 *
 * <p>La pantalla recorre {@link #getFields()} y enlaza cada control con
 * {@link #getValues()}: {@code #{data.values[field.id]}}. Se puede guardar en
 * una vista JSF: no tiene ningún nodo XML adentro. No es para usarla desde
 * varios hilos a la vez.</p>
 *
 * @author Jorge Enciso
 */
public final class XmlFormData implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = LogManager.getLogger(XmlFormData.class);
    private static final String FORM = "form";
    private static final String VERSION = "version";
    private static final String VALUES = "values";

    private final XmlFormDefinition definition;
    private final List<XmlFormField> fields;
    private final LinkedHashMap<String, String> values = new LinkedHashMap<>();
    private int version;
    private XmlFormProblem malformed;

    /**
     * Crea los datos sin ningún valor.
     *
     * @param definition definición del formulario.
     * @param fields campos que se muestran.
     */
    XmlFormData(XmlFormDefinition definition, List<XmlFormField> fields) {
        this.definition = definition;
        this.fields = fields;
        this.version = definition.getVersion();
    }

    /**
     * Lee los valores guardados con {@link #toJson()}. No falla si el JSON está
     * mal ni si trae un campo ajeno: lo informa {@link #validate()}.
     *
     * @param definition definición del formulario.
     * @param storedJson JSON guardado; null o vacío si no hay nada guardado, y
     * los datos quedan sin valores, tampoco los iniciales.
     * @return los datos, con la versión con que se guardaron.
     */
    public static XmlFormData parse(XmlFormDefinition definition, String storedJson) {
        XmlFormData data = new XmlFormData(definition, definition.getActiveFields());
        if (XmlFormField.isBlank(storedJson)) {
            return data;
        }
        //Fuera del try: que falte la implementación de JSON no es un JSON mal formado
        JsonParserFactory factory = Json.createParserFactory(null);
        try (JsonParser parser = factory.createParser(new StringReader(storedJson))) {
            if (!data.readForm(parser)) {
                data.setMalformed(definition.getId(), definition.getLabel());
            }
        } catch (RuntimeException ex) {
            LOGGER.debug("JSON mal formado en el formulario " + definition.getId() + ": " + ex.getMessage());
            data.setMalformed(definition.getId(), definition.getLabel());
        }
        return data;
    }

    /**
     * Lee el primer nivel del JSON. Se recorre clave por clave porque la
     * lectura en un objeto se queda con la última de dos claves repetidas.
     *
     * @return falso si no tiene la forma esperada.
     */
    private boolean readForm(JsonParser parser) {
        if (parser.next() != JsonParser.Event.START_OBJECT) {
            return false;
        }
        Set<String> keys = new HashSet<>();
        while (parser.next() == JsonParser.Event.KEY_NAME) {
            String key = parser.getString();
            if (!keys.add(key)) {
                return false;
            }
            JsonParser.Event event = parser.next();
            boolean valid = switch (key) {
                case FORM -> event == JsonParser.Event.VALUE_STRING && definition.getId().equals(parser.getString());
                case VERSION -> event == JsonParser.Event.VALUE_NUMBER && readVersion(parser.getBigDecimal());
                case VALUES -> event == JsonParser.Event.START_OBJECT && readValues(parser);
                default -> false;
            };
            if (!valid) {
                return false;
            }
        }
        return keys.size() == 3 && !parser.hasNext();
    }

    private boolean readVersion(BigDecimal number) {
        version = number.intValueExact();
        return version > 0;
    }

    private boolean readValues(JsonParser parser) {
        while (parser.next() == JsonParser.Event.KEY_NAME) {
            String id = parser.getString();
            if (parser.next() != JsonParser.Event.VALUE_STRING || values.containsKey(id)) {
                return false;
            }
            values.put(id, normalizeLines(parser.getString()));
        }
        return true;
    }

    private void setMalformed(String id, String label) {
        values.clear();
        version = definition.getVersion();
        malformed = new XmlFormProblem(id, label, XmlFormProblem.Type.MALFORMED);
    }

    /**
     * @return la definición con que se leyeron o se crearon los datos.
     */
    public XmlFormDefinition getDefinition() {
        return definition;
    }

    /**
     * @return la versión de la definición con que se cargaron los valores. Si
     * no es la de {@link #getDefinition()}, ver {@link #upgrade(Map)}.
     */
    public int getVersion() {
        return version;
    }

    /**
     * @return los campos que se muestran, en orden: los que no están retirados
     * o, en los datos de {@link #readOnlyView()}, los que esa vista agrega.
     */
    public List<XmlFormField> getFields() {
        return fields;
    }

    /**
     * Devuelve el valor de un campo.
     *
     * @param fieldId {@code id} del campo.
     * @return el texto; null si está vacío o el campo no existe.
     */
    public String get(String fieldId) {
        String text = values.get(fieldId);
        return XmlFormField.isBlank(text) ? null : text;
    }

    /**
     * Asigna el valor de un campo. No valida: un valor que no corresponde se
     * conserva y lo informa {@link #validate()}. Los saltos de línea quedan
     * como {@code \n}, que es como los cuenta el {@code maxlength} del
     * navegador, aunque el formulario los envíe como {@code \r\n}.
     *
     * @param fieldId {@code id} del campo.
     * @param text valor; null o vacío para limpiar el campo.
     * @throws IllegalArgumentException si el campo no está en la definición.
     */
    public void set(String fieldId, String text) {
        XmlFormField field = requireField(fieldId);
        if (XmlFormField.isBlank(text)) {
            values.remove(fieldId);
            return;
        }
        values.put(fieldId, switch (field.getInputType()) {
            case NUMBER -> toCanonicalNumber(text.strip());
            case DATE -> text.strip();
            default -> normalizeLines(text);
        });
    }

    private XmlFormField requireField(String fieldId) {
        XmlFormField field = definition.getField(fieldId);
        if (field == null) {
            throw new IllegalArgumentException("El formulario " + definition.getId()
                    + " no tiene el campo " + fieldId);
        }
        return field;
    }

    private static String normalizeLines(String text) {
        return text.replace("\r\n", "\n").replace('\r', '\n');
    }

    /**
     * Lleva un número a su forma canónica: un control numérico puede mandar
     * {@code 1E-7}. Lo que no es un número, o sin exponente sería demasiado
     * largo, queda como está.
     */
    private static String toCanonicalNumber(String text) {
        BigDecimal number = XmlFormField.toDecimal(text);
        if (number == null || number.scale() < -XmlFormField.MAX_NUMBER_LENGTH
                || number.scale() > XmlFormField.MAX_NUMBER_LENGTH) {
            return text;
        }
        return number.toPlainString();
    }

    /**
     * Devuelve los valores para enlazarlos con los controles de la pantalla:
     * {@code #{data.values[field.id]}}. Lo que se escribe en el mapa queda en
     * estos datos, igual que con {@link #set(String, String)}.
     *
     * <p>Al leer, un número es un {@link java.math.BigDecimal}, una fecha un
     * {@link java.time.LocalDate} y lo demás un texto; un número o una fecha que
     * no lo son dan null, porque su control no los puede mostrar. Al escribir
     * admite esos mismos tipos y texto.</p>
     *
     * @return mapa por {@code id} de los campos de {@link #getFields()}.
     */
    public Map<String, Object> getValues() {
        return new ControlValues();
    }

    /**
     * Vista de los valores con el tipo que maneja cada control. Se crea en cada
     * llamada: no se guarda en la sesión.
     */
    private class ControlValues extends AbstractMap<String, Object> {

        @Override
        public Object get(Object fieldId) {
            for (XmlFormField field : fields) {
                if (field.getId().equals(fieldId)) {
                    return getControlValue(field);
                }
            }
            return null;
        }

        @Override
        public Object put(String fieldId, Object value) {
            Object previous = get(fieldId);
            set(fieldId, value == null ? null : value.toString());
            return previous;
        }

        @Override
        public Set<Map.Entry<String, Object>> entrySet() {
            Map<String, Object> result = new LinkedHashMap<>();
            for (XmlFormField field : fields) {
                result.put(field.getId(), getControlValue(field));
            }
            return Collections.unmodifiableMap(result).entrySet();
        }

        private Object getControlValue(XmlFormField field) {
            String text = XmlFormData.this.get(field.getId());
            return switch (field.getInputType()) {
                case NUMBER -> XmlFormField.toNumber(text);
                case DATE -> XmlFormField.toDate(text);
                default -> text;
            };
        }
    }

    /**
     * Valida los valores contra la definición. No valida lo que cruza datos de
     * dos campos: eso es de la aplicación. Un campo retirado no se exige.
     *
     * @return los problemas, a lo sumo uno por campo; vacío si no hay ninguno.
     * Si el JSON leído estaba mal formado, solo ese problema.
     */
    public List<XmlFormProblem> validate() {
        if (malformed != null) {
            return List.of(malformed);
        }
        List<XmlFormProblem> problems = new ArrayList<>();
        for (XmlFormField field : definition.getFields()) {
            XmlFormProblem.Type type = field.check(get(field.getId()));
            if (type != null) {
                problems.add(new XmlFormProblem(field.getId(), field.getLabel(), type));
            }
        }
        for (String id : getUnknownIds()) {
            problems.add(new XmlFormProblem(id, id, XmlFormProblem.Type.UNKNOWN_FIELD));
        }
        return problems;
    }

    private List<String> getUnknownIds() {
        return values.keySet().stream().filter(id -> definition.getField(id) == null).toList();
    }

    /**
     * Escribe los valores en JSON, con el formulario y la versión con que se
     * cargaron, en el orden de la definición. Un campo vacío no se escribe.
     *
     * @return el JSON, en una línea.
     * @throws IllegalStateException si se leyeron de un JSON mal formado, para
     * no reemplazarlo por uno vacío. Para empezar de nuevo está
     * {@link XmlFormDefinition#newData(Map)}.
     */
    public String toJson() {
        checkReadable();
        JsonObjectBuilder valuesBuilder = Json.createObjectBuilder();
        List<String> ids = new ArrayList<>(definition.getFields().stream().map(XmlFormField::getId).toList());
        ids.addAll(getUnknownIds());
        for (String id : ids) {
            if (get(id) != null) {
                valuesBuilder.add(id, get(id));
            }
        }
        return Json.createObjectBuilder()
                .add(FORM, definition.getId())
                .add(VERSION, version)
                .add(VALUES, valuesBuilder)
                .build().toString();
    }

    private void checkReadable() {
        if (malformed != null) {
            throw new IllegalStateException("El JSON guardado del formulario " + definition.getId()
                    + " está mal formado");
        }
    }

    /**
     * Pasa los datos a la definición vigente, para seguir editándolos. Un campo
     * conserva su valor si su {@code id} sigue en uso; los valores de un campo
     * retirado, o que no está en la definición, se quitan y se devuelven para
     * avisarle al usuario.
     *
     * <p>Si los datos son de otra versión, también se quita y se devuelve el
     * valor que el control de su campo ya no puede mostrar (por ejemplo, una
     * opción que se quitó de la lista). Después, todo campo sin valor toma el
     * inicial, como en {@link XmlFormDefinition#newData(Map)}. Como los vacíos no se
     * guardan, un campo nuevo no se distingue de uno que el usuario dejó
     * vacío. Con la misma versión no se hace ninguna de las dos cosas: un
     * valor que no corresponde lo informa {@link #validate()}.</p>
     *
     * <p>En un JSON que llega de afuera, {@code MALFORMED} y
     * {@code UNKNOWN_FIELD} se controlan <b>antes</b>: después, un campo ajeno
     * ya no está.</p>
     *
     * @param initialValues valores iniciales por {@code id}; puede ser null.
     * @return los campos descartados que tenían valor, con ese valor.
     * @throws IllegalArgumentException si un {@code id} de los valores iniciales
     * no está en la definición.
     * @throws IllegalStateException si se leyeron de un JSON mal formado.
     */
    public Map<XmlFormField, String> upgrade(Map<String, String> initialValues) {
        checkReadable();
        boolean otherVersion = version != definition.getVersion();
        Map<XmlFormField, String> discarded = new LinkedHashMap<>();
        for (XmlFormField field : definition.getFields()) {
            if (field.isRetired() || otherVersion && !field.canShow(get(field.getId()))) {
                discard(field, discarded);
            }
        }
        for (String id : getUnknownIds()) {
            discard(new XmlFormField(id, id, definition.getColumns()), discarded);
        }
        //Después de descartar, para que un campo que perdió su valor tome el inicial
        if (otherVersion) {
            setInitialValues(initialValues);
            version = definition.getVersion();
        }
        return discarded;
    }

    private void discard(XmlFormField field, Map<XmlFormField, String> discarded) {
        String text = get(field.getId());
        if (text != null) {
            discarded.put(field, text);
        }
        values.remove(field.getId());
    }

    /**
     * Pone el valor inicial en los campos en uso que no tienen valor.
     *
     * @param initialValues valores iniciales por {@code id}, que pisan los de
     * la definición; puede ser null.
     * @throws IllegalArgumentException si un {@code id} no está en la
     * definición.
     */
    final void setInitialValues(Map<String, String> initialValues) {
        Map<String, String> initial = initialValues == null ? Map.of() : initialValues;
        initial.keySet().forEach(this::requireField);
        for (XmlFormField field : definition.getActiveFields()) {
            String id = field.getId();
            if (get(id) == null) {
                set(id, initial.containsKey(id) ? initial.get(id) : field.getValue());
            }
        }
    }

    /**
     * Devuelve los datos para mostrarlos en solo lectura, con todo valor
     * guardado aunque la definición haya cambiado. A los campos en uso les suma
     * los retirados que tienen valor y, al final, los que no están en la
     * definición, con el {@code id} como rótulo. Un valor que el control de su
     * campo ya no puede mostrar (por ejemplo, una opción que se quitó de la
     * lista) se ve como texto.
     *
     * <p>Un JSON mal formado no tiene valores que mostrar: ver
     * {@link #validate()}.</p>
     *
     * @return una copia; estos datos no cambian. Que no se pueda escribir lo
     * resuelve la pantalla.
     */
    public XmlFormData readOnlyView() {
        List<XmlFormField> shown = new ArrayList<>();
        for (XmlFormField field : definition.getFields()) {
            String text = get(field.getId());
            if (!field.canShow(text)) {
                shown.add(new XmlFormField(field.getId(), field.getLabel(), definition.getColumns()));
            } else if (text != null || !field.isRetired()) {
                shown.add(field);
            }
        }
        for (String id : getUnknownIds()) {
            if (get(id) != null) {
                shown.add(new XmlFormField(id, id, definition.getColumns()));
            }
        }
        XmlFormData view = new XmlFormData(definition, List.copyOf(shown));
        view.values.putAll(values);
        view.version = version;
        view.malformed = malformed;
        return view;
    }
}
