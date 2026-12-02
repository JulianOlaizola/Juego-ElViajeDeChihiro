package juego.chihiro.pantallas;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import juego.chihiro.Main;
import juego.chihiro.entradas.Accion;
import juego.chihiro.red.ClienteRed;
import juego.chihiro.red.EstadoConexion;
import juego.chihiro.red.EstadoJuego;
import juego.chihiro.red.FasePartida;
import juego.chihiro.utiles.Constantes;

public class PantallaSala extends PantallaBase {
    private final ClienteRed cliente;

    public PantallaSala(Main juego) {
        super(juego);
        this.cliente = juego.getCliente();
    }

    @Override
    public void render(float delta) {
        juego.atenderControlesDeAudio();
        if (entradas.consumir(Accion.VOLVER)) {
            juego.cambiarPantalla(new PantallaMenu(juego));
            return;
        }
        cliente.actualizar();
        if (cliente.getEstado() != EstadoConexion.CONECTADO) {
            juego.cambiarPantalla(new PantallaMensaje(juego, "Se cortó la conexión", cliente.getMotivo()));
            return;
        }
        if (cliente.getEstadoJuego().getFase() != FasePartida.SALA) {
            juego.cambiarPantalla(new PantallaJuego(juego));
            return;
        }
        cliente.setEjes(0f, 0f);
        if (entradas.consumir(Accion.CONFIRMAR)) {
            cliente.alternarListo();
        }
        entradas.limpiarAcciones();
        dibujar();
    }

    private void dibujar() {
        EstadoJuego estado = cliente.getEstadoJuego();
        SpriteBatch batch = comenzarDibujo();
        titulo(batch, "Sala de espera");
        linea(batch, recursos.getFuenteMedia(), "Sos el jugador " + cliente.getNumeroJugador(), 400f, Color.GOLD);

        float y = 330f;
        for (int numero = 1; numero <= Constantes.CANTIDAD_JUGADORES; numero++) {
            String detalle;
            Color color;
            if (!estado.estaConectado(numero)) {
                detalle = "esperando que se conecte...";
                color = Color.GRAY;
            } else if (estado.estaListo(numero)) {
                detalle = "¡listo!";
                color = Color.LIME;
            } else {
                detalle = "conectado, todavía no está listo";
                color = Color.WHITE;
            }
            String quien = numero == cliente.getNumeroJugador() ? " (vos)" : "";
            linea(batch, recursos.getFuenteMedia(), "Jugador " + numero + quien + ": " + detalle, y, color);
            y -= 44f;
        }

        String accion = estado.estaListo(cliente.getNumeroJugador())
            ? "ENTER para cancelar \"listo\""
            : "ENTER cuando estés listo";
        linea(batch, recursos.getFuenteMedia(), accion, 170f, Color.WHITE);
        linea(batch, recursos.getFuenteChica(), "La partida empieza cuando los dos jugadores están listos.", 130f, Color.LIGHT_GRAY);
        pie(batch, "ESC para salir de la sala");
        batch.end();
    }
}
