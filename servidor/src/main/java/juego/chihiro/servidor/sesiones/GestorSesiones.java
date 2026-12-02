package juego.chihiro.servidor.sesiones;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;

public class GestorSesiones {

    private final SesionJugador[] jugadores = {
        new SesionJugador(1),
        new SesionJugador(2)
    };

    public SesionJugador conectar(String nombre, InetSocketAddress direccion, long ahora) {
        SesionJugador existente = buscar(direccion);
        if (existente != null) {
            existente.renovar(ahora);
            return existente;
        }
        for (SesionJugador jugador : jugadores) {
            if (jugador.estaLibre()) {
                jugador.ocupar(nombre, direccion, ahora);
                return jugador;
            }
        }
        return null;
    }

    public SesionJugador buscar(InetSocketAddress direccion) {
        for (SesionJugador jugador : jugadores) {
            if (!jugador.estaLibre() && jugador.getDireccion().equals(direccion)) {
                return jugador;
            }
        }
        return null;
    }

    public List<SesionJugador> conectados() {
        List<SesionJugador> lista = new ArrayList<SesionJugador>();
        for (SesionJugador jugador : jugadores) {
            if (jugador.estaConectado()) {
                lista.add(jugador);
            }
        }
        return lista;
    }

    public List<SesionJugador> vencidos(long ahora, long espera) {
        List<SesionJugador> lista = new ArrayList<SesionJugador>();
        for (SesionJugador jugador : jugadores) {
            if (jugador.estaConectado() && ahora - jugador.getUltimaActividadMilis() > espera) {
                lista.add(jugador);
            }
        }
        return lista;
    }

    public List<SesionJugador> reservasVencidas(long ahora, long espera) {
        List<SesionJugador> lista = new ArrayList<SesionJugador>();
        for (SesionJugador jugador : jugadores) {
            if (!jugador.estaLibre() && !jugador.estaConectado()
                    && ahora - jugador.getUltimaActividadMilis() > espera) {
                lista.add(jugador);
            }
        }
        return lista;
    }

    public long tiempoReconexion(long ahora, long espera) {
        long restante = 0;
        for (SesionJugador jugador : jugadores) {
            if (!jugador.estaLibre() && !jugador.estaConectado()) {
                restante = Math.max(restante, espera - (ahora - jugador.getUltimaActividadMilis()));
            }
        }
        return Math.max(0, restante);
    }

    public boolean hayReservas() {
        for (SesionJugador jugador : jugadores) {
            if (!jugador.estaLibre() && !jugador.estaConectado()) {
                return true;
            }
        }
        return false;
    }

    public boolean todosListos() {
        for (SesionJugador jugador : jugadores) {
            if (jugador.estaLibre() || !jugador.estaConectado() || !jugador.estaListo()) {
                return false;
            }
        }
        return true;
    }

    public void reiniciarListos() {
        for (SesionJugador jugador : jugadores) {
            jugador.setListo(false);
        }
    }

    public SesionJugador get(int numero) {
        return jugadores[numero - 1];
    }

    public SesionJugador[] todos() {
        return jugadores;
    }
}
