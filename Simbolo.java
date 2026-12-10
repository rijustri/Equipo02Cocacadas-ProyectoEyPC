public class Simbolo {
    final String nombre;
    final Seccion seccion;
    final int direccion;
    boolean usada;

    public Simbolo(String nombre, Seccion seccion) {
        this.nombre = nombre;
        this.seccion = seccion;
        this.direccion = seccion.direccion();
    }
}
