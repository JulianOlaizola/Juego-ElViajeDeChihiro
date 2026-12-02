package juego.chihiro.servidor;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Collections;
import java.util.Enumeration;

import com.badlogic.gdx.backends.headless.HeadlessApplication;
import com.badlogic.gdx.backends.headless.HeadlessApplicationConfiguration;

import juego.chihiro.red.HiloUdp;
import juego.chihiro.red.Protocolo;

public final class ServidorLauncher {

    private ServidorLauncher() {
    }

    public static void main(String[] args) {
        System.setProperty("java.net.preferIPv4Stack", "true");
        HiloUdp red;
        try {
            red = new HiloUdp(Protocolo.PUERTO_SERVIDOR);
        } catch (SocketException e) {
            System.out.println("El puerto " + Protocolo.PUERTO_SERVIDOR + " está ocupado. Cerrá el otro servidor y probá de nuevo.");
            System.exit(1);
            return;
        }
        red.start();
        mostrarDirecciones();

        HeadlessApplicationConfiguration configuracion = new HeadlessApplicationConfiguration();
        configuracion.updatesPerSecond = ServidorJuego.TICKS_POR_SEGUNDO;
        new HeadlessApplication(new ServidorJuego(red), configuracion);
    }

    private static void mostrarDirecciones() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            if (interfaces == null) {
                return;
            }
            for (NetworkInterface interfaz : Collections.list(interfaces)) {
                if (!interfaz.isUp() || interfaz.isLoopback()) {
                    continue;
                }
                for (InetAddress direccion : Collections.list(interfaz.getInetAddresses())) {
                    if (direccion instanceof Inet4Address) {
                        System.out.println("IP para conectarse: " + direccion.getHostAddress());
                    }
                }
            }
        } catch (SocketException e) {
            System.out.println("No se pudieron leer las direcciones de red");
        }
    }
}
