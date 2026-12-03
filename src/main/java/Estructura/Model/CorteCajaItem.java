package Estructura.Model;

import java.math.BigDecimal;

public class CorteCajaItem {

    private final int folio;
    private final String fecha;
    private final BigDecimal total;
    private final BigDecimal diferencia;

    public CorteCajaItem(int folio, String fecha, BigDecimal total, BigDecimal diferencia) {
        this.folio = folio;
        this.fecha = fecha;
        this.total = total;
        this.diferencia = diferencia;
    }

    public int getFolio() {
        return folio;
    }

    public String getFecha() {
        return fecha;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public BigDecimal getDiferencia() {
        return diferencia;
    }
}