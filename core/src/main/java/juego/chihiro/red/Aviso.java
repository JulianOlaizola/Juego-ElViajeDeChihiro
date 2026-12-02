package juego.chihiro.red;

import juego.chihiro.audio.Efecto;

public class Aviso {

    private final int jugador;
    private final String texto;
    private final Efecto efecto;

    public Aviso(int jugador, String texto, Efecto efecto) {
        this.jugador = jugador;
        this.texto = texto;
        this.efecto = efecto;
    }

    public String aTexto() {
        return Protocolo.AVISO + Protocolo.SEPARADOR + efecto.ordinal() + Protocolo.SEPARADOR + texto;
    }

    public static Aviso desdeTexto(String mensaje) {
        String[] partes = mensaje.split(Protocolo.SEPARADOR, 3);
        return new Aviso(0, partes[2], Efecto.values()[Integer.parseInt(partes[1])]);
    }

    public int getJugador() {
        return jugador;
    }

    public String getTexto() {
        return texto;
    }

    public Efecto getEfecto() {
        return efecto;
    }
}
