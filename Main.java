import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        if (args.length < 1 || args.length > 2) {
            System.err.println("Uso: java Main archivo.asm [salida.hex]");
            System.exit(1);
        }

        try {
            Path entrada = Path.of(args[0]);
            Path destino = Path.of(args.length == 2 ? args[1] : "salida.hex");
            if (Files.exists(destino) && Files.isSameFile(entrada, destino)) {
                throw new IllegalArgumentException("la entrada y la salida deben ser archivos distintos");
            }
            ensamblar(entrada, destino);
        } catch (IOException | IllegalArgumentException error) {
            System.err.println(error.getMessage());
            System.exit(1);
        }
    }

    private static void ensamblar(Path entrada, Path destino) throws IOException {
        Archivo archivo = new Archivo();
        Parser parser = new Parser();
        Hexa hexa = new Hexa();
        Datos datos = new Datos();
        Salida salida = new Salida();
        Secciones secciones = new Secciones();
        TablaSimbolos simbolos = new TablaSimbolos();
        TablaReferencias referencias = new TablaReferencias();
        ArrayList<Linea> globales = new ArrayList<>();

        List<String> texto = archivo.leer(entrada);
        for (int i = 0; i < texto.size(); i++) {
            Linea linea = parser.analizarLinea(AnalizadorLexico.analizarLinea(texto.get(i), i + 1));
            if (!linea.etiqueta.isEmpty()) {
                simbolos.insertar(linea, secciones.actual);
            }

            switch (linea.operacion) {
                case "" -> { }
                case "BITS" -> {
                    Operando operando = linea.operandos.get(0);
                    if (operando.tipo != TipoOperando.INMEDIATO || operando.valor != 32) {
                        throw linea.error("solo se admite BITS 32");
                    }
                }
                case "SECTION" -> {
                    Operando operando = linea.operandos.get(0);
                    if (operando.tipo != TipoOperando.SECCION || !linea.etiqueta.isEmpty()) {
                        throw linea.error("usa SECTION seguida del nombre, por ejemplo .text");
                    }
                    secciones.cambiarSeccion(operando.texto);
                }
                case "GLOBAL" -> {
                    Operando operando = linea.operandos.get(0);
                    if (operando.tipo != TipoOperando.ETIQUETA || operando.bits != 0) {
                        throw linea.error("GLOBAL requiere un nombre de etiqueta");
                    }
                    globales.add(linea);
                }
                case "DB", "DW", "DD" -> secciones.actual.agregar(datos.procesar(linea));
                default -> secciones.actual.agregar(hexa.generar(linea, secciones.actual, simbolos, referencias));
            }
        }

        referencias.resolver(simbolos);
        for (Linea linea : globales) {
            String etiqueta = linea.operandos.get(0).texto;
            if (simbolos.buscar(etiqueta) == null) {
                throw linea.error("etiqueta GLOBAL no definida: " + etiqueta);
            }
        }
        salida.generar(secciones, destino);
        salida.mostrarTablas(simbolos, referencias);
    }
}
