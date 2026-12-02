package juego.chihiro.red;

import java.net.InetAddress;
import java.net.SocketException;
import java.util.ArrayDeque;
import java.util.Queue;

public class ClienteRed {

    private final HiloUdp hilo;
    private final InetAddress destino;
    private final Queue<Aviso> avisos = new ArrayDeque<>();

    private InetAddress servidor;
    private int puertoServidor;
    private EstadoConexion estado = EstadoConexion.CONECTANDO;
    private String motivo = "";
    private int numeroJugador;
    private int intentos;
    private long ultimoEnvio;
    private long ultimaRespuesta;
    private EstadoJuego estadoJuego = new EstadoJuego();
    private float ejeX;
    private float ejeY;

    public ClienteRed(InetAddress destino) throws SocketException {
        this.destino = destino;
        this.hilo = new HiloUdp(0);
        this.hilo.start();
    }

    public void actualizar() {
        long ahora = System.currentTimeMillis();
        Paquete paquete;
        while ((paquete = hilo.siguiente()) != null) {
            try {
                atender(paquete, ahora);
            } catch (NumberFormatException | IndexOutOfBoundsException e) {
                System.out.println("Mensaje inválido: " + paquete.getTexto());
            }
        }
        if (estado == EstadoConexion.CONECTANDO) {
            reintentarConexion(ahora);
        } else if (estado == EstadoConexion.CONECTADO) {
            enviarMovimiento(ahora);
            revisarServidor(ahora);
        }
    }

    private void atender(Paquete paquete, long ahora) {
        String[] partes = paquete.getTexto().split(Protocolo.SEPARADOR);
        String tipo = partes[0];
        if (estado == EstadoConexion.CONECTANDO) {
            if (tipo.equals(Protocolo.OK)) {
                numeroJugador = Integer.parseInt(partes[1]);
                servidor = paquete.getIp();
                puertoServidor = paquete.getPuerto();
                ultimaRespuesta = ahora;
                estado = EstadoConexion.CONECTADO;
            } else if (tipo.equals(Protocolo.LLENO)) {
                fallar("La partida ya tiene dos jugadores");
            }
            return;
        }
        if (estado != EstadoConexion.CONECTADO || !paquete.getIp().equals(servidor)) {
            return;
        }
        ultimaRespuesta = ahora;
        if (tipo.equals(Protocolo.ESTADO)) {
            estadoJuego = EstadoJuego.desdeTexto(paquete.getTexto());
        } else if (tipo.equals(Protocolo.AVISO)) {
            avisos.add(Aviso.desdeTexto(paquete.getTexto()));
        }
    }

    private void reintentarConexion(long ahora) {
        if (ahora - ultimoEnvio < Protocolo.INTERVALO_REINTENTO_MILIS) {
            return;
        }
        if (intentos >= Protocolo.INTENTOS_CONEXION) {
            fallar("No se encontró el servidor. Revisá la IP y el firewall.");
            return;
        }
        intentos++;
        ultimoEnvio = ahora;
        hilo.enviar(Protocolo.CONECTAR, destino, Protocolo.PUERTO_SERVIDOR);
    }

    private void enviarMovimiento(long ahora) {
        if (ahora - ultimoEnvio < Protocolo.INTERVALO_ENVIO_MILIS) {
            return;
        }
        ultimoEnvio = ahora;
        enviar(Protocolo.MOVER + Protocolo.SEPARADOR + Math.round(ejeX) + Protocolo.SEPARADOR + Math.round(ejeY));
    }

    private void revisarServidor(long ahora) {
        if (ahora - ultimaRespuesta > Protocolo.TIEMPO_ESPERA_MILIS) {
            fallar("El servidor dejó de responder");
        }
    }

    private void fallar(String causa) {
        estado = EstadoConexion.FALLIDA;
        motivo = causa;
    }

    private void enviar(String texto) {
        if (estado == EstadoConexion.CONECTADO) {
            hilo.enviar(texto, servidor, puertoServidor);
        }
    }

    public void setEjes(float x, float y) {
        ejeX = x;
        ejeY = y;
    }

    public void pulsarInteraccion() {
        enviar(Protocolo.INTERACTUAR);
    }

    public void pedirPausa() {
        enviar(Protocolo.PAUSA);
    }

    public void alternarListo() {
        enviar(Protocolo.LISTO);
    }

    public void cerrar() {
        enviar(Protocolo.SALIR);
        hilo.cerrar();
    }

    public EstadoConexion getEstado() {
        return estado;
    }

    public String getMotivo() {
        return motivo;
    }

    public int getNumeroJugador() {
        return numeroJugador;
    }

    public int getIntentos() {
        return intentos;
    }

    public EstadoJuego getEstadoJuego() {
        return estadoJuego;
    }

    public Aviso siguienteAviso() {
        return avisos.poll();
    }
}
