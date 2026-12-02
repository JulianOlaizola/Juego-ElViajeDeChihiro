package juego.chihiro.servidor.sesiones;

import java.net.InetSocketAddress;

public class SesionJugador {

    private final int numero;
    private String nombre = "";
    private InetSocketAddress direccion;
    private boolean conectado;
    private boolean listo;
    private long ultimaActividad;
    private float ejeX;
    private float ejeY;
    private int interacciones;
    private int pausas;
    private int pausasAtendidas;

    public SesionJugador(int numero) {
        this.numero = numero;
    }

    public void ocupar(String nombre, InetSocketAddress direccion, long ahora) {
        this.nombre = nombre;
        this.direccion = direccion;
        conectado = true;
        ultimaActividad = ahora;
        listo = false;
        ejeX = 0f;
        ejeY = 0f;
        interacciones = 0;
        pausas = 0;
        pausasAtendidas = 0;
    }

    public void renovar(long ahora) {
        ultimaActividad = ahora;
        conectado = true;
    }

    public void desconectar(long ahora) {
        ultimaActividad = ahora;
        conectado = false;
        ejeX = 0f;
        ejeY = 0f;
        listo = false;
    }

    public void desconectar(long ahora) {
        ultimaActividad = ahora;
        conectado = false;
        ejeX = 0f;
        ejeY = 0f;
        listo = false;
    }

    public void liberar() {
        nombre = "";
        direccion = null;
        conectado = false;
        listo = false;
        ejeX = 0f;
        ejeY = 0f;
        interacciones = 0;
        pausas = 0;
        pausasAtendidas = 0;
    }

    public void recibir(float x, float y, int interacciones, int pausas, boolean listo, long ahora) {
        ejeX = Math.max(-1f, Math.min(1f, x));
        ejeY = Math.max(-1f, Math.min(1f, y));
        this.interacciones = Math.max(this.interacciones, interacciones);
        this.pausas = Math.max(this.pausas, pausas);
        this.listo = listo;
        ultimaActividad = ahora;
    }

    public boolean consumirPausa() {
        if (pausas == pausasAtendidas) {
            return false;
        }
        pausasAtendidas = pausas;
        return true;
    }

    public void reiniciarPausa() {
        pausasAtendidas = pausas;
    }

    public boolean estaLibre() {
        return direccion == null;
    }

    public int getNumero() {
        return numero;
    }

    public String getNombre() {
        return nombre;
    }

    public InetSocketAddress getDireccion() {
        return direccion;
    }

    public boolean estaConectado() {
        return conectado;
    }

    public void setConectado(boolean conectado) {
        this.conectado = conectado;
        if (!conectado) {
            ejeX = 0f;
            ejeY = 0f;
            listo = false;
        }
    }

    public boolean estaListo() {
        return listo;
    }

    public void setListo(boolean listo) {
        this.listo = listo;
    }

    public long getUltimaActividadMilis() {
        return ultimaActividad;
    }

    public float getEjeX() {
        return ejeX;
    }

    public float getEjeY() {
        return ejeY;
    }

    public int getContadorInteraccion() {
        return interacciones;
    }
}
