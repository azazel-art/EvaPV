package Estructura.Servicios;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public class SqlQueryLoader {

    private final Map<String, String> consultas = new HashMap<>();

    public SqlQueryLoader(String recursoSql) {
        cargarArchivo(recursoSql);
    }

    private void cargarArchivo(String recursoSql) {
        InputStream is = getClass().getResourceAsStream(recursoSql);
        if (is == null) {
            throw new IllegalArgumentException("No se encontró el archivo SQL en recursos: " + recursoSql);
        }

        String claveActual = null;
        StringBuilder buffer = new StringBuilder();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String linea;
            while ((linea = reader.readLine()) != null) {
                String trimmed = linea.trim();
                if (trimmed.startsWith("-- @name:")) {
                    if (claveActual != null) {
                        consultas.put(claveActual, buffer.toString().trim());
                        buffer.setLength(0);
                    }
                    claveActual = trimmed.substring("-- @name:".length()).trim();
                } else if (claveActual != null) {
                    buffer.append(linea).append("\n");
                }
            }
            if (claveActual != null) {
                consultas.put(claveActual, buffer.toString().trim());
            }
        } catch (IOException e) {
            throw new IllegalStateException("Error al leer el archivo SQL: " + recursoSql, e);
        }
    }

    public String obtener(String nombreConsulta) {
        String sql = consultas.get(nombreConsulta);
        if (sql == null || sql.isBlank()) {
            throw new IllegalArgumentException("No existe la consulta '" + nombreConsulta + "' en el archivo SQL.");
        }
        return sql;
    }
}