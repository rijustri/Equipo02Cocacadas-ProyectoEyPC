public class Token {
    TipoToken tipo;
    String texto;
    int numeroLinea;
    int columna;

    public Token(TipoToken tipo, String texto, int numeroLinea, int columna) {
        this.tipo = tipo;
        this.texto = texto;
        this.numeroLinea = numeroLinea;
        this.columna = columna;
    }

}
