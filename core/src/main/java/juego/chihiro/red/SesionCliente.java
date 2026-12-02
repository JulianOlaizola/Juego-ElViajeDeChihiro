package juego.chihiro.red;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import juego.chihiro.mundo.EstadoPartida;
import juego.chihiro.mundo.FasePartida;

public class SesionCliente {

    public static final int INTENTOS_CONEXION = 15;
    private static final int TAMANIO_PAQUETE = 1024;
    private static final long INTERVALO_ENTRADA = 50;
    private static final long INTERVALO_REINTENTO = 1000;
    private static final long TIEMPO_ESPERA = 5000;
    private static final long TIEMPO_RECONEXION = 15000;

    private final DatagramSocket socket;
    private final Queue<Paquete> entrantes = new ArrayDeque<Paquete>();
    private final Queue<String[]> eventos = new ArrayDeque<String[]>();
    private final String nombreJugador;
    private final String descripcionServidor;
    private final Thread hiloRecepcion;

    private volatile boolean activo = true;
    private InetSocketAddress servidor;
    private CompletableFuture<InetSocketAddress> resolucion;
    private EstadoConexion estado;
    private EstadoPartida partida = new EstadoPartida();
    private boolean hayEstado;
    private String motivo = "";
    private int numeroJugador;
    private int intentosConexion;
    private int contadorInteraccion;
    private int contadorPausa;
    private float ejeX;
    private float ejeY;
    private boolean listo;
    private long ultimoIntento;
    private long ultimaEntrada;
    private long ultimoPaquete;
    private long inicioConexion;
    private long inicioReconexion;

    public SesionCliente(DireccionServidor direccion, String nombreJugador) throws SocketException {
        this.socket = new DatagramSocket();
        this.resolucion = direccion.resolver();
        this.descripcionServidor = direccion.toString();
        this.nombreJugador = nombreJugador;
        this.estado = EstadoConexion.RESOLVIENDO;
        this.hiloRecepcion = iniciarReceptor();
    }

    private Thread iniciarReceptor() {
        Thread hilo = new Thread(this::recibirPaquetes, "cliente-udp");
        hilo.setDaemon(true);
        hilo.start();
        return hilo;
    }

    private void recibirPaquetes() {
        byte[] buffer = new byte[TAMANIO_PAQUETE];
        while (activo) {
            DatagramPacket paquete = new DatagramPacket(buffer, buffer.length);
            try {
                socket.receive(paquete);
                String texto = new String(paquete.getData(), 0, paquete.getLength(), StandardCharsets.UTF_8);
                InetSocketAddress origen = new InetSocketAddress(paquete.getAddress(), paquete.getPort());
                synchronized (entrantes) {
                    entrantes.add(new Paquete(texto, origen));
                }
            } catch (SocketException e) {
                if (!activo || socket.isClosed()) {
                    break;
                }
            } catch (IOException e) {
                if (!activo) {
                    break;
                }
            }
        }
    }

    public void actualizar() {
        long ahora = System.currentTimeMillis();
        if (estado == EstadoConexion.RESOLVIENDO) {
            resolverServidor(ahora);
            return;
        }
        recibir();
        if (estado == EstadoConexion.CONECTANDO) {
            intentarConexion(ahora, false);
        } else if (estado == EstadoConexion.CONECTADO) {
            enviarEntrada(ahora);
            if (ahora - ultimoPaquete > TIEMPO_ESPERA) {
                estado = EstadoConexion.RECONECTANDO;
                inicioReconexion = ahora;
                ultimoIntento = 0;
                motivo = "El servidor dejó de responder";
            }
        } else if (estado == EstadoConexion.RECONECTANDO) {
            if (ahora - inicioReconexion > TIEMPO_RECONEXION) {
                perder("No se pudo volver a conectar con el servidor");
            } else {
                intentarConexion(ahora, true);
            }
        }
    }

    private void resolverServidor(long ahora) {
        if (!resolucion.isDone()) {
            return;
        }
        try {
            servidor = resolucion.join();
            estado = EstadoConexion.CONECTANDO;
            inicioConexion = ahora;
            intentarConexion(ahora, false);
        } catch (CompletionException e) {
            Throwable causa = e.getCause() == null ? e : e.getCause();
            perder(causa.getMessage());
        }
    }

    private void intentarConexion(long ahora, boolean reconexion) {
        if (!reconexion && ahora - inicioConexion > INTENTOS_CONEXION * INTERVALO_REINTENTO) {
            perder("El servidor no respondió. Revisá la IP, el puerto y el firewall.");
            return;
        }
        if (ahora - ultimoIntento >= INTERVALO_REINTENTO) {
            ultimoIntento = ahora;
            intentosConexion++;
            enviar("CONECTAR;" + nombreJugador);
        }
    }

    private void recibir() {
        while (true) {
            Paquete paquete;
            synchronized (entrantes) {
                paquete = entrantes.poll();
            }
            if (paquete == null) {
                return;
            }
            if (!paquete.origen.equals(servidor)) {
                continue;
            }
            ultimoPaquete = System.currentTimeMillis();
            procesar(paquete.texto);
        }
    }

    private void procesar(String texto) {
        String[] campos = texto.split(";", -1);
        if (campos.length == 0) {
            return;
        }
        try {
            switch (campos[0]) {
                case "OK":
                    numeroJugador = Integer.parseInt(campos[1]);
                    estado = EstadoConexion.CONECTADO;
                    motivo = "";
                    break;
                case "RECHAZO":
                    estado = EstadoConexion.RECHAZADO;
                    motivo = campos.length > 1 ? descripcionRechazo(campos[1]) : "El servidor rechazó la conexión";
                    break;
                case "DESCONECTAR":
                    perder(campos.length > 1 ? campos[1] : "El servidor cerró la conexión");
                    break;
                case "ESTADO":
                    EstadoPartida nuevo = EstadoPartida.desdeTexto(texto);
                    if (!hayEstado || nuevo.getSecuencia() > partida.getSecuencia()) {
                        if (hayEstado && nuevo.getFase() != partida.getFase()) {
                            listo = false;
                        }
                        partida = nuevo;
                        hayEstado = true;
                    }
                    break;
                case "EVENTO":
                    recibirEvento(campos);
                    break;
                default:
                    break;
            }
        } catch (RuntimeException e) {
            motivo = "El servidor envió un mensaje inválido";
        }
    }

    private void recibirEvento(String[] campos) {
        if (campos.length >= 2) {
            eventos.add(campos);
        }
    }

    private String descripcionRechazo(String motivo) {
        switch (motivo) {
            case "SALA_LLENA":
                return "La partida ya tiene dos jugadores";
            case "PARTIDA_EN_CURSO":
                return "La partida ya empezó";
            default:
                return "El servidor rechazó la conexión: " + motivo;
        }
    }

    private void enviarEntrada(long ahora) {
        if (ahora - ultimaEntrada < INTERVALO_ENTRADA) {
            return;
        }
        ultimaEntrada = ahora;
        enviar("ENTRADA;" + ejeX + ";" + ejeY + ";" + contadorInteraccion + ";"
            + contadorPausa + ";" + (listo ? "1" : "0"));
    }

    private boolean enviar(String texto) {
        if (!activo || servidor == null) {
            return false;
        }
        byte[] datos = texto.getBytes(StandardCharsets.UTF_8);
        if (datos.length > TAMANIO_PAQUETE) {
            return false;
        }
        try {
            socket.send(new DatagramPacket(datos, datos.length, servidor));
            return true;
        } catch (IOException e) {
            motivo = "No se pudo enviar el mensaje";
            return false;
        }
    }

    private void perder(String causa) {
        estado = EstadoConexion.PERDIDA;
        motivo = causa == null ? "Se perdió la conexión" : causa;
    }

    public boolean estaEnPartida() {
        return estado == EstadoConexion.CONECTADO || estado == EstadoConexion.RECONECTANDO;
    }

    public void setEjes(float x, float y) {
        ejeX = Math.max(-1f, Math.min(1f, x));
        ejeY = Math.max(-1f, Math.min(1f, y));
    }

    public void pulsarInteraccion() {
        contadorInteraccion++;
    }

    public void pedirPausa() {
        contadorPausa++;
    }

    public void alternarListo() {
        listo = !listo;
    }

    public boolean estaListo() {
        return listo;
    }

    public String[] siguienteEvento() {
        return eventos.poll();
    }

    public void cerrar() {
        if (!activo) {
            return;
        }
        if (estado == EstadoConexion.CONECTADO || estado == EstadoConexion.RECONECTANDO) {
            enviar("DESCONECTAR");
        }
        activo = false;
        estado = EstadoConexion.CERRADA;
        socket.close();
        if (Thread.currentThread() != hiloRecepcion) {
            try {
                hiloRecepcion.join(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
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

    public String getDescripcionServidor() {
        return descripcionServidor;
    }

    public EstadoPartida getEstadoPartida() {
        return partida;
    }

    public boolean tieneEstado() {
        return hayEstado;
    }

    public int segundosReconectando() {
        if (estado != EstadoConexion.RECONECTANDO) {
            return 0;
        }
        return (int) Math.max(0, (TIEMPO_RECONEXION - (System.currentTimeMillis() - inicioReconexion)) / 1000);
    }

    public int getIntentosConexion() {
        return intentosConexion;
    }

    private static class Paquete {
        private final String texto;
        private final InetSocketAddress origen;

        private Paquete(String texto, InetSocketAddress origen) {
            this.texto = texto;
            this.origen = origen;
        }
    }
}
