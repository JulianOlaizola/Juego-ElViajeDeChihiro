package juego.chihiro.pantallas;

import java.net.InetAddress;
import java.net.SocketException;
import java.net.UnknownHostException;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import juego.chihiro.Main;
import juego.chihiro.entradas.Accion;
import juego.chihiro.red.ClienteRed;
import juego.chihiro.red.EstadoConexion;
import juego.chihiro.red.Protocolo;

public class PantallaConexion extends PantallaBase {
    private final String direccion;
    private ClienteRed cliente;
    private String error = "";

    public PantallaConexion(Main juego, String direccion) {
        super(juego);
        this.direccion = direccion;
        try {
            cliente = new ClienteRed(InetAddress.getByName(direccion));
            juego.iniciarCliente(cliente);
        } catch (UnknownHostException e) {
            error = "No se encontró la dirección " + direccion;
        } catch (SocketException e) {
            error = "No se pudo abrir la red: " + e.getMessage();
        }
    }

    @Override
    public void render(float delta) {
        juego.atenderControlesDeAudio();
        if (cliente != null) {
            cliente.actualizar();
            if (cliente.getEstado() == EstadoConexion.CONECTADO) {
                juego.cambiarPantalla(new PantallaSala(juego));
                return;
            }
            if (cliente.getEstado() == EstadoConexion.FALLIDA) {
                error = cliente.getMotivo();
            }
        }
        boolean fallo = !error.isEmpty();
        if (entradas.consumir(Accion.VOLVER) || (fallo && entradas.consumir(Accion.CONFIRMAR))) {
            juego.cambiarPantalla(new PantallaMenu(juego));
            return;
        }
        entradas.limpiarAcciones();
        dibujar();
    }

    private void dibujar() {
        SpriteBatch batch = comenzarDibujo();
        titulo(batch, "Conectando");
        String destino = direccion.equals(Protocolo.BROADCAST) ? "Buscando un servidor en la red local" : direccion;
        linea(batch, recursos.getFuenteMedia(), destino, 340f, Color.WHITE);
        if (!error.isEmpty()) {
            linea(batch, recursos.getFuenteMedia(), error, 280f, Color.RED);
            pie(batch, "ENTER o ESC para volver al menú");
        } else {
            linea(batch, recursos.getFuenteMedia(),
                "Esperando respuesta (intento " + cliente.getIntentos() + " de " + Protocolo.INTENTOS_CONEXION + ")",
                280f, Color.LIGHT_GRAY);
            pie(batch, "ESC para cancelar");
        }
        batch.end();
    }
}
