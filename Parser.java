import java.util.ArrayList;

public class Parser {

    private int posi = 0;
    private ArrayList<Token> tokens;

    public ArrayList<Linea> analizarSintaxis(ArrayList<Token> tokens) {
        this.tokens = tokens;
        this.posi = 0;
        ArrayList<Linea> lineas = new ArrayList<>();

        while (posi < tokens.size()) {
            lineas.add(analizarLinea());
        }
        return lineas;
    }

    public Linea analizarLinea(ArrayList<Token> tokens) {
        this.tokens = tokens;
        this.posi = 0;
        return analizarLinea();
    }

    private Token verAct() {
        if (posi < tokens.size()) {
            return tokens.get(posi);
        }
        return null;
    }

    private void avanzar() {
        posi++;
    }

    private void saltarHastaFinDeLinea() {
        while (posi < tokens.size() && verAct().tipo != TipoToken.TOKEN_FIN_LINEA) {
            avanzar();
        }
        if (posi < tokens.size()) {
            avanzar();
        }
    }

    private Linea analizarLinea() {
        Token actual = verAct();
        Linea linea = new Linea(actual.numeroLinea);

        if (actual.tipo == TipoToken.TOKEN_ETIQUETA) {
            linea.etiqueta = actual.texto.substring(0, actual.texto.length() - 1);
            avanzar();
            actual = verAct();
        }

        if (esFinDeLinea(actual)) {
            saltarHastaFinDeLinea();
            return linea;
        }

        if (actual.tipo != TipoToken.TOKEN_MNEMONICO && actual.tipo != TipoToken.TOKEN_DIRECTIVA) {
            throw error("se esperaba una instruccion o una directiva");
        }

        String instruccion = actual.texto.toUpperCase();
        linea.operacion = instruccion;
        avanzar();

        switch (instruccion) {
            case "ADD", "SUB", "MOV", "CMP" -> analizarDosOperandos(linea);
            case "JMP", "JE", "JNE", "JG", "JL", "PUSH", "POP", "BITS", "SECTION", "GLOBAL" ->
                    linea.operandos.add(procesarOperando());
            case "DB", "DW", "DD" -> {
                linea.operandos.add(procesarOperando());
                while (verAct() != null && verAct().tipo == TipoToken.TOKEN_COMA) {
                    avanzar();
                    linea.operandos.add(procesarOperando());
                }
            }
            default -> throw error("instruccion o directiva no soportada: " + instruccion);
        }

        if (!esFinDeLinea(verAct())) {
            throw error("hay elementos de mas al final de la linea");
        }
        saltarHastaFinDeLinea();
        return linea;
    }

    private void analizarDosOperandos(Linea linea) {
        Operando op1 = procesarOperando();

        Token coma = verAct();
        if (coma == null || coma.tipo != TipoToken.TOKEN_COMA) {
            throw error("se esperaba una coma");
        }
        avanzar();

        Operando op2 = procesarOperando();
        linea.operandos.add(op1);
        linea.operandos.add(op2);
    }

    private Operando procesarOperando() {
        Token t = verAct();
        if (esFinDeLinea(t)) {
            throw error("se esperaba un operando");
        }

        switch (t.tipo) {
            case TOKEN_REGISTRO_8 -> {
                avanzar();
                return new Operando(TipoOperando.REGISTRO, t.texto.toUpperCase(), 8, 0);
            }
            case TOKEN_REGISTRO_16 -> {
                avanzar();
                return new Operando(TipoOperando.REGISTRO, t.texto.toUpperCase(), 16, 0);
            }
            case TOKEN_REGISTRO_32 -> {
                avanzar();
                return new Operando(TipoOperando.REGISTRO, t.texto.toUpperCase(), 32, 0);
            }
            case TOKEN_NUMERO_DEC_8, TOKEN_NUMERO_HEX_8, TOKEN_NUMERO_DEC_32, TOKEN_NUMERO_HEX_32,
                    TOKEN_OPERADOR -> {
                return new Operando(TipoOperando.INMEDIATO, "", 0, procesarNumero());
            }
            case TOKEN_TAMANO_MEMORIA -> {
                String tam = t.texto.toUpperCase();
                avanzar();

                int bits = switch (tam) {
                    case "BYTE" -> 8;
                    case "WORD" -> 16;
                    case "DWORD" -> 32;
                    default -> throw error("tamano de memoria invalido");
                };
                return procesarMemoria(bits);
            }
            case TOKEN_CORCHETE_ABRE -> {
                return procesarMemoria(0);
            }
            case TOKEN_TAMANO_SALTO -> {
                avanzar();
                Token etiqueta = verAct();
                if (etiqueta == null || etiqueta.tipo != TipoToken.TOKEN_IDENTIFICADOR) {
                    throw error("se esperaba una etiqueta despues de " + t.texto);
                }
                avanzar();
                int bits = t.texto.equalsIgnoreCase("SHORT") ? 8 : 32;
                return new Operando(TipoOperando.ETIQUETA, etiqueta.texto, bits, 0);
            }
            case TOKEN_IDENTIFICADOR -> {
                avanzar();
                return new Operando(TipoOperando.ETIQUETA, t.texto, 0, 0);
            }
            case TOKEN_SECCION -> {
                avanzar();
                return new Operando(TipoOperando.SECCION, t.texto, 0, 0);
            }
            case TOKEN_CADENA -> {
                avanzar();
                String cadena = t.texto.substring(1, t.texto.length() - 1);
                return new Operando(TipoOperando.CADENA, cadena, 0, 0);
            }
            default -> throw error("operando no valido: " + t.texto);
        }
    }

    private Operando procesarMemoria(int bits) {
        if (verAct() == null || verAct().tipo != TipoToken.TOKEN_CORCHETE_ABRE) {
            throw error("se esperaba '['");
        }
        avanzar();

        String registroBase = "";
        String etiqueta = "";
        String indice = "";
        int escala = 1;
        long desplazamiento = 0;

        Token base = verAct();
        if (base != null && base.tipo == TipoToken.TOKEN_REGISTRO_32) {
            registroBase = base.texto.toUpperCase();
            avanzar();
        } else if (base != null && base.tipo == TipoToken.TOKEN_IDENTIFICADOR) {
            etiqueta = base.texto;
            avanzar();
        } else {
            desplazamiento = procesarNumero();
        }

        if (verAct() != null && verAct().texto.equals("+")) {
            avanzar();
            Token siguiente = verAct();

            if (siguiente != null && siguiente.tipo == TipoToken.TOKEN_REGISTRO_32) {
                indice = siguiente.texto.toUpperCase();
                avanzar();

                if (verAct() != null && verAct().texto.equals("*")) {
                    avanzar();
                    long valor = tomarNumero();
                    if (valor != 1 && valor != 2 && valor != 4 && valor != 8) {
                        throw error("la escala debe ser 1, 2, 4 u 8");
                    }
                    escala = (int) valor;
                }

                if (verAct() != null && (verAct().texto.equals("+") || verAct().texto.equals("-"))) {
                    desplazamiento += procesarNumero();
                }
            } else {
                desplazamiento += tomarNumero();
            }
        } else if (verAct() != null && verAct().texto.equals("-")) {
            avanzar();
            desplazamiento -= tomarNumero();
        }

        if (verAct() == null || verAct().tipo != TipoToken.TOKEN_CORCHETE_CIERRA) {
            throw error("falta cerrar el corchete ']'");
        }
        avanzar();

        Operando memoria = new Operando(TipoOperando.MEMORIA, etiqueta, bits, desplazamiento);
        memoria.base = registroBase;
        memoria.indice = indice;
        memoria.escala = escala;
        return memoria;
    }

    private boolean esFinDeLinea(Token t) {
        return t == null || t.tipo == TipoToken.TOKEN_FIN_LINEA || t.tipo == TipoToken.TOKEN_COMENTARIO;
    }

    private boolean esNumero(Token t) {
        if (t == null) {
            return false;
        }
        return switch (t.tipo) {
            case TOKEN_NUMERO_DEC_8, TOKEN_NUMERO_DEC_32,
                    TOKEN_NUMERO_HEX_8, TOKEN_NUMERO_HEX_32 -> true;
            default -> false;
        };
    }

    private long procesarNumero() {
        int signo = 1;
        if (verAct() != null && (verAct().texto.equals("+") || verAct().texto.equals("-"))) {
            if (verAct().texto.equals("-")) {
                signo = -1;
            }
            avanzar();
        }
        return signo * tomarNumero();
    }

    private long tomarNumero() {
        Token t = verAct();
        if (!esNumero(t)) {
            throw error("se esperaba un numero");
        }
        avanzar();
        return AnalizadorLexico.valorNumero(t.texto);
    }

    private IllegalArgumentException error(String mensaje) {
        Token t = verAct();
        if (t == null) {
            t = tokens.get(posi - 1);
        }
        return new IllegalArgumentException("Error sintactico en linea " + t.numeroLinea
                + ", columna " + t.columna + ": " + mensaje);
    }
}
