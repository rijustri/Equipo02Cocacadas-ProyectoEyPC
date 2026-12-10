import java.util.ArrayList;

public class AnalizadorLexico {

    public static ArrayList<Token> analizarLinea(String linea, int numeroLinea) {
        ArrayList<Token> listaTokens = new ArrayList<>();
        String palabraActual = "";
        int columnaInicio = 1;

        for (int i = 0; i < linea.length(); i++) {
            char c = linea.charAt(i);
            int columnaActual = i + 1;

            // Para comentarios
            if (c == ';') {
                if (!palabraActual.isEmpty()) {
                    agregarToken(listaTokens, palabraActual, numeroLinea, columnaInicio);
                    palabraActual = "";
                }
                String comentario = linea.substring(i);
                listaTokens.add(new Token(TipoToken.TOKEN_COMENTARIO, comentario, numeroLinea, columnaActual));
                break;
            }

            if (c == '\'' || c == '"') {
                if (!palabraActual.isEmpty()) {
                    agregarToken(listaTokens, palabraActual, numeroLinea, columnaInicio);
                    palabraActual = "";
                }

                int inicioCadena = i;
                i++;
                while (i < linea.length() && linea.charAt(i) != c) {
                    i++;
                }
                if (i == linea.length()) {
                    throw new IllegalArgumentException("Error lexico en linea " + numeroLinea
                            + ", columna " + columnaActual + ": cadena sin cerrar");
                }
                String cadena = linea.substring(inicioCadena, i + 1);
                listaTokens.add(new Token(TipoToken.TOKEN_CADENA, cadena, numeroLinea, columnaActual));
            } else if (c == ':') {
                if (palabraActual.isEmpty()) {
                    columnaInicio = columnaActual;
                }
                agregarToken(listaTokens, palabraActual + c, numeroLinea, columnaInicio);
                palabraActual = "";
            } else if (c == ' ' || c == '\t') {
                if (!palabraActual.isEmpty()) {
                    agregarToken(listaTokens, palabraActual, numeroLinea, columnaInicio);
                    palabraActual = "";
                }
            } else if (c == '[' || c == ']' || c == ',' || c == '+' || c == '-' || c == '*' || c == '/') {
                if (!palabraActual.isEmpty()) {
                    agregarToken(listaTokens, palabraActual, numeroLinea, columnaInicio);
                    palabraActual = "";
                }
                agregarToken(listaTokens, String.valueOf(c), numeroLinea, columnaActual);
            } else {
                if (palabraActual.isEmpty()) {
                    columnaInicio = columnaActual;
                }
                palabraActual += c;
            }
        }

        if (!palabraActual.isEmpty()) {
            agregarToken(listaTokens, palabraActual, numeroLinea, columnaInicio);
        }

        listaTokens.add(new Token(TipoToken.TOKEN_FIN_LINEA, "\\n", numeroLinea, linea.length() + 1));

        return listaTokens;
    }

    private static void agregarToken(ArrayList<Token> lista, String texto, int numeroLinea, int columna) {
        TipoToken tipo = clasificarTipo(texto);
        if (tipo != null) {
            lista.add(new Token(tipo, texto, numeroLinea, columna));
        } else {
            throw new IllegalArgumentException("Error lexico en linea " + numeroLinea
                    + ", columna " + columna + ": elemento invalido: " + texto);
        }
    }

    public static TipoToken clasificarTipo(String texto) {
        String mayus = texto.toUpperCase();

        TipoToken tipo = switch (mayus) {
            case "[" -> TipoToken.TOKEN_CORCHETE_ABRE;
            case "]" -> TipoToken.TOKEN_CORCHETE_CIERRA;
            case "," -> TipoToken.TOKEN_COMA;
            case "+", "-", "*", "/" -> TipoToken.TOKEN_OPERADOR;

            case "MOV", "ADD", "SUB", "CMP", "JMP", "JE", "JNE", "JG", "JL",
                    "PUSH", "POP" -> TipoToken.TOKEN_MNEMONICO;

            case "EAX", "EBX", "ECX", "EDX", "ESI", "EDI", "ESP", "EBP"
                    -> TipoToken.TOKEN_REGISTRO_32;
            case "AX", "BX", "CX", "DX", "SI", "DI", "SP", "BP"
                    -> TipoToken.TOKEN_REGISTRO_16;
            case "AL", "BL", "CL", "DL", "AH", "BH", "CH", "DH"
                    -> TipoToken.TOKEN_REGISTRO_8;

            case "BYTE", "WORD", "DWORD" -> TipoToken.TOKEN_TAMANO_MEMORIA;
            case "SHORT", "NEAR" -> TipoToken.TOKEN_TAMANO_SALTO;
            case "BITS", "SECTION", "GLOBAL", "DB", "DW", "DD"
                    -> TipoToken.TOKEN_DIRECTIVA;
            default -> null;
        };

        if (tipo != null) {
            return tipo;
        }
        if (esEtiqueta(texto)) {
            return TipoToken.TOKEN_ETIQUETA;
        }

        if (texto.startsWith(".") && esIdentificador(texto.substring(1))) {
            return TipoToken.TOKEN_SECCION;
        }

        tipo = clasificarNumero(texto);
        if (tipo != null) {
            return tipo;
        }
        if (esIdentificador(texto)) {
            return TipoToken.TOKEN_IDENTIFICADOR;
        }

        return null;
    }

    public static TipoToken clasificarNumero(String texto) {
        try {
            long valor = valorNumero(texto);
            if (esHexadecimal(texto)) {
                return valor <= 255 ? TipoToken.TOKEN_NUMERO_HEX_8 : TipoToken.TOKEN_NUMERO_HEX_32;
            }
            return valor <= 255 ? TipoToken.TOKEN_NUMERO_DEC_8 : TipoToken.TOKEN_NUMERO_DEC_32;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static long valorNumero(String texto) {
        int base = 10;
        String digitos = texto;

        if (texto.startsWith("0x") || texto.startsWith("0X")) {
            base = 16;
            digitos = texto.substring(2);
        } else if (esHexadecimal(texto)) {
            base = 16;
            digitos = texto.substring(0, texto.length() - 1);
        }

        if (digitos.isEmpty() || digitos.startsWith("+") || digitos.startsWith("-")) {
            throw new NumberFormatException(texto);
        }
        long valor = Long.parseLong(digitos, base);
        if (valor > 0xFFFFFFFFL) {
            throw new NumberFormatException(texto);
        }
        return valor;
    }

    private static boolean esHexadecimal(String texto) {
        return texto.startsWith("0x") || texto.startsWith("0X")
                || (texto.length() > 1 && Character.isDigit(texto.charAt(0))
                && (texto.endsWith("h") || texto.endsWith("H")));
    }

    public static boolean esEtiqueta(String texto) {
        if (texto.length() < 2 || !texto.endsWith(":")) {
            return false;
        }

        return esIdentificador(texto.substring(0, texto.length() - 1));
    }

    public static boolean esIdentificador(String texto) {
        if (texto.isEmpty()) {
            return false;
        }

        char primero = texto.charAt(0);
        if (!Character.isLetter(primero) && primero != '_') {
            return false;
        }

        for (int i = 1; i < texto.length(); i++) {
            char c = texto.charAt(i);
            if (!Character.isLetterOrDigit(c) && c != '_') {
                return false;
            }
        }

        return true;
    }
}
