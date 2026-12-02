package juego.chihiro.servidor;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.util.Collections;
import java.util.Enumeration;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;

import juego.chihiro.mundo.Nivel;
import juego.chihiro.mundo.FasePartida;
import juego.chihiro.mundo.EstadoPartida;
import juego.chihiro.mundo.TipoEspiritu;
import juego.chihiro.servidor.fisica.MapaInvalidoException;
import juego.chihiro.servidor.fisica.MapaServidor;
import juego.chihiro.servidor.logica.Aviso;
import juego.chihiro.servidor.logica.JugadorServidor;
import juego.chihiro.servidor.logica.Partida;
import juego.chihiro.servidor.logica.PedidoServidor;
import juego.chihiro.servidor.logica.TinaServidor;
import juego.chihiro.servidor.sesiones.GestorSesiones;
import juego.chihiro.servidor.sesiones.SesionJugador;
import juego.chihiro.utiles.Constantes;

public class ServidorJuego extends ApplicationAdapter {

    public static final int TICKS_POR_SEGUNDO = 60;
    private static final int MAXIMO_PAQUETES_POR_TICK = 256;
    private static final long TIEMPO_SIN_RESPUESTA = 5000;
    private static final long TIEMPO_RECONEXION = 15000;
    private static final int TICKS_ENTRE_ESTADOS = 3;

    private final ServidorUdp red;
    private final GestorSesiones sesiones = new GestorSesiones();
    private final MapaServidor[] mapas = new MapaServidor[Nivel.values().length];
    private boolean mapasListos;
    private Nivel nivel = Nivel.SALON;
    private int puntajeAcumulado;
    private Partida partida;
    private FasePartida fase = FasePartida.SALA;
    private String nombreServidor = "Casa de Baños";
    private long ticks;
    private long secuenciaEstado;
    private long instanteAnterior;

    public ServidorJuego(ServidorUdp red) {
        this.red = red;
    }

    @Override
    public void create() {
        try {
            for (Nivel cadaNivel : Nivel.values()) {
                mapas[cadaNivel.ordinal()] = new MapaServidor(cadaNivel.getRutaMapa());
            }
        } catch (MapaInvalidoException e) {
            Registro.error("No se pudo cargar un mapa del servidor", e);
            Gdx.app.exit();
            return;
        }
        mapasListos = true;
        instanteAnterior = System.nanoTime();
        nombreServidor = buscarNombreDelEquipo();

        Registro.info("Servidor de El Viaje de Chihiro escuchando por UDP en el puerto " + red.getPuerto());
        for (Nivel cadaNivel : Nivel.values()) {
            MapaServidor mapa = mapas[cadaNivel.ordinal()];
            Registro.info("Nivel " + cadaNivel.getNumero() + " (" + cadaNivel.getNombre() + "): "
                + mapa.getColisiones().size + " paredes y " + mapa.getInteractivos().size + " objetos interactivos");
        }
        Registro.info("Box2D se crea de cero al empezar cada partida.");
        mostrarDirecciones();
        Registro.info("Esperando jugadores. Comandos disponibles: estado, ip, terminar, ayuda, salir");
    }

    private String buscarNombreDelEquipo() {
        try {
            return "Casa de Baños de " + InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException e) {
            return nombreServidor;
        }
    }

    public void mostrarDirecciones() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            boolean encontrada = false;
            if (interfaces != null) {
                for (NetworkInterface interfaz : Collections.list(interfaces)) {
                    if (!interfaz.isUp() || interfaz.isLoopback() || interfaz.isVirtual()) continue;
                    for (InetAddress direccion : Collections.list(interfaz.getInetAddresses())) {
                        if (direccion instanceof Inet4Address) {
                            Registro.info("IP para conectarse: " + direccion.getHostAddress());
                            encontrada = true;
                        }
                    }
                }
            }
            if (!encontrada) Registro.aviso("No se encontró ninguna IP de red. Para probar en esta PC usá 127.0.0.1.");
        } catch (SocketException e) {
            Registro.error("No se pudieron listar las interfaces de red", e);
        }
    }

    @Override
    public void render() {
        if (!mapasListos) {
            return;
        }
        long ahora = System.nanoTime();
        float delta = (ahora - instanteAnterior) / 1_000_000_000f;
        instanteAnterior = ahora;
        ticks++;
        long ahoraMilis = System.currentTimeMillis();

        procesarEntrantes();
        revisarDesconexiones(ahoraMilis);
        actualizarFase();
        atenderPausas();
        if (partida != null && fase == FasePartida.JUGANDO) {
            simular(delta);
        }
        if (ticks % TICKS_ENTRE_ESTADOS == 0) {
            difundirEstado();
        }
    }

    private void procesarEntrantes() {
        int procesados = 0;
        ServidorUdp.Paquete paquete;
        while (procesados < MAXIMO_PAQUETES_POR_TICK && (paquete = red.siguiente()) != null) {
            procesados++;
            try {
                String[] campos = paquete.getTexto().split(";", -1);
                if (campos.length == 0) continue;
                if ("CONECTAR".equals(campos[0])) conectar(paquete, campos);
                if ("ENTRADA".equals(campos[0])) recibirEntrada(paquete, campos);
                if ("DESCONECTAR".equals(campos[0])) desconectar(paquete);
            } catch (RuntimeException e) {
                Registro.aviso("Se ignoró un mensaje inválido de " + paquete.getOrigen());
            }
        }
    }

    private void conectar(ServidorUdp.Paquete paquete, String[] campos) {
        if (campos.length < 2) return;
        SesionJugador conocida = sesiones.buscar(paquete.getOrigen());
        boolean vuelve = conocida != null && !conocida.estaConectado();
        if (fase != FasePartida.SALA && conocida == null) {
            red.enviar("RECHAZO;PARTIDA_EN_CURSO", paquete.getOrigen());
            return;
        }
        SesionJugador sesion = sesiones.conectar(campos[1], paquete.getOrigen(), System.currentTimeMillis());
        if (sesion == null) {
            red.enviar("RECHAZO;SALA_LLENA", paquete.getOrigen());
            return;
        }
        red.enviar("OK;" + sesion.getNumero(), paquete.getOrigen());
        if (vuelve) anunciarRegreso(sesion);
        else if (conocida == null) Registro.info("Jugador " + sesion.getNumero() + " conectado desde " + paquete.getOrigen());
    }

    private void anunciarRegreso(SesionJugador sesion) {
        difundirEvento("JUGADOR_RECONECTADO", String.valueOf(sesion.getNumero()));
        if (fase == FasePartida.ESPERANDO_JUGADOR && !sesiones.hayReservas()) fase = FasePartida.PAUSA;
    }

    private void recibirEntrada(ServidorUdp.Paquete paquete, String[] campos) {
        SesionJugador sesion = sesiones.buscar(paquete.getOrigen());
        if (sesion == null || campos.length < 6) return;
        if (!sesion.estaConectado()) {
            sesion.setConectado(true);
            anunciarRegreso(sesion);
        }
        sesion.recibir(Float.parseFloat(campos[1]), Float.parseFloat(campos[2]),
            Integer.parseInt(campos[3]), Integer.parseInt(campos[4]),
            "1".equals(campos[5]), System.currentTimeMillis());
    }

    private void enviarEvento(SesionJugador sesion, String tipo, String... datos) {
        if (sesion == null || !sesion.estaConectado()) return;
        StringBuilder texto = new StringBuilder("EVENTO;").append(tipo);
        for (String dato : datos) texto.append(";").append(dato.replace(";", ","));
        red.enviar(texto.toString(), sesion.getDireccion());
    }

    private void difundirEvento(String tipo, String... datos) {
        for (SesionJugador sesion : sesiones.conectados()) enviarEvento(sesion, tipo, datos);
    }

    private void desconectar(ServidorUdp.Paquete paquete) {
        SesionJugador sesion = sesiones.buscar(paquete.getOrigen());
        if (sesion != null) liberar(sesion);
    }

    private void revisarDesconexiones(long ahora) {
        for (SesionJugador sesion : sesiones.vencidos(ahora, TIEMPO_SIN_RESPUESTA)) {
            Registro.aviso("Jugador " + sesion.getNumero() + " no responde hace "
                + (TIEMPO_SIN_RESPUESTA / 1000) + " segundos");
            perderConexion(sesion);
        }
        for (SesionJugador sesion : sesiones.reservasVencidas(ahora, TIEMPO_RECONEXION)) {
            Registro.aviso("Jugador " + sesion.getNumero() + " no volvió a tiempo: se libera su lugar");
            liberar(sesion);
        }
    }

    private void perderConexion(SesionJugador sesion) {
        boolean partidaEnCurso = fase == FasePartida.JUGANDO
            || fase == FasePartida.PAUSA
            || fase == FasePartida.ESPERANDO_JUGADOR;
        if (!partidaEnCurso) {
            liberar(sesion);
            return;
        }
        sesion.desconectar(System.currentTimeMillis());
        fase = FasePartida.ESPERANDO_JUGADOR;
        difundirEvento("JUGADOR_DESCONECTADO", String.valueOf(sesion.getNumero()));
        Registro.aviso("La partida queda en espera: el jugador " + sesion.getNumero() + " puede volver hasta "
            + (TIEMPO_RECONEXION / 1000) + " segundos después de su último paquete");
    }

    private void liberar(SesionJugador sesion) {
        int numero = sesion.getNumero();
        sesion.liberar();
        difundirEvento("JUGADOR_DESCONECTADO", String.valueOf(numero));
        if (fase != FasePartida.SALA) {
            volverALaSala();
        }
    }

    private void actualizarFase() {
        if (fase == FasePartida.SALA && sesiones.todosListos()) {
            comenzarPartida();
        } else if (fase == FasePartida.TERMINADA && sesiones.todosListos()) {
            String anuncio = elegirSiguienteNivel();
            comenzarPartida();
            difundirEvento("AVISO", anuncio, "PEDIDO_COMPLETO");
        }
    }

    private String elegirSiguienteNivel() {
        if (!partida.gano()) {
            Registro.info("Los dos jugadores votaron reintentar el nivel " + nivel.getNumero());
            return "¡Revancha! Otra vez el nivel " + nivel.getNumero();
        }
        if (nivel.esElUltimo()) {
            Registro.info("Completaron los " + Nivel.values().length + " niveles con "
                + (puntajeAcumulado + partida.getPuntaje()) + " puntos. Empieza otra noche desde el nivel 1");
            nivel = Nivel.SALON;
            puntajeAcumulado = 0;
            return "¡Empieza otra noche en la casa de baños!";
        }
        puntajeAcumulado += partida.getPuntaje();
        nivel = nivel.siguiente();
        Registro.info("Los dos jugadores pasan al nivel " + nivel.getNumero() + ": " + nivel.getNombre());
        return "Nivel " + nivel.getNumero() + ": " + nivel.getNombre();
    }

    private void atenderPausas() {
        for (SesionJugador sesion : sesiones.conectados()) {
            if (!sesion.consumirPausa()) {
                continue;
            }
            if (fase == FasePartida.JUGANDO) {
                fase = FasePartida.PAUSA;
                difundirEvento("AVISO", "El jugador " + sesion.getNumero() + " pausó la partida", "NINGUNO");
                Registro.info("Jugador " + sesion.getNumero() + " pausó la partida");
            } else if (fase == FasePartida.PAUSA) {
                fase = FasePartida.JUGANDO;
                difundirEvento("AVISO", "El jugador " + sesion.getNumero() + " reanudó la partida", "NINGUNO");
                Registro.info("Jugador " + sesion.getNumero() + " reanudó la partida");
            }
        }
    }

    private void simular(float delta) {
        for (SesionJugador sesion : sesiones.todos()) {
            partida.aplicarEntrada(sesion.getNumero(), sesion.getEjeX(), sesion.getEjeY(),
                sesion.getContadorInteraccion());
        }
        partida.actualizar(delta);
        for (Aviso aviso : partida.retirarAvisos()) {
            if (aviso.getJugador() == 0) {
                difundirEvento("AVISO", aviso.getTexto(), aviso.getEfecto().name());
            } else {
                enviarEvento(sesiones.get(aviso.getJugador()), "AVISO", aviso.getTexto(), aviso.getEfecto().name());
            }
        }
        if (partida.estaTerminada()) {
            fase = FasePartida.TERMINADA;
            difundirEvento("FIN_PARTIDA", partida.gano() ? "1" : "0", String.valueOf(partida.getPuntaje()));
            sesiones.reiniciarListos();
            Registro.info("Partida terminada. " + (partida.gano() ? "Ganaron" : "Perdieron")
                + " el nivel " + nivel.getNumero() + " con " + partida.getPuntaje()
                + " puntos. Pueden votar desde el juego para seguir.");
        }
    }

    private void comenzarPartida() {
        sesiones.reiniciarListos();
        int[] contadores = new int[Constantes.CANTIDAD_JUGADORES];
        for (SesionJugador sesion : sesiones.todos()) {
            contadores[sesion.getNumero() - 1] = sesion.getContadorInteraccion();
            sesion.reiniciarPausa();
        }
        descartarPartida();
        partida = new Partida(mapas[nivel.ordinal()], nivel, contadores);
        fase = FasePartida.JUGANDO;
        difundirEvento("INICIO_PARTIDA", String.valueOf(nivel.getNumero()), nivel.getNombre());
        Registro.info("Comienza el nivel " + nivel.getNumero() + " (" + nivel.getNombre()
            + ") con un mundo Box2D nuevo");
    }

    private void descartarPartida() {
        if (partida != null) {
            partida.dispose();
            partida = null;
        }
    }

    private void volverALaSala() {
        fase = FasePartida.SALA;
        nivel = Nivel.SALON;
        puntajeAcumulado = 0;
        sesiones.reiniciarListos();
        descartarPartida();
        Registro.info("La partida se canceló: se vuelve a la sala de espera");
    }

    private void difundirEstado() {
        EstadoPartida instantanea = new EstadoPartida();
        instantanea.setSecuencia(++secuenciaEstado);
        instantanea.setFase(fase);
        instantanea.setNivel(nivel, puntajeAcumulado);
        instantanea.setSegundosParaReconexion((int) (sesiones.tiempoReconexion(System.currentTimeMillis(), TIEMPO_RECONEXION) / 1000));
        for (SesionJugador sesion : sesiones.todos()) {
            instantanea.setJugador(sesion.getNumero(), sesion.estaConectado(), sesion.estaListo());
        }
        if (partida != null) {
            completarConLaPartida(instantanea);
        }
        String mensaje = instantanea.aTexto();
        for (SesionJugador sesion : sesiones.conectados()) {
            red.enviar(mensaje, sesion.getDireccion());
        }
    }

    private void completarConLaPartida(EstadoPartida instantanea) {
        instantanea.setPartida(partida.getTiempoRestante(), partida.getPedidosCompletados(),
            partida.getPedidosFallidos(), partida.getPuntaje(), partida.gano());
        instantanea.setCaldera(partida.estaLaCalderaEncendida(), partida.estaElAguaCaliente(),
            partida.getProporcionCaldera());
        for (int numero = 1; numero <= Constantes.CANTIDAD_JUGADORES; numero++) {
            JugadorServidor jugador = partida.getJugador(numero);
            instantanea.setCuerpo(numero, jugador.getCentroX(), jugador.getCentroY(), jugador.getDireccion(),
                jugador.estaEnMovimiento(), jugador.getObjetoEnMano());
        }
        for (TinaServidor tina : partida.getTinas()) {
            PedidoServidor pedido = tina.getPedido();
            instantanea.agregarTina(tina.getEstado(),
                pedido == null ? TipoEspiritu.COMUN : pedido.getTipo(),
                pedido != null && pedido.faltaSal(),
                pedido != null && pedido.faltaAgua(),
                pedido != null && pedido.faltaHierbas(),
                pedido == null ? 0f : pedido.getProporcionRestante());
        }
    }

    public void terminarPartida() {
        if (partida == null || (fase != FasePartida.JUGANDO && fase != FasePartida.PAUSA)) {
            Registro.aviso("No hay ninguna partida en curso para terminar");
            return;
        }
        Registro.info("Se termina la partida desde la consola");
        partida.forzarFin();
        fase = FasePartida.JUGANDO;
    }

    public void imprimirEstado() {
        Registro.info("Fase: " + fase + " | Nivel: " + nivel.getNumero() + " | Ticks: " + ticks);
        for (SesionJugador sesion : sesiones.todos()) {
            String detalle = sesion.estaLibre()
                ? "libre"
                : sesion.getNombre() + " en " + sesion.getDireccion()
                    + (sesion.estaConectado() ? " (conectado)" : " (reconectando)")
                    + (sesion.estaListo() ? " (listo)" : "");
            Registro.info("Jugador " + sesion.getNumero() + ": " + detalle);
        }
        if (partida != null) {
            Registro.info("Tiempo: " + Math.round(partida.getTiempoRestante()) + " s | Pedidos: "
                + partida.getPedidosCompletados() + " | Fallos: " + partida.getPedidosFallidos()
                + " | Puntaje: " + partida.getPuntaje());
        }
    }

    private void avisarCierre() {
        String cierre = "DESCONECTAR;El servidor se cerró";
        for (SesionJugador sesion : sesiones.conectados()) {
            for (int i = 0; i < 3; i++) {
                red.enviar(cierre, sesion.getDireccion());
            }
        }
    }

    @Override
    public void dispose() {
        avisarCierre();
        descartarPartida();
        red.cerrar();
        Registro.info("Servidor cerrado.");
        Registro.cerrarArchivo();
    }
}
