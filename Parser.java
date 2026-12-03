import java.util.ArrayList;

public class Parser {

    private int posi = 0;
    private ArrayList<Token> tokens;

    public void analizarSintaxis(ArrayList<Token> tokens) {
        this.tokens = tokens;
        this.posi = 0;

        while (posi < tokens.size()) {
            analizarLinea();
        }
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
        while (posi <tokens.size() &&verAct().tipo!= TipoToken.TOKEN_FIN_LINEA) {
            avanzar();
        }
        if (posi<tokens.size()){
            avanzar();
        }
    }

    private void analizarLinea() {
        Token actual = verAct();

        if (actual.tipo==TipoToken.TOKEN_FIN_LINEA || actual.tipo==TipoToken.TOKEN_COMENTARIO) {
            saltarHastaFinDeLinea();
            return;
        }

        if (actual.tipo!= TipoToken.TOKEN_MNEMONICO) {
            System.err.println("se esperaba una instruccion");
            saltarHastaFinDeLinea();
            return;
        }

        String instruccion =actual.texto.toUpperCase();
        avanzar();

        switch (instruccion) {
            case "ADD" ->analizarAdd();
            case "SUB", "MOV"-> System.out.println("Pendientes pipi");
            default->System.err.println("Error sintactico -> " + actual.texto);
        }
        saltarHastaFinDeLinea();
    }

    private void analizarAdd() {
        String op1 = procesarOperando();
        if (op1 == null) {
            return;
        }
        Token coma = verAct();
        if (coma == null || coma.tipo!= TipoToken.TOKEN_COMA) {
            System.err.println("Falta una coma ");
            return;
        }
        avanzar();
        String op2= procesarOperando();
        if (op2 == null) {
            return;
        }

        String combinacion =op1 + "," + op2;

        String forma = switch (combinacion) {
            case "r8,r8", "m8,r8" -> "00 /r";
            case "r32,r32", "m32,r32" -> "01 /r";
            case "r8,m8" -> "02 /r";
            case "r32,m32" -> "03 /r";
            default -> null;
        };

        if (forma ==null) {
            System.err.println("combinacion no valida: " + combinacion);
            return;
        }

        System.out.println("ADD valido (" + combinacion + ") -> Opcode: " + forma);
    }

    private String procesarOperando() {
        Token t = verAct();
        if (t == null) return null;

        switch (t.tipo) {
            case TOKEN_REGISTRO_8 -> {
                avanzar();
                return "r8";
            }
            case TOKEN_REGISTRO_16 -> {
                avanzar();
                return "r16";
            }
            case TOKEN_REGISTRO_32 -> {
                avanzar();
                return "r32";
            }
            case TOKEN_NUMERO_DEC_8, TOKEN_NUMERO_HEX_8 -> {
                avanzar();
                return "imm8";
            }
            case TOKEN_NUMERO_DEC_32, TOKEN_NUMERO_HEX_32 -> {
                avanzar();
                return "imm32";
            }
            case TOKEN_TAMANO_MEMORIA -> {
                String tam = t.texto.toUpperCase();
                avanzar();
                if (!procesarMemoria()) return null;

                return switch (tam) {
                    case "BYTE" -> "m8";
                    case "WORD" -> "m16";
                    case "DWORD" -> "m32";
                    default -> null;
                };
            }
            case TOKEN_CORCHETE_ABRE -> {
                if (!procesarMemoria()) return null;
                return "m";
            }
            default ->{
                System.err.println("operando no valido :(( " + t.texto);
                return null;
            }
        }
    }

    private boolean procesarMemoria() {
        if(verAct() == null||verAct().tipo != TipoToken.TOKEN_CORCHETE_ABRE) {
            System.err.println("se esperaba '['");
            return false;
        }
        avanzar();

        Token base=verAct();
        if(base!= null && (base.tipo == TipoToken.TOKEN_REGISTRO_32 || base.tipo == TipoToken.TOKEN_IDENTIFICADOR)) {
            avanzar();
        }else{
            System.err.println("se esperaba un registro base o identificador");
            return false;
        }

        if (verAct()!= null && verAct().texto.equals("+")){
            avanzar();

            Token siguiente =verAct();
            if (siguiente == null) {
                System.err.println("Error expresion incompleta despues de '+'");
                return false;
            }

            switch (siguiente.tipo) {
                case TOKEN_REGISTRO_32 -> {
                    avanzar();

                    if (verAct() != null && verAct().texto.equals("*")) {
                        avanzar();
                        if (verAct() == null) {
                            System.err.println("Error se esperaba 2, 4 u 8 despues de '*'");
                            return false;
                        }
                        switch(verAct().texto) {
                            case "2", "4", "8" -> avanzar();
                            default -> {
                                System.err.println("Error solo se puede multiplicar por 2, 4 u 8");
                                return false;
                            }
                        }
                    }

                    if (verAct() != null && verAct().texto.equals("+")) {
                        avanzar();
                        if (!esNumero(verAct())) {
                            System.err.println("Error se esperaba un numro despues de '+'");
                            return false;
                        }
                        avanzar();
                    }
                }
                case TOKEN_NUMERO_DEC_8, TOKEN_NUMERO_DEC_32,
                     TOKEN_NUMERO_HEX_8, TOKEN_NUMERO_HEX_32 -> {
                    avanzar();
                }
                default -> {
                    System.err.println("Error se esperaba un registro o numero despues de '+'");
                    return false;
                }
            }
        }

        if (verAct() == null || verAct().tipo != TipoToken.TOKEN_CORCHETE_CIERRA) {
            System.err.println("Error falta cerrar el corchete ']'");
            return false;
        }
        avanzar();

        return true;
    }

    private boolean esNumero(Token t) {
        if (t == null) return false;
        return switch (t.tipo) {
            case TOKEN_NUMERO_DEC_8, TOKEN_NUMERO_DEC_32,
                 TOKEN_NUMERO_HEX_8, TOKEN_NUMERO_HEX_32 -> true;
            default -> false;
        };
    }

    public static void main(String[] args) {
        String[] lineas = {
            "ADD AL, BL ; suma de registros de 8 bits",
            "ADD BYTE [EBX], CL",
            "ADD EAX, DWORD [EBX + ECX*4 + 8]",
            "ADD DWORD [var + 4], EDX",
            "SUB EAX, EBX",
            "ADD EAX EBX",
            "ADD EAX, DWORD [EBX + ECX*3]"
        };

        ArrayList<Token> todosLosTokens = new ArrayList<>();

        for (int i = 0; i < lineas.length; i++) {
            ArrayList<Token> tokensLinea = AnalizadorLexico.analizarLinea(lineas[i], i + 1);
            todosLosTokens.addAll(tokensLinea);
        }

        Parser parser = new Parser();
        parser.analizarSintaxis(todosLosTokens);
    }
}