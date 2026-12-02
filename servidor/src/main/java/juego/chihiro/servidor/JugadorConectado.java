package juego.chihiro.servidor;

import java.net.InetAddress;

import juego.chihiro.red.Protocolo;

public class JugadorConectado {

    private final InetAddress ip;
    private final int puerto;
    private boolean listo;
    private int ejeX;
    private int ejeY;
    private long ultimoMensaje;

    public JugadorConectado(InetAddress ip, int puerto) {
        this.ip = ip;
        this.puerto = puerto;
        this.ultimoMensaje = System.currentTimeMillis();
    }

    public boolean esElMismo(InetAddress otraIp, int otroPuerto) {
        return ip.equals(otraIp) && puerto == otroPuerto;
    }

    public void registrarMensaje() {
        ultimoMensaje = System.currentTimeMillis();
    }

    public boolean estaCaido() {
        return System.currentTimeMillis() - ultimoMensaje > Protocolo.TIEMPO_ESPERA_MILIS;
    }

    public void alternarListo() {
        listo = !listo;
    }

    public void setListo(boolean listo) {
        this.listo = listo;
    }

    public void setEjes(int x, int y) {
        ejeX = x;
        ejeY = y;
    }

    public InetAddress getIp() {
        return ip;
    }

    public int getPuerto() {
        return puerto;
    }

    public boolean estaListo() {
        return listo;
    }

    public int getEjeX() {
        return ejeX;
    }

    public int getEjeY() {
        return ejeY;
    }
}
