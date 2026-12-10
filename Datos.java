import java.util.ArrayList;

public class Datos {
    public byte[] procesar(Linea linea) {
        int cantidad = switch (linea.operacion) {
            case "DB" -> 1;
            case "DW" -> 2;
            default -> 4; // DD
        };

        ArrayList<Byte> bytes = new ArrayList<>();
        for (Operando operando : linea.operandos) {
            if (operando.tipo == TipoOperando.CADENA) {
                escribirCadena(linea, bytes, operando.texto, cantidad);
            } else if (operando.tipo == TipoOperando.INMEDIATO) {
                if (!Hexa.cabeEnCampo(operando.valor, cantidad * 8)) {
                    throw linea.error("dato fuera de rango para " + linea.operacion);
                }
                Hexa.agregarBytes(bytes, Hexa.littleEndian(operando.valor, cantidad));
            } else {
                throw linea.error("se esperaba un numero o una cadena en " + linea.operacion);
            }
        }
        return Hexa.convertirArreglo(bytes);
    }

    private void escribirCadena(Linea linea, ArrayList<Byte> bytes, String cadena, int cantidad) {
        for (int i = 0; i < cadena.length(); i++) {
            char letra = cadena.charAt(i);
            if (letra > 127) {
                throw linea.error("la cadena debe contener solo caracteres ASCII");
            }
            bytes.add((byte) letra);
        }
        int restantes = (cantidad - cadena.length() % cantidad) % cantidad;
        for (int i = 0; i < restantes; i++) {
            bytes.add((byte) 0);
        }
    }
}
