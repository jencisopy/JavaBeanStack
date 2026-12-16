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
package org.javabeanstack.web.util;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import net.sf.jasperreports.engine.JRParameter;
import net.sf.jasperreports.engine.JRPrintElement;
import net.sf.jasperreports.engine.JRPrintPage;
import net.sf.jasperreports.engine.JRPrintText;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.util.DefaultFormatFactory;
import net.sf.jasperreports.engine.util.JRSaver;

import org.javabeanstack.data.IDataQueryModel;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Pruebas unitarias de parámetros por omisión y llenado unificado en
 * {@link JasperReportUtil} (REGSES §3.1.2, RNF5).
 */
public class JasperReportUtilDefaultParametersTest {

    private static final String JRXML_MINIMO = """
            <jasperReport name="test_default_params" language="java" pageWidth="595" pageHeight="842" columnWidth="555" leftMargin="20" rightMargin="20" topMargin="20" bottomMargin="20">
                <field name="monto" class="java.math.BigDecimal"/>
                <detail>
                    <band height="25">
                        <element kind="textField" x="0" y="0" width="200" height="20" pattern="#,##0.00">
                            <expression><![CDATA[$F{monto}]]></expression>
                        </element>
                        <element kind="textField" x="210" y="0" width="200" height="20">
                            <expression><![CDATA[$P{REPORT_LOCALE}.toString()]]></expression>
                        </element>
                    </band>
                </detail>
            </jasperReport>
            """;

    private IDataQueryModel row(String[] columns, Object[] values) {
        return (IDataQueryModel) Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class[]{IDataQueryModel.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getColumnList" -> columns;
                    case "getColumnName" -> columns[(Integer) args[0]];
                    case "getColumn" -> (args[0] instanceof Integer) ? values[(Integer) args[0]] : null;
                    default -> null;
                });
    }

    private static DefaultFormatFactory factoryConSeparadores(char decimal, char miles) {
        return new DefaultFormatFactory() {
            @Override
            public NumberFormat createNumberFormat(String pattern, Locale locale) {
                NumberFormat nf = super.createNumberFormat(pattern, locale);
                if (nf instanceof DecimalFormat df) {
                    DecimalFormatSymbols symbols = df.getDecimalFormatSymbols();
                    symbols.setDecimalSeparator(decimal);
                    symbols.setGroupingSeparator(miles);
                    df.setDecimalFormatSymbols(symbols);
                }
                return dfOrNf(nf);
            }

            private NumberFormat dfOrNf(NumberFormat nf) {
                return nf;
            }
        };
    }

    private static JasperReport compilarMinimo() throws Exception {
        return JasperCompileManager.compileReport(
                new ByteArrayInputStream(JRXML_MINIMO.getBytes(StandardCharsets.UTF_8)));
    }

    private static String extraerTextos(JasperPrint jp) {
        StringBuilder sb = new StringBuilder();
        for (JRPrintPage page : jp.getPages()) {
            for (JRPrintElement el : page.getElements()) {
                if (el instanceof JRPrintText txt) {
                    sb.append(txt.getFullText()).append('|');
                }
            }
        }
        return sb.toString();
    }

    @Test
    public void testCopiaDefensivaYMergeParameters() {
        JasperReportUtil util = new JasperReportUtil(null);
        assertTrue(util.getDefaultParameters().isEmpty());

        Map<String, Object> entrada = new HashMap<>();
        entrada.put(JRParameter.REPORT_LOCALE, Locale.forLanguageTag("es-PY"));
        entrada.put("k1", "v1");
        util.setDefaultParameters(entrada);

        // Mutar el mapa de entrada no altera el estado interno
        entrada.put("k1", "mutado");
        assertEquals("v1", util.getDefaultParameters().get("k1"));
        assertThrows(UnsupportedOperationException.class,
                () -> util.getDefaultParameters().put("otro", "x"));

        // Mapa del llamador nulo
        Map<String, Object> desdeNull = util.mergeParameters(null);
        assertEquals(Locale.forLanguageTag("es-PY"), desdeNull.get(JRParameter.REPORT_LOCALE));
        assertEquals("v1", desdeNull.get("k1"));

        // Mapa del llamador inmutable y precedencia (putIfAbsent)
        Map<String, Object> inmutable = Map.of(JRParameter.REPORT_LOCALE, Locale.US, "extra", 42);
        Map<String, Object> combinado = util.mergeParameters(inmutable);
        assertEquals(Locale.US, combinado.get(JRParameter.REPORT_LOCALE), "El valor explícito del llamador no debe pisarse");
        assertEquals("v1", combinado.get("k1"));
        assertEquals(42, combinado.get("extra"));

        // Limpiar con null
        util.setDefaultParameters(null);
        assertTrue(util.getDefaultParameters().isEmpty());
    }

    @Test
    public void testSinParametrosPorOmisionIdenticoAHoy(@TempDir Path tempDir) throws Exception {
        Path reportsDir = Files.createDirectories(tempDir.resolve("reports"));
        JasperReport compiled = compilarMinimo();
        JRSaver.saveObject(compiled, reportsDir.resolve("minimo.jasper").toFile());

        JasperReportUtil util = new JasperReportUtil(null);
        util.setFileSystemPath(tempDir.toString());

        List<IDataQueryModel> data = Collections.singletonList(
                row(new String[]{"monto"}, new Object[]{new BigDecimal("1234567.89")}));

        // Sin defaultParameters, getReportAs("html") usa el locale por omisión de la JVM (comportamiento histórico)
        byte[] htmlBytes = util.getReportAs("minimo", new HashMap<>(), data, null, "html");
        String html = new String(htmlBytes, StandardCharsets.UTF_8);

        DecimalFormat dfJvm = new DecimalFormat("#,##0.00");
        String esperado = dfJvm.format(new BigDecimal("1234567.89"));
        assertTrue(html.contains(esperado), "Sin defaults debe formatear igual que la JVM (" + esperado + ")");
        assertTrue(html.contains(Locale.getDefault().toString()));
    }

    @Test
    public void testParametrosPorOmisionAplicadosYNoPisanExplicito(@TempDir Path tempDir) throws Exception {
        Path reportsDir = Files.createDirectories(tempDir.resolve("reports"));
        JasperReport compiled = compilarMinimo();
        Path jasperPath = reportsDir.resolve("minimo.jasper");
        JRSaver.saveObject(compiled, jasperPath.toFile());

        List<IDataQueryModel> data = Collections.singletonList(
                row(new String[]{"monto"}, new Object[]{new BigDecimal("1234567.89")}));

        AtomicReference<JasperPrint> capturado = new AtomicReference<>();
        JasperReportUtil util = new JasperReportUtil(null) {
            @Override
            public void print(String reportName, Map<String, Object> parameters, JasperPrint jasperPrint) {
                capturado.set(jasperPrint);
            }
        };
        util.setFileSystemPath(tempDir.toString());

        Map<String, Object> defaults = new HashMap<>();
        defaults.put(JRParameter.REPORT_LOCALE, Locale.forLanguageTag("es-BO"));
        defaults.put(JRParameter.REPORT_FORMAT_FACTORY, factoryConSeparadores('.', '\''));
        util.setDefaultParameters(defaults);

        // 1) getReportAs("html") aplica defaults
        String html = new String(util.getReportAs("minimo", Map.of(), data, null, "html"), StandardCharsets.UTF_8);
        assertTrue(html.contains("1&#39;234&#39;567.89") || html.contains("1'234'567.89"),
                "HTML debe usar los separadores de defaultParameters: " + html);
        assertTrue(html.contains("es_BO"));

        // 2) showReport(String, ...) aplica defaults
        capturado.set(null);
        util.showReport("minimo", Map.of(), data, null);
        assertNotNull(capturado.get());
        String txtShowStr = extraerTextos(capturado.get());
        assertTrue(txtShowStr.contains("1'234'567.89"), "showReport(String) debe aplicar defaults: " + txtShowStr);
        assertTrue(txtShowStr.contains("es_BO"));

        // 3) showReport(InputStream, ...) aplica defaults
        capturado.set(null);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        JRSaver.saveObject(compiled, baos);
        util.showReport(new ByteArrayInputStream(baos.toByteArray()), Map.of("reportname", "minimo"), data);
        assertNotNull(capturado.get());
        String txtShowStream = extraerTextos(capturado.get());
        assertTrue(txtShowStream.contains("1'234'567.89"), "showReport(InputStream) debe aplicar defaults: " + txtShowStream);
        assertTrue(txtShowStream.contains("es_BO"));

        // 4) Parámetro explícito del llamador NO se pisa (putIfAbsent)
        capturado.set(null);
        Map<String, Object> explicito = Map.of(
                JRParameter.REPORT_LOCALE, Locale.US,
                JRParameter.REPORT_FORMAT_FACTORY, factoryConSeparadores(',', '.'));
        util.showReport("minimo", explicito, data, null);
        String txtExplicito = extraerTextos(capturado.get());
        assertTrue(txtExplicito.contains("1.234.567,89"), "FormatFactory explícito no debe pisarse: " + txtExplicito);
        assertTrue(txtExplicito.contains("en_US"), "Locale explícito no debe pisarse: " + txtExplicito);

        // 5) getReportAs("docx") también pasa por el llenado común (genera DOCX/ZIP válido)
        byte[] docx = util.getReportAs("minimo", Map.of(), data, null, "docx");
        assertNotNull(docx);
        assertTrue(docx.length > 100 && docx[0] == 'P' && docx[1] == 'K',
                "DOCX debe ser un archivo ZIP válido");
    }
}
