package Estructura.Servicios;

import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.view.JasperViewer;

import java.io.File;
import java.io.InputStream;
import java.sql.Connection;
import java.util.HashMap;
import java.util.Map;

public class ReporteService {

    public static void mostrarVistaPrevia(String rutaJrxml, Map<String, Object> parametros) throws Exception {
        try (InputStream stream = ReporteService.class.getResourceAsStream(rutaJrxml);
             Connection conn = ConexionDB.obtenerConexion()) {

            if (stream == null) {
                throw new IllegalStateException("No se encontró la plantilla de reporte: " + rutaJrxml);
            }

            Map<String, Object> params = parametros != null ? new HashMap<>(parametros) : new HashMap<>();
            JasperReport reporteCompilado = JasperCompileManager.compileReport(stream);
            JasperPrint print = JasperFillManager.fillReport(reporteCompilado, params, conn);

            JasperViewer.viewReport(print, false);
        }
    }

    public static File exportarAPdf(String rutaJrxml, Map<String, Object> parametros, String rutaDestinoPdf) throws Exception {
        try (InputStream stream = ReporteService.class.getResourceAsStream(rutaJrxml);
             Connection conn = ConexionDB.obtenerConexion()) {

            if (stream == null) {
                throw new IllegalStateException("No se encontró la plantilla de reporte: " + rutaJrxml);
            }

            Map<String, Object> params = parametros != null ? new HashMap<>(parametros) : new HashMap<>();
            JasperReport reporteCompilado = JasperCompileManager.compileReport(stream);
            JasperPrint print = JasperFillManager.fillReport(reporteCompilado, params, conn);

            File archivoSalida = new File(rutaDestinoPdf);
            if (archivoSalida.getParentFile() != null) {
                archivoSalida.getParentFile().mkdirs();
            }
            JasperExportManager.exportReportToPdfFile(print, archivoSalida.getAbsolutePath());
            return archivoSalida;
        }
    }
}