package juego.chihiro.red;

import java.net.InetAddress;

public class Paquete {

    private final String texto;
    private final InetAddress ip;
    private final int puerto;

    public Paquete(String texto, InetAddress ip, int puerto) {
        this.texto = texto;
        this.ip = ip;
        this.puerto = puerto;
    }

    public String getTexto() {
        return texto;
    }

    public InetAddress getIp() {
        return ip;
    }

    public int getPuerto() {
        return puerto;
    }
}
