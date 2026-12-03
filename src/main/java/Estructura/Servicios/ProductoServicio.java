package Estructura.Servicios;

import Estructura.Model.Producto;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class ProductoServicio {

    public List<Producto> listarProductos() throws SQLException {
        String sql = """
                SELECT p.id_Producto,
                       p.codigo_SKU,
                       p.nombre,
                       p.categoria,
                       p.id_Area,
                       a.nombre_Area,
                       p.unidad_Medida,
                       p.costo_Unitario,
                       p.fecha_Registro,
                       p.id_Proveedor,
                       pr.nombre_Empresa
                FROM dbo.Productos p
                LEFT JOIN dbo.Areas a ON p.id_Area = a.id_Area
                LEFT JOIN dbo.Proveedores pr ON p.id_Proveedor = pr.id_Proveedor
                ORDER BY p.id_Producto DESC
                """;

        List<Producto> lista = new ArrayList<>();

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Producto p = new Producto();
                p.setIdProducto(rs.getInt("id_Producto"));
                p.setCodigoSku(rs.getString("codigo_SKU"));
                p.setNombre(rs.getString("nombre"));
                p.setCategoria(rs.getString("categoria"));

                int idArea = rs.getInt("id_Area");
                p.setIdArea(rs.wasNull() ? null : idArea);
                p.setNombreArea(rs.getString("nombre_Area"));

                p.setUnidadMedida(rs.getString("unidad_Medida"));
                p.setCostoUnitario(rs.getBigDecimal("costo_Unitario"));

                Timestamp ts = rs.getTimestamp("fecha_Registro");
                if (ts != null) {
                    p.setFechaRegistro(ts.toLocalDateTime());
                }

                int idProv = rs.getInt("id_Proveedor");
                p.setIdProveedor(rs.wasNull() ? null : idProv);
                p.setNombreProveedor(rs.getString("nombre_Empresa"));

                lista.add(p);
            }
        }

        return lista;
    }

    public boolean insertarProducto(Producto p) throws SQLException {
        String sql = """
                INSERT INTO dbo.Productos
                    (codigo_SKU, nombre, categoria, id_Area, unidad_Medida, costo_Unitario, id_Proveedor)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;

        try (Connection conn = ConexionDB.obtenerConexion();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (p.getCodigoSku() == null || p.getCodigoSku().isBlank()) {
                ps.setNull(1, Types.VARCHAR);
            } else {
                ps.setString(1, p.getCodigoSku().trim());
            }

            ps.setString(2, p.getNombre().trim());
            ps.setString(3, p.getCategoria().trim());

            if (p.getIdArea() == null) {
                ps.setNull(4, Types.INTEGER);
            } else {
                ps.setInt(4, p.getIdArea());
            }

            ps.setString(5, p.getUnidadMedida().trim());
            ps.setBigDecimal(6, p.getCostoUnitario());

            if (p.getIdProveedor() == null) {
                ps.setNull(7, Types.INTEGER);
            } else {
                ps.setInt(7, p.getIdProveedor());
            }

            return ps.executeUpdate() > 0;
        }
    }
}