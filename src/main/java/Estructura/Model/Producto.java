package Estructura.Model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Producto {

    private int idProducto;
    private String codigoSku;
    private String nombre;
    private String categoria;
    private Integer idArea;
    private String nombreArea;
    private String unidadMedida;
    private BigDecimal costoUnitario;
    private LocalDateTime fechaRegistro;
    private Integer idProveedor;
    private String nombreProveedor;

    public Producto() {
    }

    public Producto(int idProducto, String codigoSku, String nombre, String categoria,
                    Integer idArea, String unidadMedida, BigDecimal costoUnitario,
                    LocalDateTime fechaRegistro, Integer idProveedor) {
        this.idProducto = idProducto;
        this.codigoSku = codigoSku;
        this.nombre = nombre;
        this.categoria = categoria;
        this.idArea = idArea;
        this.unidadMedida = unidadMedida;
        this.costoUnitario = costoUnitario;
        this.fechaRegistro = fechaRegistro;
        this.idProveedor = idProveedor;
    }

    public int getIdProducto() {
        return idProducto;
    }

    public void setIdProducto(int idProducto) {
        this.idProducto = idProducto;
    }

    public String getCodigoSku() {
        return codigoSku;
    }

    public void setCodigoSku(String codigoSku) {
        this.codigoSku = codigoSku;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public Integer getIdArea() {
        return idArea;
    }

    public void setIdArea(Integer idArea) {
        this.idArea = idArea;
    }

    public String getNombreArea() {
        return nombreArea;
    }

    public void setNombreArea(String nombreArea) {
        this.nombreArea = nombreArea;
    }

    public String getUnidadMedida() {
        return unidadMedida;
    }

    public void setUnidadMedida(String unidadMedida) {
        this.unidadMedida = unidadMedida;
    }

    public BigDecimal getCostoUnitario() {
        return costoUnitario;
    }

    public void setCostoUnitario(BigDecimal costoUnitario) {
        this.costoUnitario = costoUnitario;
    }

    public LocalDateTime getFechaRegistro() {
        return fechaRegistro;
    }

    public void setFechaRegistro(LocalDateTime fechaRegistro) {
        this.fechaRegistro = fechaRegistro;
    }

    public Integer getIdProveedor() {
        return idProveedor;
    }

    public void setIdProveedor(Integer idProveedor) {
        this.idProveedor = idProveedor;
    }

    public String getNombreProveedor() {
        return nombreProveedor;
    }

    public void setNombreProveedor(String nombreProveedor) {
        this.nombreProveedor = nombreProveedor;
    }
}