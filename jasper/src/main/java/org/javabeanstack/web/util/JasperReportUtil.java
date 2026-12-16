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
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import jakarta.faces.context.FacesContext;
import javax.naming.NamingException;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperPrintManager;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRMapArrayDataSource;
import net.sf.jasperreports.engine.export.HtmlExporter;
import net.sf.jasperreports.engine.export.ooxml.JRDocxExporter;
import net.sf.jasperreports.engine.export.ooxml.JRXlsxExporter;
import net.sf.jasperreports.engine.util.JRLoader;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleHtmlExporterOutput;
import net.sf.jasperreports.export.SimpleHtmlReportConfiguration;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import net.sf.jasperreports.export.SimpleXlsxReportConfiguration;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import org.javabeanstack.data.IDataQueryModel;
import org.javabeanstack.error.ErrorManager;
import org.javabeanstack.io.IOUtil;
import org.javabeanstack.resources.IAppResource;
import org.javabeanstack.security.model.IUserSession;
import org.javabeanstack.util.Fn;

/**
 * Gestiona las tareas para mostrar un reporte ya sea en formato pdf, excel,
 * word, html u otros.
 *
 * @author Jorge Enciso
 */
public class JasperReportUtil {

    private static final Logger LOGGER = LogManager.getLogger(JasperReportUtil.class);
    private static final String JASPER_VERSION = "7";

    private IAppResource appResource;
    private IUserSession userSession;
    private final String urlInDatabase = "file:///reports/";
    private String fileSystemPath = null;
    private Map<String, Object> defaultParameters = Collections.emptyMap();

    /**
     * Crea la utilidad de reportes para la sesión indicada.
     *
     * @param userSession sesión de usuario.
     */
    public JasperReportUtil(IUserSession userSession) {
        this.userSession = userSession;
    }

    /**
     * Devuelve el servicio de recursos de aplicación.
     *
     * @return servicio de recursos.
     */
    public IAppResource getAppResource() {
        return appResource;
    }

    /**
     * Asigna el servicio de recursos de aplicación.
     *
     * @param appResource servicio de recursos.
     */
    public void setAppResource(IAppResource appResource) {
        this.appResource = appResource;
    }

    /**
     * Devuelve la ruta del sistema de archivos de los reportes.
     *
     * @return ruta del sistema de archivos.
     */
    public String getFileSystemPath() {
        return fileSystemPath;
    }

    /**
     * Asigna la ruta del sistema de archivos de los reportes.
     *
     * @param fileSystemPath ruta del sistema de archivos.
     */
    public void setFileSystemPath(String fileSystemPath) {
        this.fileSystemPath = fileSystemPath;
    }

    /**
     * Devuelve los parámetros por omisión configurados para el llenado de
     * informes (mapa inmutable; vacío si no se configuraron).
     *
     * @return mapa inmutable con los parámetros por omisión.
     */
    public Map<String, Object> getDefaultParameters() {
        return defaultParameters;
    }

    /**
     * Asigna los parámetros por omisión que se aplicarán con
     * {@code putIfAbsent} en todos los caminos de llenado de informes. Todo
     * parámetro pasado explícitamente por quien llama tiene precedencia.
     *
     * @param defaultParameters parámetros por omisión; {@code null} o vacío
     * limpia la configuración previa.
     */
    public void setDefaultParameters(Map<String, Object> defaultParameters) {
        if (defaultParameters == null || defaultParameters.isEmpty()) {
            this.defaultParameters = Collections.emptyMap();
        } else {
            this.defaultParameters = Collections.unmodifiableMap(new HashMap<>(defaultParameters));
        }
    }

    /**
     * Muestra el informe según parametros recibidos.
     *
     * @param report reporte en formato InputStream.
     * @param parameters parametros del reporte.
     * @param data datos a mostrar.
     * @throws JRException
     * @throws IOException
     * @throws NamingException
     */
    public void showReport(InputStream report, Map<String, Object> parameters,
            List<IDataQueryModel> data) throws JRException, IOException, NamingException, Exception {

        Map<String, Object> effectiveParams = mergeParameters(parameters);
        Object reportNameParam = effectiveParams.get("reportname");
        String reporte = reportNameParam != null ? reportNameParam.toString() : "";

        JasperPrint jasperPrint = fill(null, report, effectiveParams, data);
        print(reporte, effectiveParams, jasperPrint);
    }

    /**
     * Genera y muestra un reporte JasperReports con los datos y parámetros indicados.
     *
     * @param reportName nombre del reporte.
     * @param parameters parametros del reporte.
     * @param data datos a mostrar.
     * @param classRef clase de referencia para localizar el recurso del reporte.
     * @throws JRException
     * @throws IOException
     * @throws NamingException
     */
    public void showReport(String reportName, Map<String, Object> parameters,
            List<IDataQueryModel> data,
            Class classRef) throws JRException, IOException, NamingException, Exception {

        if (reportName == null) {
            throw new Exception("El nombre del reporte es nulo o no existe");
        }
        if (!reportName.endsWith(".jasper")) {
            reportName += ".jasper";
        }
        Map<String, Object> effectiveParams = mergeParameters(parameters);
        JasperPrint jasperPrint = fill(reportName, effectiveParams, data, classRef);
        print(reportName, effectiveParams, jasperPrint);
    }

    /**
     * Muestra un informe según parametros recibidos.
     *
     * @param reportName nombre del reporte.
     * @param parameters parametros del reporte.
     * @param jasperPrint gestor de impresión.
     * @throws JRException
     * @throws IOException
     * @throws NamingException
     */
    public void print(String reportName, Map<String, Object> parameters,
            JasperPrint jasperPrint) throws JRException, IOException, NamingException, Exception {
        String reporte;
        if (parameters.containsKey("reportname")) {
            reporte = parameters.get("reportname").toString();
        } else {
            reporte = reportName;
        }
        if (parameters.containsKey("device")) {
            //Comparación por equals (antes era por referencia y solo funcionaba
            //con literales internados) y cadena else-if: cada device ejecuta
            //una única rama.
            if ("printer".equals(String.valueOf(parameters.get("device")))) {
                JasperPrintManager.printReport(jasperPrint, false);
            } else if ("html".equals(parameters.get("device"))) {
                HtmlExporter exporterHTML = new HtmlExporter();
                SimpleExporterInput exporterInput = new SimpleExporterInput(jasperPrint);
                exporterHTML.setExporterInput(exporterInput);
                SimpleHtmlReportConfiguration reportExportConfiguration = new SimpleHtmlReportConfiguration();
                exporterHTML.setConfiguration(reportExportConfiguration);
                HttpServletResponse httpServletResponse = (HttpServletResponse) FacesContext.getCurrentInstance().getExternalContext().getResponse();
                httpServletResponse.setContentType("text/html;charset=UTF-8");
                httpServletResponse.addHeader("Content-disposition", "attachment; filename=" + reporte.replaceAll(".jasper", "") + ".html");
                try (ServletOutputStream servletOutputStream = httpServletResponse.getOutputStream()) {
                    SimpleHtmlExporterOutput simpleHtmlExporterOutput = new SimpleHtmlExporterOutput(servletOutputStream);
                    exporterHTML.setExporterOutput(simpleHtmlExporterOutput);
                    exporterHTML.exportReport();
                    servletOutputStream.flush();
                }
                FacesContext.getCurrentInstance().responseComplete();
            } else if ("doc".equals(parameters.get("device"))) {
                JRDocxExporter exporter = new JRDocxExporter();
                exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
                HttpServletResponse httpServletResponse = (HttpServletResponse) FacesContext.getCurrentInstance().getExternalContext().getResponse();
                httpServletResponse.setContentType("application/vnd.openxmlformats-officedocument.wordprocessingml.document");
                httpServletResponse.setHeader("Content-Disposition", "attachment;filename= " + reporte.replaceAll(".jasper", "") + ".docx");
                try (OutputStream outputStream = httpServletResponse.getOutputStream()) {
                    exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(outputStream));
                    exporter.exportReport();
                    outputStream.flush();
                }
                FacesContext.getCurrentInstance().responseComplete();
            } else if ("pdf".equals(parameters.get("device"))) {
                String target;
                if (parameters.containsKey("target")) {
                    target = parameters.get("target").toString();
                } else {
                    target = "inline";
                }
                HttpServletResponse httpServletResponse = (HttpServletResponse) FacesContext.getCurrentInstance().getExternalContext().getResponse();
                httpServletResponse.setContentType("application/pdf");
                httpServletResponse.addHeader("Content-disposition", target + "; filename=" + reporte.replaceAll(".jasper", "") + ".pdf");
                try (ServletOutputStream servletOutputStream = httpServletResponse.getOutputStream()) {
                    JasperExportManager.exportReportToPdfStream(jasperPrint, servletOutputStream);
                    servletOutputStream.flush();
                }
                FacesContext.getCurrentInstance().responseComplete();
            } else if ("xlsx".equals(parameters.get("device"))
                    || "xls".equals(parameters.get("device"))) {
                // "xls" se acepta por compatibilidad con la rama 1.5.x; se exporta siempre como .xlsx
                JRXlsxExporter exporter = new JRXlsxExporter();
                exporter.setExporterInput(new SimpleExporterInput(jasperPrint));

                HttpServletResponse httpServletResponse = (HttpServletResponse) FacesContext.getCurrentInstance().getExternalContext().getResponse();
                // ContentType correcto para .xlsx
                httpServletResponse.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
                // Extensión de archivo actualizada a .xlsx
                httpServletResponse.setHeader("Content-Disposition", "attachment;filename=" + reporte.replaceAll(".jasper", "") + ".xlsx");

                try (OutputStream outputStream = httpServletResponse.getOutputStream()) {
                    exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(outputStream));

                    // Usamos la configuración específica para XLSX
                    SimpleXlsxReportConfiguration configuration = new SimpleXlsxReportConfiguration();
                    configuration.setOnePagePerSheet(false);
                    configuration.setDetectCellType(true);
                    configuration.setCollapseRowSpan(false);
                    configuration.setWhitePageBackground(false);
                    configuration.setRemoveEmptySpaceBetweenRows(true);

                    exporter.setConfiguration(configuration);
                    exporter.exportReport();

                    outputStream.flush();
                }
                FacesContext.getCurrentInstance().responseComplete();
            } else {
                //Antes un device desconocido era un no-op silencioso: cero
                //salida y sin error.
                throw new Exception("Formato de salida no soportado: " + parameters.get("device"));
            }
        } else {
            JasperPrintManager.printReport(jasperPrint, false);
        }
    }

    /**
     * Convierte los datos a mostrar en un map que interprete el jasper.
     *
     * @param data datos a convertir.
     * @return Datos convertidos en un map.
     */
    protected Map[] convertTo(List<IDataQueryModel> data) {
        Map[] dataRows = new HashMap[data.size()];
        int indice = 0;
        for (IDataQueryModel element : data) {
            Map rowMap = new HashMap();
            for (int j = 0; j < element.getColumnList().length; j++) {
                rowMap.put(element.getColumnName(j), element.getColumn(j));
            }
            dataRows[indice] = rowMap;
            indice++;
        }
        return dataRows;
    }

    /**
     * Devuelve el reporte con el path completo, necesario para generar el
     * informe. Para ello utiliza una variable fileSystemPath, donde se
     * encuentra los caminos a buscar el reporte y el orden de las carpetas en
     * la cual hay una precedencia, luego de no encontrar el reporte busca en la
     * base de datos y por ultimo en el .war.
     *
     * @param reportNameJasper nombre del reporte
     * @return el reporte con el path completo
     */
    public String getFullPathReport(String reportNameJasper) {
        if (reportNameJasper == null) {
            return "";
        }
        reportNameJasper = reportNameJasper.toLowerCase();
        if (reportNameJasper.endsWith(".jrxml")) {
            reportNameJasper = reportNameJasper.replaceAll(".jrxml", ".jasper");
        }
        if (!reportNameJasper.endsWith(".jasper")) {
            reportNameJasper = reportNameJasper.trim() + ".jasper";
        }
        //Buscar en el file system
        String[] path = Fn.nvl(fileSystemPath, "").split(",");
        for (String url : path) {
            try {
                if (url.trim().isEmpty()) {
                    continue;
                }
                url = IOUtil.addbs(url.trim()) + "reports";
                url = IOUtil.addbs(url);
                //Buscar primero en la carpeta de la version y luego en la carpeta base
                String urlVersion = IOUtil.addbs(url + "v" + JASPER_VERSION);
                if (IOUtil.isFileExist(urlVersion + reportNameJasper)) {
                    return urlVersion + reportNameJasper;
                }
                if (IOUtil.isFileExist(url + reportNameJasper)) {
                    return url + reportNameJasper;
                }
            } catch (Exception ex) {
                //Nada
            }
        }
        // Buscar el reporte en la base de datos
        if (getAppResource() != null) {
            String reportNameJrxml = reportNameJasper.replaceAll(".jasper", ".jrxml");
            byte[] report;
            if (reportNameJrxml.endsWith(".jrxml")) {
                // Buscar como  .jrxml en la base y en el directorio
                report = getAppResource().getResourceAsBytes(userSession, urlInDatabase + reportNameJrxml);
                if (report != null && report.length > 0) {
                    LOGGER.info(urlInDatabase + reportNameJrxml);
                    return urlInDatabase + reportNameJrxml;
                }
            }
        }
        return IOUtil.getFileName(reportNameJasper);
    }

    /**
     * Devuelve el reporte en formato JasperReport, busca primero en el
     * fileSystemPath y si no encuentra, en la base de datos y por ultimo en el
     * .war.
     *
     * @param reportNameJasper nombre del reporte
     * @param classRef clase de referencia para busqueda del reporte en el .war.
     * @return el reporte en formato JasperReport
     * @throws JRException
     */
    public JasperReport getJasperReportFrom(String reportNameJasper, Class classRef) throws JRException {
        JasperReport jasperReport = null;
        reportNameJasper = reportNameJasper.toLowerCase();
        if (reportNameJasper.endsWith(".jrxml")) {
            reportNameJasper = reportNameJasper.replaceAll(".jrxml", ".jasper");
        }
        if (!reportNameJasper.endsWith(".jasper")) {
            reportNameJasper = reportNameJasper.trim() + ".jasper";
        }
        //Buscar en el file system
        String[] path = Fn.nvl(fileSystemPath, "").split(",");
        for (String url : path) {
            try {
                if (url.trim().isEmpty()) {
                    continue;
                }
                url = IOUtil.addbs(url.trim()) + "reports";
                url = IOUtil.addbs(url);
                //Buscar primero en la carpeta de la version y luego en la carpeta base
                String urlVersion = IOUtil.addbs(url + "v" + JASPER_VERSION);
                if (IOUtil.isFileExist(urlVersion + reportNameJasper)) {
                    jasperReport = (JasperReport) JRLoader.loadObjectFromFile(urlVersion + reportNameJasper);
                    return jasperReport;
                }
                if (IOUtil.isFileExist(url + reportNameJasper)) {
                    jasperReport = (JasperReport) JRLoader.loadObjectFromFile(url + reportNameJasper);
                    return jasperReport;
                }
            } catch (Exception ex) {
                //Nada
            }
        }
        // Buscar el reporte en la base de datos
        if (getAppResource() != null) {
            String reportNameJrxml = reportNameJasper.replaceAll(".jasper", ".jrxml");
            byte[] report;
            if (reportNameJrxml.endsWith(".jrxml")) {
                // Buscar como  .jrxml en la base y en el directorio
                report = getAppResource().getResourceAsBytes(userSession, urlInDatabase + reportNameJrxml);
                if (report != null && report.length > 0) {
                    //Compilar
                    jasperReport = JasperCompileManager.compileReport(new ByteArrayInputStream(report));
                    LOGGER.info(urlInDatabase + reportNameJrxml);
                    return jasperReport;
                }
            }
        }
        //Buscar dentro del .war
        if (jasperReport == null && classRef != null) {
            // Buscar en la carpeta resource en el proyecto donde se encuentra classRef
            LOGGER.info(reportNameJasper);
            try {
                jasperReport = (JasperReport) JRLoader.loadObject(IOUtil.getResourceAsStream(classRef, "/reports/" + reportNameJasper));
            } catch (NullPointerException e) {
                ErrorManager.showError(e, LOGGER);
                throw new JRException("Es posible que no exista el reporte " + Fn.nvl(reportNameJasper, "").toUpperCase());
            }
        }
        return jasperReport;
    }

    /**
     * Genera el reporte y devuelve el PDF como arreglo de bytes. El envoltorio
     * para descarga (p. ej. un {@code StreamedContent} de PrimeFaces) queda a
     * cargo de la capa JSF del consumidor, para que este módulo no dependa de
     * PrimeFaces.
     *
     * @param reportName nombre del reporte.
     * @param parameters parámetros del reporte.
     * @param data datos a volcar.
     * @param classRef clase de referencia para localizar el recurso del
     * reporte dentro del artefacto desplegado.
     * @return bytes del documento PDF generado.
     * @throws JRException si el reporte no existe o la generación falla.
     * @throws IOException si falla la escritura o lectura de flujos.
     * @throws NamingException si falla la localización de recursos.
     */
    public byte[] getReportPdf(String reportName, Map<String, Object> parameters,
            List<IDataQueryModel> data,
            Class classRef) throws JRException, IOException, NamingException {
        JasperPrint jasperPrint = fill(reportName, parameters, data, classRef);
        return JasperExportManager.exportReportToPdf(jasperPrint);
    }

    /**
     * Genera el reporte y lo devuelve como arreglo de bytes en el formato
     * indicado, sin tocar la respuesta HTTP. Es el camino para los destinos
     * que no son el navegador (correo, carpeta del servidor, base de datos):
     * el envoltorio de entrega queda a cargo del consumidor.
     *
     * <p>
     * Formatos soportados: {@code pdf}, {@code docx} (alias {@code doc}) y
     * {@code html}. El formato de planilla NO pasa por acá: los datos
     * tabulares se exportan con {@code ExcelUtil}/{@code ExcelDataSource}
     * (módulo jbs-poi), no renderizando el diseño del reporte.
     * </p>
     *
     * @param reportName nombre del reporte.
     * @param parameters parametros del reporte.
     * @param data datos a volcar.
     * @param classRef clase de referencia para localizar el recurso del
     * reporte dentro del artefacto desplegado.
     * @param format formato de salida: {@code pdf}, {@code docx} o
     * {@code html}.
     * @return bytes del documento generado.
     * @throws JRException si el reporte no existe o la generación falla.
     * @throws IOException si falla la escritura en memoria.
     * @throws NamingException si falla la localización de recursos.
     */
    public byte[] getReportAs(String reportName, Map<String, Object> parameters,
            List<IDataQueryModel> data, Class classRef, String format)
            throws JRException, IOException, NamingException {
        if (format == null) {
            throw new JRException("Debe indicar el formato de salida (pdf, docx, html)");
        }
        switch (format.toLowerCase()) {
            case "pdf":
                return getReportPdf(reportName, parameters, data, classRef);
            case "docx":
            case "doc": {
                JasperPrint jasperPrint = fill(reportName, parameters, data, classRef);
                JRDocxExporter exporter = new JRDocxExporter();
                exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(buffer));
                exporter.exportReport();
                return buffer.toByteArray();
            }
            case "html": {
                JasperPrint jasperPrint = fill(reportName, parameters, data, classRef);
                HtmlExporter exporter = new HtmlExporter();
                exporter.setExporterInput(new SimpleExporterInput(jasperPrint));
                exporter.setConfiguration(new SimpleHtmlReportConfiguration());
                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                exporter.setExporterOutput(new SimpleHtmlExporterOutput(buffer));
                exporter.exportReport();
                return buffer.toByteArray();
            }
            case "xlsx":
            case "xls":
                throw new JRException("El formato de planilla no se genera desde el reporte: "
                        + "usar ExcelUtil/ExcelDataSource (jbs-poi) sobre los datos");
            default:
                throw new JRException("Formato de salida no soportado: " + format);
        }
    }

    /**
     * Imprime el reporte directamente en la impresora por omisión <b>del
     * servidor</b> (la JVM donde corre la aplicación), sin producir ningún
     * archivo y sin tocar la respuesta HTTP. Para imprimir en el puesto del
     * usuario, el camino es entregar el PDF y que lo imprima el navegador.
     *
     * @param reportName nombre del reporte.
     * @param parameters parametros del reporte.
     * @param data datos a volcar.
     * @param classRef clase de referencia para localizar el recurso del
     * reporte dentro del artefacto desplegado.
     * @throws JRException si el reporte no existe, la generación falla o la
     * impresora no está disponible.
     * @throws IOException si falla la localización de recursos.
     * @throws NamingException si falla la localización de recursos.
     */
    public void printDirect(String reportName, Map<String, Object> parameters,
            List<IDataQueryModel> data, Class classRef)
            throws JRException, IOException, NamingException {
        JasperPrint jasperPrint = fill(reportName, parameters, data, classRef);
        JasperPrintManager.printReport(jasperPrint, false);
    }

    /**
     * Localiza el reporte y lo llena con los datos y parámetros indicados,
     * aplicando los parámetros por omisión con {@code putIfAbsent}.
     *
     * @param reportName nombre del reporte (la extensión .jasper se completa
     * si falta).
     * @param parameters parametros del reporte.
     * @param data datos a volcar.
     * @param classRef clase de referencia para localizar el recurso del
     * reporte dentro del artefacto desplegado.
     * @return reporte llenado, listo para exportar o imprimir.
     * @throws JRException si el reporte no existe o el llenado falla.
     */
    private JasperPrint fill(String reportName, Map<String, Object> parameters,
            List<IDataQueryModel> data, Class classRef) throws JRException {
        if (Fn.nvl(reportName, "").isEmpty()) {
            throw new JRException("El nombre del reporte es nulo o vacío");
        }
        if (!reportName.endsWith(".jasper")) {
            reportName += ".jasper";
        }
        JasperReport jasper = getJasperReportFrom(reportName, classRef);
        return fill(jasper, null, parameters, data);
    }

    /**
     * Punto único de llenado de reportes (compartido por {@code showReport},
     * {@code getReportPdf}, {@code getReportAs} y {@code printDirect}). Combina
     * los parámetros de la llamada con los parámetros por omisión mediante
     * {@link #mergeParameters(Map)}.
     */
    private JasperPrint fill(JasperReport jasper, InputStream reportStream,
            Map<String, Object> parameters, List<IDataQueryModel> data) throws JRException {
        Map[] dataRows = convertTo(data);
        Map<String, Object> effectiveParams = mergeParameters(parameters);
        if (jasper != null) {
            return JasperFillManager.fillReport(jasper, effectiveParams, new JRMapArrayDataSource(dataRows));
        }
        return JasperFillManager.fillReport(reportStream, effectiveParams, new JRMapArrayDataSource(dataRows));
    }

    /**
     * Construye una copia mutable de los parámetros recibidos y agrega los
     * parámetros por omisión con {@code putIfAbsent}, respetando todo valor
     * explícito del llamador y sin mutar el mapa original (soporta {@code null}
     * o mapas inmutables).
     *
     * @param parameters parámetros del llamador (puede ser {@code null}).
     * @return nuevo mapa mutable listo para el llenado.
     */
    protected Map<String, Object> mergeParameters(Map<String, Object> parameters) {
        Map<String, Object> merged = new HashMap<>();
        if (parameters != null) {
            merged.putAll(parameters);
        }
        if (defaultParameters != null && !defaultParameters.isEmpty()) {
            defaultParameters.forEach(merged::putIfAbsent);
        }
        return merged;
    }
}

