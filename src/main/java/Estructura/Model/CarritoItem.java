package Estructura.Model;

import java.math.BigDecimal;

public class CarritoItem {

    private final int idProducto;
    private final String codigo;
    private final String producto;
    private final BigDecimal cantidad;
    private final BigDecimal precio;
    private final BigDecimal subtotal;

    public CarritoItem(int idProducto, String codigo, String producto,
                       BigDecimal cantidad, BigDecimal precio, BigDecimal subtotal) {
        this.idProducto = idProducto;
        this.codigo = codigo;
        this.producto = producto;
        this.cantidad = cantidad;
        this.precio = precio;
        this.subtotal = subtotal;
    }

    public int getIdProducto() {
        return idProducto;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getProducto() {
        return producto;
    }

    public BigDecimal getCantidad() {
        return cantidad;
    }

    public BigDecimal getPrecio() {
        return precio;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }
}