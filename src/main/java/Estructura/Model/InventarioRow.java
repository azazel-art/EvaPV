package Estructura.Model;

import java.math.BigDecimal;

public class InventarioRow {

    private final String codigo;
    private final String producto;
    private final BigDecimal stock;
    private final BigDecimal precioCompra;
    private final BigDecimal precioVenta;

    public InventarioRow(String codigo, String producto, BigDecimal stock,
                         BigDecimal precioCompra, BigDecimal precioVenta) {
        this.codigo = codigo;
        this.producto = producto;
        this.stock = stock;
        this.precioCompra = precioCompra;
        this.precioVenta = precioVenta;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getProducto() {
        return producto;
    }

    public BigDecimal getStock() {
        return stock;
    }

    public BigDecimal getPrecioCompra() {
        return precioCompra;
    }

    public BigDecimal getPrecioVenta() {
        return precioVenta;
    }
}