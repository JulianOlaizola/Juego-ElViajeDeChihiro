package juego.chihiro.servidor;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;

import juego.chihiro.audio.Efecto;
import juego.chihiro.mundo.Nivel;
import juego.chihiro.mundo.TipoEspiritu;
import juego.chihiro.red.Aviso;
import juego.chihiro.red.EstadoJuego;
import juego.chihiro.red.FasePartida;
import juego.chihiro.red.HiloUdp;
import juego.chihiro.red.Paquete;
import juego.chihiro.red.Protocolo;
import juego.chihiro.servidor.fisica.MapaInvalidoException;
import juego.chihiro.servidor.fisica.MapaServidor;
import juego.chihiro.servidor.logica.JugadorServidor;
import juego.chihiro.servidor.logica.Partida;
import juego.chihiro.servidor.logica.PedidoServidor;
import juego.chihiro.servidor.logica.TinaServidor;
import juego.chihiro.utiles.Constantes;

public class ServidorJuego extends ApplicationAdapter {

    public static final int TICKS_POR_SEGUNDO = 60;

    private final HiloUdp red;
    private final JugadorConectado[] jugadores = new JugadorConectado[Constantes.CANTIDAD_JUGADORES];
    private final MapaServidor[] mapas = new MapaServidor[Nivel.values().length];
    private FasePartida fase = FasePartida.SALA;
    private Nivel nivel = Nivel.SALON;
    private int puntajeAcumulado;
    private Partida partida;
    private long ticks;
    private long instanteAnterior;

    public ServidorJuego(HiloUdp red) {
        this.red = red;
    }

    @Override
    public void create() {
        try {
            for (Nivel cadaNivel : Nivel.values()) {
                mapas[cadaNivel.ordinal()] = new MapaServidor(cadaNivel.getRutaMapa());
            }
        } catch (MapaInvalidoException e) {
            System.out.println("No se pudo cargar un mapa: " + e.getMessage());
            Gdx.app.exit();
            return;
        }
        instanteAnterior = System.nanoTime();
        System.out.println("Servidor escuchando en el puerto " + Protocolo.PUERTO_SERVIDOR + ". Esperando jugadores...");
    }

    @Override
    public void render() {
        long ahora = System.nanoTime();
        float delta = (ahora - instanteAnterior) / 1_000_000_000f;
        instanteAnterior = ahora;
        ticks++;

        procesarPaquetes();
        revisarJugadoresCaidos();
        actualizarFase();
        if (fase == FasePartida.JUGANDO) {
            simular(delta);
        }
        if (ticks % Protocolo.TICKS_ENTRE_ESTADOS == 0) {
            difundirEstado();
        }
    }

    private void procesarPaquetes() {
        Paquete paquete;
        while ((paquete = red.siguiente()) != null) {
            try {
                atender(paquete);
            } catch (NumberFormatException | IndexOutOfBoundsException e) {
                System.out.println("Mensaje inválido: " + paquete.getTexto());
            }
        }
    }

    private void atender(Paquete paquete) {
        String[] partes = paquete.getTexto().split(Protocolo.SEPARADOR);
        String tipo = partes[0];
        if (tipo.equals(Protocolo.CONECTAR)) {
            conectar(paquete);
            return;
        }
        int numero = buscarJugador(paquete);
        if (numero == 0) {
            return;
        }
        JugadorConectado jugador = jugadores[numero - 1];
        jugador.registrarMensaje();
        switch (tipo) {
            case Protocolo.MOVER:
                jugador.setEjes(Integer.parseInt(partes[1]), Integer.parseInt(partes[2]));
                break;
            case Protocolo.INTERACTUAR:
                if (fase == FasePartida.JUGANDO) {
                    partida.pulsarInteraccion(numero);
                }
                break;
            case Protocolo.LISTO:
                if (fase == FasePartida.SALA || fase == FasePartida.TERMINADA) {
                    jugador.alternarListo();
                }
                break;
            case Protocolo.PAUSA:
                alternarPausa(numero);
                break;
            case Protocolo.SALIR:
                liberar(numero);
                break;
            default:
                break;
        }
    }

    private void conectar(Paquete paquete) {
        int numero = buscarJugador(paquete);
        if (numero == 0) {
            numero = buscarLugarLibre();
            if (numero == 0) {
                red.enviar(Protocolo.LLENO, paquete.getIp(), paquete.getPuerto());
                return;
            }
            jugadores[numero - 1] = new JugadorConectado(paquete.getIp(), paquete.getPuerto());
            System.out.println("Jugador " + numero + " conectado desde " + paquete.getIp().getHostAddress());
        }
        jugadores[numero - 1].registrarMensaje();
        red.enviar(Protocolo.OK + Protocolo.SEPARADOR + numero, paquete.getIp(), paquete.getPuerto());
    }

    private int buscarJugador(Paquete paquete) {
        for (int i = 0; i < jugadores.length; i++) {
            if (jugadores[i] != null && jugadores[i].esElMismo(paquete.getIp(), paquete.getPuerto())) {
                return i + 1;
            }
        }
        return 0;
    }

    private int buscarLugarLibre() {
        for (int i = 0; i < jugadores.length; i++) {
            if (jugadores[i] == null) {
                return i + 1;
            }
        }
        return 0;
    }

    private void revisarJugadoresCaidos() {
        for (int numero = 1; numero <= jugadores.length; numero++) {
            JugadorConectado jugador = jugadores[numero - 1];
            if (jugador != null && jugador.estaCaido()) {
                System.out.println("Jugador " + numero + " dejó de responder");
                liberar(numero);
            }
        }
    }

    private void liberar(int numero) {
        jugadores[numero - 1] = null;
        System.out.println("Jugador " + numero + " salió");
        if (fase != FasePartida.SALA) {
            volverALaSala();
        }
    }

    private void volverALaSala() {
        fase = FasePartida.SALA;
        nivel = Nivel.SALON;
        puntajeAcumulado = 0;
        reiniciarListos();
        descartarPartida();
        System.out.println("Se canceló la partida: vuelven a la sala de espera");
    }

    private boolean estanTodosListos() {
        for (JugadorConectado jugador : jugadores) {
            if (jugador == null || !jugador.estaListo()) {
                return false;
            }
        }
        return true;
    }

    private void reiniciarListos() {
        for (JugadorConectado jugador : jugadores) {
            if (jugador != null) {
                jugador.setListo(false);
            }
        }
    }

    private void actualizarFase() {
        boolean puedeEmpezar = fase == FasePartida.SALA || fase == FasePartida.TERMINADA;
        if (!puedeEmpezar || !estanTodosListos()) {
            return;
        }
        if (fase == FasePartida.TERMINADA) {
            elegirSiguienteNivel();
        }
        comenzarPartida();
    }

    private void elegirSiguienteNivel() {
        if (!partida.gano()) {
            System.out.println("Los dos jugadores votaron reintentar el nivel " + nivel.getNumero());
            return;
        }
        if (nivel.esElUltimo()) {
            System.out.println("Completaron los " + Nivel.values().length + " niveles. Empieza otra noche desde el nivel 1");
            nivel = Nivel.SALON;
            puntajeAcumulado = 0;
            return;
        }
        puntajeAcumulado += partida.getPuntaje();
        nivel = nivel.siguiente();
        System.out.println("Los dos jugadores pasan al nivel " + nivel.getNumero());
    }

    private void comenzarPartida() {
        reiniciarListos();
        descartarPartida();
        partida = new Partida(mapas[nivel.ordinal()], nivel);
        fase = FasePartida.JUGANDO;
        System.out.println("Comienza el nivel " + nivel.getNumero() + " (" + nivel.getNombre() + ")");
    }

    private void alternarPausa(int numero) {
        if (fase == FasePartida.JUGANDO) {
            fase = FasePartida.PAUSA;
            avisarATodos("El jugador " + numero + " pausó la partida", Efecto.NINGUNO);
        } else if (fase == FasePartida.PAUSA) {
            fase = FasePartida.JUGANDO;
            avisarATodos("El jugador " + numero + " reanudó la partida", Efecto.NINGUNO);
        }
    }

    private void simular(float delta) {
        for (int numero = 1; numero <= jugadores.length; numero++) {
            JugadorConectado jugador = jugadores[numero - 1];
            partida.mover(numero, jugador.getEjeX(), jugador.getEjeY());
        }
        partida.actualizar(delta);
        for (Aviso aviso : partida.retirarAvisos()) {
            enviarAviso(aviso);
        }
        if (partida.estaTerminada()) {
            fase = FasePartida.TERMINADA;
            reiniciarListos();
            System.out.println("Partida terminada: " + (partida.gano() ? "ganaron" : "perdieron")
                + " el nivel " + nivel.getNumero() + " con " + partida.getPuntaje() + " puntos");
        }
    }

    private void enviarAviso(Aviso aviso) {
        if (aviso.getJugador() == 0) {
            avisarATodos(aviso.getTexto(), aviso.getEfecto());
            return;
        }
        JugadorConectado jugador = jugadores[aviso.getJugador() - 1];
        if (jugador != null) {
            red.enviar(aviso.aTexto(), jugador.getIp(), jugador.getPuerto());
        }
    }

    private void avisarATodos(String texto, Efecto efecto) {
        String mensaje = new Aviso(0, texto, efecto).aTexto();
        for (JugadorConectado jugador : jugadores) {
            if (jugador != null) {
                red.enviar(mensaje, jugador.getIp(), jugador.getPuerto());
            }
        }
    }

    private void difundirEstado() {
        EstadoJuego estado = new EstadoJuego();
        estado.setFase(fase);
        estado.setNivel(nivel, puntajeAcumulado);
        for (int numero = 1; numero <= jugadores.length; numero++) {
            JugadorConectado jugador = jugadores[numero - 1];
            estado.setJugador(numero, jugador != null, jugador != null && jugador.estaListo());
        }
        if (partida != null) {
            completarConLaPartida(estado);
        }
        String mensaje = estado.aTexto();
        for (JugadorConectado jugador : jugadores) {
            if (jugador != null) {
                red.enviar(mensaje, jugador.getIp(), jugador.getPuerto());
            }
        }
    }

    private void completarConLaPartida(EstadoJuego estado) {
        estado.setPartida(partida.getTiempoRestante(), partida.getPedidosCompletados(),
            partida.getPedidosFallidos(), partida.getPuntaje(), partida.gano());
        estado.setCaldera(partida.estaLaCalderaEncendida(), partida.estaElAguaCaliente(),
            partida.getProporcionCaldera());
        for (int numero = 1; numero <= Constantes.CANTIDAD_JUGADORES; numero++) {
            JugadorServidor jugador = partida.getJugador(numero);
            estado.setCuerpo(numero, jugador.getCentroX(), jugador.getCentroY(), jugador.getDireccion(),
                jugador.estaEnMovimiento(), jugador.getObjetoEnMano());
        }
        for (TinaServidor tina : partida.getTinas()) {
            PedidoServidor pedido = tina.getPedido();
            estado.agregarTina(tina.getEstado(),
                pedido == null ? TipoEspiritu.COMUN : pedido.getTipo(),
                pedido != null && pedido.faltaSal(),
                pedido != null && pedido.faltaAgua(),
                pedido != null && pedido.faltaHierbas(),
                pedido == null ? 0f : pedido.getProporcionRestante());
        }
    }

    private void descartarPartida() {
        if (partida != null) {
            partida.dispose();
            partida = null;
        }
    }

    @Override
    public void dispose() {
        descartarPartida();
        red.cerrar();
        System.out.println("Servidor cerrado.");
    }
}
