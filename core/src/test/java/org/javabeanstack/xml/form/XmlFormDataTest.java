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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.javabeanstack.xml.form.XmlFormProblem.Type;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Pruebas unitarias de XmlFormData.
 *
 * @author Jorge Enciso
 */
public class XmlFormDataTest {

    private static final String VERSION_1 = "<form id=\"demo\" version=\"1\" label=\"Demo\" columns=\"2\">"
            + "<field id=\"name\" label=\"Nombre\" inputType=\"text\"/>"
            + "<field id=\"fax\" label=\"Fax\" inputType=\"text\"/>"
            + "<field id=\"telex\" label=\"Télex\" inputType=\"text\"/></form>";
    private static final String VERSION_2 = "<form id=\"demo\" version=\"2\" label=\"Demo\" columns=\"2\">"
            + "<field id=\"country\" label=\"País\" inputType=\"text\" value=\"Paraguay\"/>"
            + "<field id=\"city\" label=\"Ciudad\" inputType=\"text\" value=\"Asunción\"/>"
            + "<field id=\"fax\" label=\"Fax\" inputType=\"text\" retired=\"true\" required=\"true\"/>"
            + "<field id=\"telex\" label=\"Télex\" inputType=\"text\" retired=\"true\"/>"
            + "<field id=\"name\" label=\"Nombre completo\" inputType=\"text\" required=\"true\"/></form>";

    private XmlFormDefinition definition;
    private XmlFormData data;

    @BeforeEach
    public void setUp() throws Exception {
        definition = XmlFormDefinition.parse(XmlFormDefinitionTest.resource("all_controls.xml"));
        data = definition.newData(Map.of("name", "Ana"));
    }

    private static String json(String values) {
        return "{\"form\":\"demo.controls\",\"version\":1,\"values\":" + values + "}";
    }

    private static List<String> ids(XmlFormData data) {
        return data.getFields().stream().map(XmlFormField::getId).toList();
    }

    /** Comprueba que el valor deje un solo problema, con el id y el rótulo de su campo. */
    private void assertProblem(String fieldId, String label, String text, Type type) {
        data.set(fieldId, text);
        assertEquals(List.of(new XmlFormProblem(fieldId, label, type)), data.validate(), text);
    }

    private void assertValid(String fieldId, String text) {
        data.set(fieldId, text);
        assertEquals(List.of(), data.validate(), text);
    }

    private void assertMalformed(String json) {
        XmlFormData read = XmlFormData.parse(definition, json);
        assertEquals(List.of(new XmlFormProblem("demo.controls", "Los cinco controles", Type.MALFORMED)),
                read.validate(), json);
        assertThrows(IllegalStateException.class, read::toJson);
        assertThrows(IllegalStateException.class, () -> read.upgrade(null));
        assertNull(read.get("name"));
    }

    /** Ida y vuelta en los cinco controles. */
    @Test
    public void testIdaYVuelta() {
        data.set("name", " «Ñandú» & <b> \"x\" ");
        data.set("notes", "Línea 1: á é í ó ú ñ\nLínea 2: 'a' & \\ </form> \t €");
        data.set("amount", "123.45");
        data.set("due", "2026-02-28");
        data.set("channel", "phone");
        assertTrue(data.validate().isEmpty());

        XmlFormData read = XmlFormData.parse(definition, data.toJson());

        for (XmlFormField field : definition.getFields()) {
            assertNotNull(read.get(field.getId()));
            assertEquals(data.get(field.getId()), read.get(field.getId()));
        }
        assertEquals(" «Ñandú» & <b> \"x\" ", read.get("name"));
        assertTrue(read.validate().isEmpty());
        assertEquals(data.toJson(), read.toJson());
    }

    @Test
    public void testObligatorio() {
        assertProblem("name", "Nombre", null, Type.REQUIRED);
        assertProblem("name", "Nombre", "", Type.REQUIRED);
        assertProblem("name", "Nombre", " \t\r\n\u00a0\u3000", Type.REQUIRED);
        //También si el espacio viene en el JSON
        assertEquals(Type.REQUIRED,
                XmlFormData.parse(definition, json("{\"name\":\"  \"}")).validate().get(0).type());
    }

    /** El largo se cuenta como en el navegador. */
    @Test
    public void testLargo() {
        assertValid("name", "x".repeat(20));
        assertProblem("name", "Nombre", "x".repeat(21), Type.TOO_LONG);
        //Un emoji son dos
        assertValid("name", "x".repeat(18) + "\uD83D\uDE00");
        assertProblem("name", "Nombre", "x".repeat(19) + "\uD83D\uDE00", Type.TOO_LONG);
        data.set("name", "Ana");
        //Un salto de línea es uno, aunque se envíe como \r\n
        assertValid("notes", "x".repeat(100) + "\r\n" + "x".repeat(99));
        assertEquals("x".repeat(100) + "\n" + "x".repeat(99), data.get("notes"));
        assertProblem("notes", "Observación", "x".repeat(100) + "\r\n" + "x".repeat(100), Type.TOO_LONG);
        XmlFormData read = XmlFormData.parse(definition,
                json("{\"name\":\"Ana\",\"notes\":\"" + "x".repeat(100) + "\\r\\n" + "x".repeat(99) + "\"}"));
        assertTrue(read.validate().isEmpty());
    }

    @Test
    public void testNumero() {
        for (String text : new String[]{"0", "1000", "12.50", "007", " 5 "}) {
            assertValid("amount", text);
        }
        for (String text : new String[]{"abc", "12,5", "1.000,50", "1 000", "0x10", "NaN", "1E999999999", "-"}) {
            assertProblem("amount", "Importe", text, Type.NOT_A_NUMBER);
        }
        for (String text : new String[]{"-0.05", "1000.05", "0.07"}) {
            assertProblem("amount", "Importe", text, Type.OUT_OF_RANGE);
        }
    }

    @Test
    public void testNumeroDemasiadoLargo() {
        //Convertirlo tardaría varios segundos: se rechaza antes, al asignar y al validar
        String digits = "9".repeat(1_000_000);
        assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
            assertProblem("amount", "Importe", digits, Type.NOT_A_NUMBER);
            assertNull(data.getValues().get("amount"));
            XmlFormData read = XmlFormData.parse(definition, json("{\"name\":\"Ana\",\"amount\":\"" + digits + "\"}"));
            assertEquals(List.of(new XmlFormProblem("amount", "Importe", Type.NOT_A_NUMBER)), read.validate());
            assertMalformed("{\"form\":\"demo.controls\",\"version\":" + digits + ",\"values\":{}}");
        });
        //El tope son 100 caracteres
        assertValid("amount", "1." + "0".repeat(98));
        assertProblem("amount", "Importe", "1." + "0".repeat(99), Type.NOT_A_NUMBER);
    }

    @Test
    public void testFecha() {
        assertValid("due", "2026-01-01");
        assertValid("due", "2026-12-31");
        for (String text : new String[]{"31/12/2026", "2026-02-30", "2026-1-1", "20260101", "2026-01-01T00:00", "hoy"}) {
            assertProblem("due", "Vence", text, Type.NOT_A_DATE);
        }
        assertProblem("due", "Vence", "2025-12-31", Type.OUT_OF_RANGE);
        assertProblem("due", "Vence", "2027-01-01", Type.OUT_OF_RANGE);
    }

    @Test
    public void testLista() {
        assertValid("channel", "phone");
        assertValid("channel", null);
        assertProblem("channel", "Medio", "Teléfono", Type.NOT_AN_OPTION);
    }

    @Test
    public void testCampoAjeno() {
        for (String value : new String[]{"x", ""}) {
            XmlFormData read = XmlFormData.parse(definition,
                    json("{\"name\":\"Ana\",\"admin\":\"" + value + "\"}"));
            assertEquals(List.of(new XmlFormProblem("admin", "admin", Type.UNKNOWN_FIELD)), read.validate());
        }
        assertThrows(IllegalArgumentException.class, () -> data.set("admin", "x"));
    }

    @Test
    public void testJsonMalFormado() {
        //No es el JSON que se espera
        for (String text : new String[]{"x", "[]", "\"x\"", "{}", "{\"form\":\"demo.controls\"",
            json("{\"name\":\"Ana\"}") + "x", json("{}") + "{}", json("{\"name\":\"Ana\""), json("[]"), json("null"),
            "[".repeat(100000)}) {
            assertMalformed(text);
        }
        //De otro formulario
        assertMalformed("{\"form\":\"otro\",\"version\":1,\"values\":{\"name\":\"Ana\"}}");
        assertMalformed("{\"form\":1,\"version\":1,\"values\":{}}");
        //Versión
        for (String version : new String[]{"\"1\"", "1.5", "0", "-1", "99999999999", "1E999999999", "null"}) {
            assertMalformed("{\"form\":\"demo.controls\",\"version\":" + version + ",\"values\":{}}");
        }
        //Falta o sobra algo en el primer nivel
        assertMalformed("{\"form\":\"demo.controls\",\"values\":{}}");
        assertMalformed("{\"form\":\"demo.controls\",\"version\":1,\"values\":{},\"label\":\"x\"}");
        //Un valor que no es texto
        for (String value : new String[]{"5", "true", "null", "{}", "[\"a\"]"}) {
            assertMalformed(json("{\"name\":" + value + "}"));
        }
        //Claves repetidas, en los dos niveles
        assertMalformed(json("{\"name\":\"Ana\",\"name\":\"Eva\"}"));
        assertMalformed(json("{\"x\":\"1\",\"x\":\"2\"}"));
        assertMalformed("{\"form\":\"demo.controls\",\"version\":1,\"values\":{},\"values\":{\"name\":\"Ana\"}}");
    }

    @Test
    public void testNadaGuardado() {
        for (String text : new String[]{null, "", " "}) {
            XmlFormData read = XmlFormData.parse(definition, text);
            assertEquals(List.of(new XmlFormProblem("name", "Nombre", Type.REQUIRED)), read.validate());
            assertNull(read.get("channel"));
        }
    }

    /** En el JSON van solo los valores no vacíos. */
    @Test
    public void testJsonLlevaSoloValores() {
        data.set("notes", "   ");
        data.set("amount", "10.50");
        assertEquals("{\"form\":\"demo.controls\",\"version\":1,\"values\":"
                + "{\"name\":\"Ana\",\"amount\":\"10.50\",\"channel\":\"mail\"}}", data.toJson());
        data.set("name", null);
        data.set("amount", "");
        data.set("channel", null);
        assertEquals(json("{}"), data.toJson());
    }

    /** De la versión 1 a la 2. */
    @Test
    public void testPasoDeVersion() {
        XmlFormData old = XmlFormDefinition.parse(VERSION_1).newData(Map.of("name", "Ana", "fax", "123"));
        XmlFormDefinition current = XmlFormDefinition.parse(VERSION_2);
        XmlFormData read = XmlFormData.parse(current, old.toJson());
        assertEquals(1, read.getVersion());

        Map<XmlFormField, String> discarded = read.upgrade(Map.of("country", "Brasil"));

        assertEquals(List.of("Fax=123"),
                discarded.entrySet().stream().map(e -> e.getKey().getLabel() + "=" + e.getValue()).toList());
        assertEquals(List.of("country", "city", "name"), ids(read));
        assertEquals("{\"form\":\"demo\",\"version\":2,\"values\":"
                + "{\"country\":\"Brasil\",\"city\":\"Asunción\",\"name\":\"Ana\"}}", read.toJson());
        assertTrue(read.validate().isEmpty());

        //Con la versión vigente no se vuelve a completar lo que el usuario vació
        read.set("city", null);
        assertTrue(read.upgrade(null).isEmpty());
        assertNull(read.get("city"));
    }

    /** Un valor que el control de la versión nueva no puede mostrar se devuelve: si no, se perdería sin aviso. */
    @Test
    public void testPasoDeVersionDevuelveLoQueElControlNoPuedeMostrar() {
        String fields = "<field id=\"channel\" label=\"Medio\" inputType=\"select\" value=\"mail\">"
                + "<option value=\"mail\" label=\"Correo\"/></field>"
                + "<field id=\"weight\" label=\"Peso\" inputType=\"number\"/>"
                + "<field id=\"height\" label=\"Alto\" inputType=\"number\"/>"
                + "<field id=\"width\" label=\"Ancho\" inputType=\"number\"/></form>";
        XmlFormDefinition current = XmlFormDefinition.parse("<form id=\"demo\" version=\"2\" label=\"Demo\">" + fields);
        String values = ",\"values\":{\"channel\":\"fax\",\"weight\":\"10 kg\",\"height\":\"15\"}}";
        XmlFormData read = XmlFormData.parse(current, "{\"form\":\"demo\",\"version\":1" + values);

        Map<XmlFormField, String> discarded = read.upgrade(null);

        assertEquals(List.of("Medio=fax", "Peso=10 kg"),
                discarded.entrySet().stream().map(e -> e.getKey().getLabel() + "=" + e.getValue()).toList());
        //El que tiene valor inicial lo toma; el otro queda vacío
        assertEquals("{\"form\":\"demo\",\"version\":2,\"values\":{\"channel\":\"mail\",\"height\":\"15\"}}", read.toJson());
        assertTrue(read.validate().isEmpty());

        //Con la misma versión no es un cambio de la definición sino un valor inválido: lo informa validate()
        XmlFormData same = XmlFormData.parse(current, "{\"form\":\"demo\",\"version\":2" + values);
        assertTrue(same.upgrade(null).isEmpty());
        assertEquals(List.of(Type.NOT_AN_OPTION, Type.NOT_A_NUMBER),
                same.validate().stream().map(XmlFormProblem::type).toList());
    }

    @Test
    public void testPasoDeVersionDevuelveElCampoAjeno() {
        XmlFormData read = XmlFormData.parse(XmlFormDefinition.parse(VERSION_2),
                "{\"form\":\"demo\",\"version\":1,\"values\":{\"name\":\"Ana\",\"zz\":\"9\"}}");
        Map<XmlFormField, String> discarded = read.upgrade(null);
        assertEquals("zz", discarded.keySet().iterator().next().getLabel());
        assertEquals(List.of("9"), List.copyOf(discarded.values()));
        assertTrue(read.validate().isEmpty());
    }

    /** En solo lectura se ve todo lo guardado. */
    @Test
    public void testSoloLectura() {
        String stored = "{\"form\":\"demo\",\"version\":1,\"values\":{\"fax\":\"123\",\"name\":\"Ana\",\"zz\":\"9\"}}";
        XmlFormData read = XmlFormData.parse(XmlFormDefinition.parse(VERSION_2), stored);

        XmlFormData view = read.readOnlyView();

        //fax está retirado y tiene valor; telex está retirado y vacío; zz no está en la definición
        assertEquals(List.of("country", "city", "fax", "name", "zz"), ids(view));
        assertEquals("[null, null, Fax: 123, Nombre completo: Ana, zz: 9]", view.getFields().stream()
                .map(f -> view.getValues().get(f.getId()) == null ? null
                        : f.getLabel() + ": " + view.getValues().get(f.getId())).toList().toString());
        //No se completa ni se pierde nada de lo guardado
        assertEquals(stored, view.toJson());
        assertEquals(stored, read.toJson());
        assertEquals(List.of("country", "city", "name"), ids(read));
    }

    @Test
    public void testSoloLecturaMuestraLoQueElControlNoPuede() {
        XmlFormData read = XmlFormData.parse(definition, json("{\"name\":\"a\\nb\",\"amount\":\"10 kg\","
                + "\"due\":\"mañana\",\"channel\":\"fax\"}"));
        XmlFormData view = read.readOnlyView();
        for (String id : new String[]{"name", "amount", "due", "channel"}) {
            assertEquals(read.get(id), view.getValues().get(id));
        }
        assertEquals("Importe", view.getFields().get(2).getLabel());
        assertEquals(XmlFormField.InputType.TEXTAREA, view.getFields().get(2).getInputType());
        assertEquals(XmlFormField.InputType.TEXTAREA, view.getFields().get(1).getInputType());
    }

    /** Lo que hace la pantalla: leer y escribir cada campo por el mapa. */
    @Test
    public void testEnlaceConLosControles() {
        Map<String, Object> values = data.getValues();
        values.put("name", "Eva");
        values.put("notes", "a\r\nb");
        values.put("amount", new BigDecimal("12.50"));
        values.put("due", LocalDate.of(2026, 3, 5));
        values.put("channel", "phone");

        assertEquals("12.50", data.get("amount"));
        assertEquals("2026-03-05", data.get("due"));
        assertEquals(new BigDecimal("12.50"), values.get("amount"));
        assertEquals(LocalDate.of(2026, 3, 5), values.get("due"));
        assertEquals("{name=Eva, notes=a\nb, amount=12.50, due=2026-03-05, channel=phone}", values.toString());
        assertTrue(data.validate().isEmpty());

        //Los controles numéricos mandan texto, a veces con exponente
        values.put("amount", "1E+2");
        assertEquals("100", data.get("amount"));
        values.put("amount", new BigDecimal("0.0000001"));
        assertEquals("0.0000001", data.get("amount"));

        values.put("amount", "abc");
        assertNull(values.get("amount"));
        assertEquals("abc", data.get("amount"));

        values.put("amount", "");
        values.put("due", null);
        assertNull(data.get("amount"));
        assertNull(data.get("due"));
        assertThrows(IllegalArgumentException.class, () -> values.put("admin", "x"));
        assertNull(values.get("admin"));
    }

    /** Se tiene que poder guardar en una vista JSF. */
    @Test
    public void testSerializable() throws Exception {
        data.set("amount", "5");
        for (XmlFormData original : List.of(data, data.readOnlyView(), XmlFormData.parse(definition, "x"))) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
                out.writeObject(original);
            }
            XmlFormData copy;
            try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
                copy = (XmlFormData) in.readObject();
            }
            assertEquals(ids(original), ids(copy));
            assertEquals(original.getValues(), copy.getValues());
            assertEquals(original.validate(), copy.validate());
            copy.set("name", "Otra");
            assertEquals("Otra", copy.getValues().get("name"));
            assertEquals("[mail=Correo, phone=Teléfono]",
                    copy.getDefinition().getField("channel").getOptions().entrySet().toString());
        }
    }
}
