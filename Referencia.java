public class Referencia {
    final String etiqueta;
    final Seccion seccion;
    final int posicion;
    final int siguiente;
    final int tamano;
    final Linea origen;
    boolean resuelta;

    public Referencia(String etiqueta, Seccion seccion, int posicion, int siguiente,
                      int tamano, Linea origen) {
        this.etiqueta = etiqueta;
        this.seccion = seccion;
        this.posicion = posicion;
        this.siguiente = siguiente;
        this.tamano = tamano;
        this.origen = origen;
    }

    public byte[] desplazamiento(Simbolo simbolo) {
        if (seccion != simbolo.seccion) {
            throw origen.error("salto entre secciones no soportado: " + etiqueta);
        }
        long valor = (long) simbolo.direccion - siguiente;
        if (tamano == 1 && (valor < -128 || valor > 127)
                || tamano == 4 && (valor < Integer.MIN_VALUE || valor > Integer.MAX_VALUE)) {
            throw origen.error("desplazamiento fuera de rango para " + etiqueta);
        }
        simbolo.usada = true;
        return Hexa.littleEndian(valor, tamano);
    }
}
