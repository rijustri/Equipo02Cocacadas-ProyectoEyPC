import java.util.ArrayList;

public class Linea {
    final int numero;
    String etiqueta = "";
    String operacion = "";
    final ArrayList<Operando> operandos = new ArrayList<>();

    public Linea(int numero) {
        this.numero = numero;
    }

    public IllegalArgumentException error(String mensaje) {
        return new IllegalArgumentException("Linea " + numero + ": " + mensaje);
    }
}
