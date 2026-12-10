import java.util.ArrayList;

public class TablaReferencias {
    final ArrayList<Referencia> pendientes = new ArrayList<>();

    public void resolver(TablaSimbolos simbolos) {
        for (Referencia referencia : pendientes) {
            Simbolo simbolo = simbolos.buscar(referencia.etiqueta);
            if (simbolo == null) {
                throw referencia.origen.error("etiqueta no definida: " + referencia.etiqueta);
            }
            byte[] bytes = referencia.desplazamiento(simbolo);
            referencia.seccion.parchar(referencia.posicion, bytes);
            referencia.resuelta = true;
        }
    }
}
