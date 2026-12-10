import java.util.ArrayList;

public class Hexa {

    public byte[] generar(Linea linea, Seccion seccion, TablaSimbolos simbolos,
                          TablaReferencias referencias) {
        return switch (linea.operacion) {
            case "MOV", "ADD", "SUB", "CMP" -> generarBinaria(linea);
            case "JMP", "JE", "JNE", "JG", "JL" ->
                    generarSalto(linea, seccion, simbolos, referencias);
            case "PUSH", "POP" -> generarPila(linea);
            default -> throw linea.error("instruccion no soportada: " + linea.operacion);
        };
    }

    private byte[] generarBinaria(Linea linea) {
        Operando destino = linea.operandos.get(0);
        Operando origen = linea.operandos.get(1);
        if (!esRegistroOMemoria(destino) || (origen.tipo != TipoOperando.INMEDIATO
                && !esRegistroOMemoria(origen))
                || (destino.tipo == TipoOperando.MEMORIA && origen.tipo == TipoOperando.MEMORIA)) {
            throw linea.error("combinacion de operandos no soportada para " + linea.operacion);
        }

        int bits = destino.bits == 0 ? origen.bits : destino.bits;
        if (bits == 0) {
            throw linea.error("indica BYTE, WORD o DWORD para el operando de memoria");
        }
        if (origen.bits != 0 && origen.bits != bits) {
            throw linea.error("los operandos deben tener el mismo tamano");
        }

        ArrayList<Byte> bytes = new ArrayList<>();
        if (bits == 16) {
            bytes.add((byte) 0x66);
        }
        int opcode = switch (linea.operacion) {
            case "MOV" -> 0x88;
            case "ADD" -> 0x00;
            case "SUB" -> 0x28;
            default -> 0x38; // CMP
        };
        if (origen.tipo == TipoOperando.INMEDIATO) {
            escribirInmediato(linea, bytes, destino, origen.valor, bits, opcode);
        } else if (origen.tipo == TipoOperando.MEMORIA) {
            bytes.add((byte) (opcode + (bits == 8 ? 2 : 3)));
            escribirModRM(linea, bytes, codRegistro(destino.texto), origen);
        } else {
            bytes.add((byte) (opcode + (bits == 8 ? 0 : 1)));
            escribirModRM(linea, bytes, codRegistro(origen.texto), destino);
        }
        return convertirArreglo(bytes);
    }

    private void escribirInmediato(Linea linea, ArrayList<Byte> bytes,
                                    Operando destino, long valor, int bits, int opcode) {
        if (!cabeEnCampo(valor, bits)) {
            throw linea.error("inmediato fuera de rango para " + bits + " bits");
        }
        int cantidad = bits / 8;
        boolean registro = destino.tipo == TipoOperando.REGISTRO;

        if (linea.operacion.equals("MOV")) {
            if (registro) {
                bytes.add((byte) ((bits == 8 ? 0xB0 : 0xB8) + codRegistro(destino.texto)));
            } else {
                bytes.add((byte) (bits == 8 ? 0xC6 : 0xC7));
                escribirModRM(linea, bytes, 0, destino);
            }
        } else {
            long valorConSigno = bits == 16 ? (short) valor : (int) valor;
            boolean inmediatoCorto = bits > 8 && cabeEnByte(valorConSigno);
            int extension = opcode >> 3;

            if (!inmediatoCorto && registro && codRegistro(destino.texto) == 0) {
                bytes.add((byte) (opcode + (bits == 8 ? 4 : 5)));
            } else {
                if (inmediatoCorto) {
                    bytes.add((byte) 0x83);
                    cantidad = 1;
                } else {
                    bytes.add((byte) (bits == 8 ? 0x80 : 0x81));
                }
                escribirModRM(linea, bytes, extension, destino);
            }
        }
        agregarBytes(bytes, littleEndian(valor, cantidad));
    }

    private void escribirModRM(Linea linea, ArrayList<Byte> bytes, int reg, Operando operando) {
        if (operando.tipo == TipoOperando.REGISTRO) {
            bytes.add((byte) (0xC0 | (reg << 3) | codRegistro(operando.texto)));
            return;
        }
        if (!operando.texto.isEmpty()) {
            throw linea.error("referencia a etiqueta en memoria no soportada: " + operando.texto);
        }
        if (!cabeEnCampo(operando.valor, 32)) {
            throw linea.error("desplazamiento de memoria fuera de rango");
        }
        if (operando.indice.equals("ESP")) {
            throw linea.error("ESP no se puede usar como indice");
        }

        int desplazamiento = (int) operando.valor;
        boolean sinBase = operando.base.isEmpty();
        boolean sinIndice = operando.indice.isEmpty();
        int base = sinBase ? 5 : codRegistro(operando.base);
        boolean usaSib = !sinIndice || base == 4;

        int mod = 0;
        int cantidad = 0;
        if (sinBase) {
            cantidad = 4;
        } else if (desplazamiento != 0 || base == 5) {
            mod = cabeEnByte(desplazamiento) ? 1 : 2;
            cantidad = mod == 1 ? 1 : 4;
        }

        bytes.add((byte) ((mod << 6) | (reg << 3) | (usaSib ? 4 : base)));
        if (usaSib) {
            int indice = sinIndice ? 4 : codRegistro(operando.indice);
            int escala = switch (operando.escala) {
                case 2 -> 1;
                case 4 -> 2;
                case 8 -> 3;
                default -> 0;
            };
            bytes.add((byte) ((escala << 6) | (indice << 3) | base));
        }
        agregarBytes(bytes, littleEndian(desplazamiento, cantidad));
    }

    private byte[] generarSalto(Linea linea, Seccion seccion, TablaSimbolos simbolos,
                                TablaReferencias referencias) {
        Operando operando = linea.operandos.get(0);
        if (operando.tipo != TipoOperando.ETIQUETA) {
            throw linea.error("se esperaba una etiqueta de salto");
        }
        boolean corto = operando.bits == 8;
        int condicion = switch (linea.operacion) {
            case "JE" -> 4;
            case "JNE" -> 5;
            case "JL" -> 12;
            case "JG" -> 15;
            default -> -1;
        };
        int tamano = corto ? 1 : 4;
        int tamanoOpcode = !corto && condicion >= 0 ? 2 : 1;
        int posicion = seccion.direccion() + tamanoOpcode;
        Referencia referencia = new Referencia(operando.texto, seccion, posicion,
                posicion + tamano, tamano, linea);

        ArrayList<Byte> bytes = new ArrayList<>();
        if (condicion == -1) {
            bytes.add((byte) (corto ? 0xEB : 0xE9));
        } else if (corto) {
            bytes.add((byte) (0x70 + condicion));
        } else {
            bytes.add((byte) 0x0F);
            bytes.add((byte) (0x80 + condicion));
        }

        Simbolo simbolo = simbolos.buscar(operando.texto);
        if (simbolo == null) {
            for (int i = 0; i < tamano; i++) {
                bytes.add((byte) 0);
            }
            referencias.pendientes.add(referencia);
        } else {
            agregarBytes(bytes, referencia.desplazamiento(simbolo));
        }
        return convertirArreglo(bytes);
    }

    private byte[] generarPila(Linea linea) {
        Operando operando = linea.operandos.get(0);
        if (operando.tipo != TipoOperando.REGISTRO || operando.bits == 8) {
            throw linea.error("se esperaba un registro de 16 o 32 bits");
        }
        int base = linea.operacion.equals("PUSH") ? 0x50 : 0x58;
        byte opcode = (byte) (base + codRegistro(operando.texto));
        return operando.bits == 16 ? new byte[]{0x66, opcode} : new byte[]{opcode};
    }

    private boolean esRegistroOMemoria(Operando operando) {
        return operando.tipo == TipoOperando.REGISTRO || operando.tipo == TipoOperando.MEMORIA;
    }

    private int codRegistro(String registro) {
        return switch (registro) {
            case "EAX", "AX", "AL" -> 0;
            case "ECX", "CX", "CL" -> 1;
            case "EDX", "DX", "DL" -> 2;
            case "EBX", "BX", "BL" -> 3;
            case "ESP", "SP", "AH" -> 4;
            case "EBP", "BP", "CH" -> 5;
            case "ESI", "SI", "DH" -> 6;
            case "EDI", "DI", "BH" -> 7;
            default -> throw new IllegalArgumentException("registro invalido: " + registro);
        };
    }

    private boolean cabeEnByte(long valor) {
        return valor >= -128 && valor <= 127;
    }

    public static boolean cabeEnCampo(long valor, int bits) {
        long minimo = -(1L << (bits - 1));
        long maximo = (1L << bits) - 1;
        return valor >= minimo && valor <= maximo;
    }

    static void agregarBytes(ArrayList<Byte> bytes, byte[] nuevos) {
        for (byte valor : nuevos) {
            bytes.add(valor);
        }
    }

    static byte[] convertirArreglo(ArrayList<Byte> bytes) {
        byte[] arreglo = new byte[bytes.size()];
        for (int i = 0; i < bytes.size(); i++) {
            arreglo[i] = bytes.get(i);
        }
        return arreglo;
    }

    public static byte[] littleEndian(long valor, int cantidad) {
        byte[] bytes = new byte[cantidad];
        for (int i = 0; i < cantidad; i++) {
            bytes[i] = (byte) (valor >> (8 * i));
        }
        return bytes;
    }
}
