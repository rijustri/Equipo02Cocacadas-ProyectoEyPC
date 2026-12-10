import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Salida {
    public void generar(Secciones secciones, Path destino) throws IOException {
        StringBuilder texto = new StringBuilder();
        for (Seccion seccion : secciones.lista) {
            texto.append(seccion.nombre).append('\n');
            int posicion = 0;
            for (int cantidad : seccion.bloques) {
                for (int i = 0; i < cantidad; i++) {
                    if (i > 0) {
                        texto.append(' ');
                    }
                    texto.append(String.format("%02X", seccion.bytes.get(posicion++) & 0xFF));
                }
                texto.append('\n');
            }
        }
        Files.writeString(destino, texto.toString());
        System.out.print(texto);
    }

    public void mostrarTablas(TablaSimbolos simbolos, TablaReferencias referencias) {
        System.out.println("\nSimbolos (etiqueta | seccion | direccion | usada)");
        for (Simbolo simbolo : simbolos.simbolos) {
            System.out.printf("%s - %s - %d - %s%n", simbolo.nombre, simbolo.seccion.nombre,
                    simbolo.direccion, simbolo.usada ? "si" : "no");
            if (!simbolo.usada) {
                System.err.println("etiqueta sin usar: " + simbolo.nombre);
            }
        }

        System.out.println("\nReferencias pendientes al leer (etiqueta - seccion - posicion"
                + " - siguiente - tamano - linea - resuelta)");
        for (Referencia referencia : referencias.pendientes) {
            System.out.printf("%s - %s - %d - %d - %d - %d - %s%n", referencia.etiqueta,
                    referencia.seccion.nombre, referencia.posicion, referencia.siguiente,
                    referencia.tamano, referencia.origen.numero, referencia.resuelta ? "si" : "no");
        }
    }
}
