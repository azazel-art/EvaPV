package Estructura.Model;

import java.math.BigDecimal;

public class DevolucionItem {

    private final String ticket;
    private final String fecha;
    private final String motivo;
    private final BigDecimal monto;

    public DevolucionItem(String ticket, String fecha, String motivo, BigDecimal monto) {
        this.ticket = ticket;
        this.fecha = fecha;
        this.motivo = motivo;
        this.monto = monto;
    }

    public String getTicket() {
        return ticket;
    }

    public String getFecha() {
        return fecha;
    }

    public String getMotivo() {
        return motivo;
    }

    public BigDecimal getMonto() {
        return monto;
    }
}