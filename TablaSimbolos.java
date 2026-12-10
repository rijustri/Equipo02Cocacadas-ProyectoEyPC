import java.util.ArrayList;

public class TablaSimbolos {
    final ArrayList<Simbolo> simbolos = new ArrayList<>();

    public void insertar(Linea linea, Seccion seccion) {
        if (buscar(linea.etiqueta) != null) {
            throw linea.error("etiqueta duplicada: " + linea.etiqueta);
        }
        simbolos.add(new Simbolo(linea.etiqueta, seccion));
    }

    public Simbolo buscar(String etiqueta) {
        for (Simbolo simbolo : simbolos) {
            if (simbolo.nombre.equals(etiqueta)) {
                return simbolo;
            }
        }
        return null;
    }
}
