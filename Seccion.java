import java.util.ArrayList;

public class Seccion {
    final String nombre;
    final ArrayList<Byte> bytes = new ArrayList<>();
    final ArrayList<Integer> bloques = new ArrayList<>();

    public Seccion(String nombre) {
        this.nombre = nombre;
    }

    public int direccion() {
        return bytes.size();
    }

    public void agregar(byte[] nuevos) {
        if (nuevos.length > 0) {
            bloques.add(nuevos.length);
        }
        for (byte valor : nuevos) {
            bytes.add(valor);
        }
    }

    public void parchar(int posicion, byte[] nuevos) {
        for (int i = 0; i < nuevos.length; i++) {
            bytes.set(posicion + i, nuevos[i]);
        }
    }
}
