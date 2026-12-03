package Estructura.Model;

import java.math.BigDecimal;

public class VentaRow {

    private final int folio;
    private final String fecha;
    private final BigDecimal articulos;
    private final BigDecimal total;
    private final String estado;

    public VentaRow(int folio, String fecha, BigDecimal articulos, BigDecimal total, String estado) {
        this.folio = folio;
        this.fecha = fecha;
        this.articulos = articulos;
        this.total = total;
        this.estado = estado;
    }

    public int getFolio() {
        return folio;
    }

    public String getFecha() {
        return fecha;
    }

    public BigDecimal getArticulos() {
        return articulos;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public String getEstado() {
        return estado;
    }
}