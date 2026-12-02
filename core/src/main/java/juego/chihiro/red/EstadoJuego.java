package juego.chihiro.red;

import java.util.ArrayList;
import java.util.List;

import juego.chihiro.entidades.Direccion;
import juego.chihiro.mundo.EstadoTina;
import juego.chihiro.mundo.Nivel;
import juego.chihiro.mundo.ObjetoEnMano;
import juego.chihiro.mundo.TipoEspiritu;
import juego.chihiro.utiles.Constantes;

public class EstadoJuego {

    private FasePartida fase = FasePartida.SALA;
    private Nivel nivel = Nivel.SALON;
    private int puntajeAcumulado;
    private float tiempoRestante = Nivel.SALON.getDuracion();
    private int pedidosCompletados;
    private int pedidosFallidos;
    private int puntaje;
    private boolean calderaEncendida;
    private boolean aguaCaliente;
    private float proporcionCaldera;
    private boolean gano;
    private final DatosJugador[] jugadores = new DatosJugador[Constantes.CANTIDAD_JUGADORES];
    private final List<DatosTina> tinas = new ArrayList<DatosTina>();

    public EstadoJuego() {
        for (int i = 0; i < jugadores.length; i++) {
            jugadores[i] = new DatosJugador();
        }
    }

    public String aTexto() {
        StringBuilder texto = new StringBuilder(Protocolo.ESTADO);
        agregar(texto, fase.ordinal());
        agregar(texto, nivel.ordinal());
        agregar(texto, puntajeAcumulado);
        agregar(texto, redondear(tiempoRestante));
        agregar(texto, pedidosCompletados);
        agregar(texto, pedidosFallidos);
        agregar(texto, puntaje);
        agregar(texto, calderaEncendida);
        agregar(texto, aguaCaliente);
        agregar(texto, redondear(proporcionCaldera));
        agregar(texto, gano);
        for (DatosJugador jugador : jugadores) {
            agregar(texto, jugador.conectado);
            agregar(texto, jugador.listo);
            agregar(texto, redondear(jugador.x));
            agregar(texto, redondear(jugador.y));
            agregar(texto, jugador.direccion.ordinal());
            agregar(texto, jugador.enMovimiento);
            agregar(texto, jugador.objeto.ordinal());
        }
        agregar(texto, tinas.size());
        for (DatosTina tina : tinas) {
            agregar(texto, tina.estado.ordinal());
            agregar(texto, tina.tipo.ordinal());
            agregar(texto, tina.faltaSal);
            agregar(texto, tina.faltaAgua);
            agregar(texto, tina.faltaHierbas);
            agregar(texto, redondear(tina.proporcion));
        }
        return texto.toString();
    }

    public static EstadoJuego desdeTexto(String mensaje) {
        Lector lector = new Lector(mensaje.split(Protocolo.SEPARADOR));
        EstadoJuego estado = new EstadoJuego();
        estado.fase = FasePartida.values()[lector.entero()];
        estado.nivel = Nivel.values()[lector.entero()];
        estado.puntajeAcumulado = lector.entero();
        estado.tiempoRestante = lector.decimal();
        estado.pedidosCompletados = lector.entero();
        estado.pedidosFallidos = lector.entero();
        estado.puntaje = lector.entero();
        estado.calderaEncendida = lector.booleano();
        estado.aguaCaliente = lector.booleano();
        estado.proporcionCaldera = lector.decimal();
        estado.gano = lector.booleano();
        for (DatosJugador jugador : estado.jugadores) {
            jugador.conectado = lector.booleano();
            jugador.listo = lector.booleano();
            jugador.x = lector.decimal();
            jugador.y = lector.decimal();
            jugador.direccion = Direccion.values()[lector.entero()];
            jugador.enMovimiento = lector.booleano();
            jugador.objeto = ObjetoEnMano.values()[lector.entero()];
        }
        int cantidadTinas = lector.entero();
        for (int i = 0; i < cantidadTinas; i++) {
            DatosTina tina = new DatosTina();
            tina.estado = EstadoTina.values()[lector.entero()];
            tina.tipo = TipoEspiritu.values()[lector.entero()];
            tina.faltaSal = lector.booleano();
            tina.faltaAgua = lector.booleano();
            tina.faltaHierbas = lector.booleano();
            tina.proporcion = lector.decimal();
            estado.tinas.add(tina);
        }
        return estado;
    }

    private static void agregar(StringBuilder texto, Object valor) {
        texto.append(Protocolo.SEPARADOR).append(valor);
    }

    private static float redondear(float valor) {
        return Math.round(valor * 100f) / 100f;
    }

    public FasePartida getFase() {
        return fase;
    }

    public void setFase(FasePartida fase) {
        this.fase = fase;
    }

    public Nivel getNivel() {
        return nivel;
    }

    public int getPuntajeTotal() {
        return puntajeAcumulado + puntaje;
    }

    public void setNivel(Nivel nivel, int puntajeAcumulado) {
        this.nivel = nivel;
        this.puntajeAcumulado = puntajeAcumulado;
    }

    public float getTiempoRestante() {
        return tiempoRestante;
    }

    public int getPedidosCompletados() {
        return pedidosCompletados;
    }

    public int getPedidosFallidos() {
        return pedidosFallidos;
    }

    public int getPuntaje() {
        return puntaje;
    }

    public boolean estaLaCalderaEncendida() {
        return calderaEncendida;
    }

    public boolean estaElAguaCaliente() {
        return aguaCaliente;
    }

    public float getProporcionCaldera() {
        return proporcionCaldera;
    }

    public boolean gano() {
        return gano;
    }

    public void setPartida(float tiempoRestante, int pedidosCompletados, int pedidosFallidos, int puntaje, boolean gano) {
        this.tiempoRestante = tiempoRestante;
        this.pedidosCompletados = pedidosCompletados;
        this.pedidosFallidos = pedidosFallidos;
        this.puntaje = puntaje;
        this.gano = gano;
    }

    public void setCaldera(boolean encendida, boolean caliente, float proporcion) {
        this.calderaEncendida = encendida;
        this.aguaCaliente = caliente;
        this.proporcionCaldera = proporcion;
    }

    public boolean estaConectado(int numeroJugador) {
        return jugadores[numeroJugador - 1].conectado;
    }

    public boolean estaListo(int numeroJugador) {
        return jugadores[numeroJugador - 1].listo;
    }

    public void setJugador(int numeroJugador, boolean conectado, boolean listo) {
        jugadores[numeroJugador - 1].conectado = conectado;
        jugadores[numeroJugador - 1].listo = listo;
    }

    public void setCuerpo(int numeroJugador, float x, float y, Direccion direccion, boolean enMovimiento, ObjetoEnMano objeto) {
        DatosJugador jugador = jugadores[numeroJugador - 1];
        jugador.x = x;
        jugador.y = y;
        jugador.direccion = direccion;
        jugador.enMovimiento = enMovimiento;
        jugador.objeto = objeto;
    }

    public DatosJugador getJugador(int numeroJugador) {
        return jugadores[numeroJugador - 1];
    }

    public void agregarTina(EstadoTina estado, TipoEspiritu tipo, boolean faltaSal, boolean faltaAgua,
                            boolean faltaHierbas, float proporcion) {
        DatosTina tina = new DatosTina();
        tina.estado = estado;
        tina.tipo = tipo;
        tina.faltaSal = faltaSal;
        tina.faltaAgua = faltaAgua;
        tina.faltaHierbas = faltaHierbas;
        tina.proporcion = proporcion;
        tinas.add(tina);
    }

    public List<DatosTina> getTinas() {
        return tinas;
    }

    private static class Lector {
        private final String[] partes;
        private int indice = 1;

        private Lector(String[] partes) {
            this.partes = partes;
        }

        private int entero() {
            return Integer.parseInt(partes[indice++]);
        }

        private float decimal() {
            return Float.parseFloat(partes[indice++]);
        }

        private boolean booleano() {
            return Boolean.parseBoolean(partes[indice++]);
        }
    }

    public static class DatosJugador {
        private boolean conectado;
        private boolean listo;
        private float x;
        private float y;
        private Direccion direccion = Direccion.ABAJO;
        private boolean enMovimiento;
        private ObjetoEnMano objeto = ObjetoEnMano.NADA;

        public boolean estaConectado() {
            return conectado;
        }

        public float getX() {
            return x;
        }

        public float getY() {
            return y;
        }

        public Direccion getDireccion() {
            return direccion;
        }

        public boolean estaEnMovimiento() {
            return enMovimiento;
        }

        public ObjetoEnMano getObjeto() {
            return objeto;
        }
    }

    public static class DatosTina {
        private EstadoTina estado = EstadoTina.LIBRE;
        private TipoEspiritu tipo = TipoEspiritu.COMUN;
        private boolean faltaSal;
        private boolean faltaAgua;
        private boolean faltaHierbas;
        private float proporcion;

        public EstadoTina getEstado() {
            return estado;
        }

        public TipoEspiritu getTipo() {
            return tipo;
        }

        public boolean faltaHierbas() {
            return faltaHierbas;
        }

        public boolean faltaSal() {
            return faltaSal;
        }

        public boolean faltaAgua() {
            return faltaAgua;
        }

        public float getProporcion() {
            return proporcion;
        }
    }
}
