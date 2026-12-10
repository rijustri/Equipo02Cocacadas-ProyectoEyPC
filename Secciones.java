import java.util.ArrayList;

public final class Secciones {
    final ArrayList<Seccion> lista = new ArrayList<>();
    Seccion actual;

    public Secciones() {
        cambiarSeccion(".text");
    }

    public void cambiarSeccion(String nombre) {
        nombre = nombre.toLowerCase();
        for (Seccion seccion : lista) {
            if (seccion.nombre.equals(nombre)) {
                actual = seccion;
                return;
            }
        }
        actual = new Seccion(nombre);
        lista.add(actual);
    }
}
