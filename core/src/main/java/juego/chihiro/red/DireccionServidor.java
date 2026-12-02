package juego.chihiro.red;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.UnknownHostException;
import java.util.concurrent.CompletableFuture;

public final class DireccionServidor {

    public static final int PUERTO_POR_DEFECTO = 7777;

    private final String host;
    private final int puerto;

    private DireccionServidor(String host, int puerto) {
        this.host = host;
        this.puerto = puerto;
    }

    public static DireccionServidor parsear(String texto) {
        String valor = texto == null ? "" : texto.trim();
        if (valor.isEmpty()) {
            throw new IllegalArgumentException("Escribí la IP del servidor");
        }
        int separador = valor.lastIndexOf(':');
        if (separador < 0) {
            return new DireccionServidor(valor, PUERTO_POR_DEFECTO);
        }
        String host = valor.substring(0, separador).trim();
        if (host.isEmpty()) {
            throw new IllegalArgumentException("Falta la IP del servidor");
        }
        try {
            int puerto = Integer.parseInt(valor.substring(separador + 1).trim());
            if (puerto < 1024 || puerto > 65535) {
                throw new IllegalArgumentException("El puerto debe estar entre 1024 y 65535");
            }
            return new DireccionServidor(host, puerto);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("El puerto debe ser un número");
        }
    }

    public CompletableFuture<InetSocketAddress> resolver() {
        return CompletableFuture.supplyAsync(() -> {
            try {
                return new InetSocketAddress(InetAddress.getByName(host), puerto);
            } catch (UnknownHostException e) {
                throw new IllegalArgumentException("No se encontró el servidor " + host, e);
            }
        });
    }

    @Override
    public String toString() {
        return host + ":" + puerto;
    }
}
