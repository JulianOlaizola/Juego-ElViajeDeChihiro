package juego.chihiro.red;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentLinkedQueue;

public class HiloUdp extends Thread {

    private final DatagramSocket socket;
    private final ConcurrentLinkedQueue<Paquete> recibidos = new ConcurrentLinkedQueue<>();

    public HiloUdp(int puerto) throws SocketException {
        this.socket = new DatagramSocket(puerto);
        this.socket.setBroadcast(true);
        setDaemon(true);
    }

    @Override
    public void run() {
        while (!socket.isClosed()) {
            byte[] datos = new byte[Protocolo.TAMANIO_BUFFER];
            DatagramPacket paquete = new DatagramPacket(datos, datos.length);
            try {
                socket.receive(paquete);
                String texto = new String(paquete.getData(), 0, paquete.getLength(), StandardCharsets.UTF_8).trim();
                recibidos.add(new Paquete(texto, paquete.getAddress(), paquete.getPort()));
            } catch (IOException e) {
                continue;
            }
        }
    }

    public Paquete siguiente() {
        return recibidos.poll();
    }

    public void enviar(String texto, InetAddress ip, int puerto) {
        byte[] datos = texto.getBytes(StandardCharsets.UTF_8);
        try {
            socket.send(new DatagramPacket(datos, datos.length, ip, puerto));
        } catch (IOException e) {
            System.out.println("No se pudo enviar el mensaje: " + e.getMessage());
        }
    }

    public void cerrar() {
        socket.close();
    }
}
