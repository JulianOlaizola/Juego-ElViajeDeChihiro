package juego.chihiro.audio;

public enum Efecto {
    NINGUNO,
    TOMAR,
    ENTREGAR,
    PEDIDO_COMPLETO,
    ERROR,
    LIMPIAR;

    public static Efecto desdeTexto(String texto) {
        try {
            return valueOf(texto);
        } catch (IllegalArgumentException | NullPointerException e) {
            return NINGUNO;
        }
    }
}
