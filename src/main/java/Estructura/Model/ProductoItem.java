package Estructura.Model;

public class ProductoItem {

    private int idProducto;
    private String codigo;
    private String nombre;
    private String categoria;
    private String descripcion; // Mapeado a unidad_Medida en dbo.Productos

    public ProductoItem(int idProducto, String codigo, String nombre, String categoria, String descripcion) {
        this.idProducto = idProducto;
        this.codigo = codigo;
        this.nombre = nombre;
        this.categoria = categoria;
        this.descripcion = descripcion;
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

    public String getDescripcion() {
        return descripcion;
    }
}