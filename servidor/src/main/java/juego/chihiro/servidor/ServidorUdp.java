package juego.chihiro.servidor;

import java.io.IOException;
import java.net.BindException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentLinkedQueue;

public class ServidorUdp {

    private static final int TAMANIO_PAQUETE = 1024;

    private final int puerto;
    private final DatagramSocket socket;
    private final ConcurrentLinkedQueue<Paquete> entrantes = new ConcurrentLinkedQueue<Paquete>();
    private final Thread receptor;
    private volatile boolean activo;

    public ServidorUdp(int puerto) throws PuertoOcupadoException, SocketException {
        this.puerto = puerto;
        DatagramSocket nuevo = new DatagramSocket(null);
        try {
            nuevo.setReuseAddress(false);
            nuevo.bind(new InetSocketAddress(puerto));
        } catch (BindException e) {
            nuevo.close();
            throw new PuertoOcupadoException(puerto, e);
        } catch (SocketException e) {
            nuevo.close();
            throw e;
        }
        socket = nuevo;
        receptor = new Thread(this::recibir, "servidor-udp");
        receptor.setDaemon(true);
    }

    public synchronized void iniciar() {
        if (activo || socket.isClosed()) {
            return;
        }
        activo = true;
        receptor.start();
    }

    private void recibir() {
        byte[] buffer = new byte[TAMANIO_PAQUETE];
        while (activo) {
            DatagramPacket paquete = new DatagramPacket(buffer, buffer.length);
            try {
                socket.receive(paquete);
                String texto = new String(paquete.getData(), 0, paquete.getLength(), StandardCharsets.UTF_8);
                InetSocketAddress origen = new InetSocketAddress(paquete.getAddress(), paquete.getPort());
                entrantes.add(new Paquete(texto, origen));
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

    public Paquete siguiente() {
        return entrantes.poll();
    }

    public boolean enviar(String texto, SocketAddress destino) {
        if (!activo || destino == null) {
            return false;
        }
        byte[] datos = texto.getBytes(StandardCharsets.UTF_8);
        if (datos.length > TAMANIO_PAQUETE) {
            return false;
        }
        try {
            socket.send(new DatagramPacket(datos, datos.length, destino));
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    public void cerrar() {
        activo = false;
        socket.close();
        if (receptor.isAlive() && Thread.currentThread() != receptor) {
            try {
                receptor.join(500);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public int getPuerto() {
        return puerto;
    }

    public static class Paquete {
        private final String texto;
        private final InetSocketAddress origen;

        private Paquete(String texto, InetSocketAddress origen) {
            this.texto = texto;
            this.origen = origen;
        }

        public String getTexto() {
            return texto;
        }

        public InetSocketAddress getOrigen() {
            return origen;
        }
    }
}
