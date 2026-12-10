public class Operando {
    final TipoOperando tipo;
    final String texto;
    final int bits;
    final long valor;
    String base = "";
    String indice = "";
    int escala = 1;

    public Operando(TipoOperando tipo, String texto, int bits, long valor) {
        this.tipo = tipo;
        this.texto = texto;
        this.bits = bits;
        this.valor = valor;
    }
}
