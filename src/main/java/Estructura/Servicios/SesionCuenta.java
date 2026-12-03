package Estructura.Servicios;

public class SesionCuenta {

    private static Integer idCuentaActiva;
    private static String codigoCuentaActiva;
    private static String nombreCuentaActiva;
    private static String mesaActiva;
    private static int personasActiva;

    public static void seleccionarCuenta(int id, String codigo, String nombre, String mesa, int personas) {
        idCuentaActiva = id;
        codigoCuentaActiva = codigo;
        nombreCuentaActiva = nombre;
        mesaActiva = mesa;
        personasActiva = personas;
    }

    public static void limpiar() {
        idCuentaActiva = null;
        codigoCuentaActiva = null;
        nombreCuentaActiva = null;
        mesaActiva = null;
        personasActiva = 0;
    }

    public static boolean hayCuentaActiva() {
        return idCuentaActiva != null;
    }

    public static Integer getIdCuentaActiva() {
        return idCuentaActiva;
    }

    public static String getCodigoCuentaActiva() {
        return codigoCuentaActiva;
    }

    public static String getNombreCuentaActiva() {
        return nombreCuentaActiva;
    }

    public static String getMesaActiva() {
        return mesaActiva;
    }

    public static int getPersonasActiva() {
        return personasActiva;
    }

    public static String getResumenEtiqueta() {
        if (!hayCuentaActiva()) {
            return "Sin cuenta seleccionada";
        }
        return codigoCuentaActiva + " • " + nombreCuentaActiva + " (Mesa " + mesaActiva + " • " + personasActiva + " pers.)";
    }
}