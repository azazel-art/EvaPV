package Estructura.Model;

import java.math.BigDecimal;

public class MenuItemRow {

    private final int idProducto;
    private final String codigo;
    private final String nombre;
    private final String categoria;
    private final BigDecimal precio;
    private final String estado;

    public MenuItemRow(int idProducto, String codigo, String nombre, String categoria, BigDecimal precio, String estado) {
        this.idProducto = idProducto;
        this.codigo = codigo;
        this.nombre = nombre;
        this.categoria = categoria;
        this.precio = precio;
        this.estado = estado;
    }

    public int getIdProducto() {
        return idProducto;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getCategoria() {
        return categoria;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public String getEstado() {
        return estado;
    }
}