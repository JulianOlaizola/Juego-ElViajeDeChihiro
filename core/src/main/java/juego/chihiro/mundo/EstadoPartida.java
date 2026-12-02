package juego.chihiro.mundo;

import java.util.ArrayList;
import java.util.List;

import juego.chihiro.entidades.Direccion;
import juego.chihiro.utiles.Constantes;

public class EstadoPartida {

    private static final int MAXIMO_TINAS = 16;

    private long secuencia;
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
    private int segundosParaReconexion;
    private final DatosJugador[] jugadores = new DatosJugador[Constantes.CANTIDAD_JUGADORES];
    private final List<DatosTina> tinas = new ArrayList<DatosTina>();

    public EstadoPartida() {
        for (int i = 0; i < jugadores.length; i++) {
            jugadores[i] = new DatosJugador();
        }
    }

    public String aTexto() {
        List<String> campos = new ArrayList<String>();
        campos.add("ESTADO");
        campos.add(String.valueOf(secuencia));
        campos.add(fase.name());
        campos.add(String.valueOf(nivel.ordinal()));
        campos.add(String.valueOf(puntajeAcumulado));
        campos.add(decimal(tiempoRestante));
        campos.add(String.valueOf(pedidosCompletados));
        campos.add(String.valueOf(pedidosFallidos));
        campos.add(String.valueOf(puntaje));
        campos.add(bandera(calderaEncendida));
        campos.add(bandera(aguaCaliente));
        campos.add(decimal(proporcionCaldera));
        campos.add(bandera(gano));
        campos.add(String.valueOf(segundosParaReconexion));

        for (DatosJugador jugador : jugadores) {
            campos.add(bandera(jugador.conectado));
            campos.add(bandera(jugador.listo));
            campos.add(decimal(jugador.x));
            campos.add(decimal(jugador.y));
            campos.add(String.valueOf(jugador.direccion.ordinal()));
            campos.add(bandera(jugador.enMovimiento));
            campos.add(String.valueOf(jugador.objeto.ordinal()));
        }

        campos.add(String.valueOf(tinas.size()));
        for (DatosTina tina : tinas) {
            campos.add(String.valueOf(tina.estado.ordinal()));
            campos.add(String.valueOf(tina.tipo.ordinal()));
            campos.add(bandera(tina.faltaSal));
            campos.add(bandera(tina.faltaAgua));
            campos.add(bandera(tina.faltaHierbas));
            campos.add(decimal(tina.proporcion));
        }

        return String.join(";", campos);
    }

    public static EstadoPartida desdeTexto(String texto) {
        String[] campos = texto.split(";", -1);
        Lector lector = new Lector(campos);
        if (!"ESTADO".equals(lector.texto())) {
            throw new IllegalArgumentException("El paquete no contiene un estado");
        }

        EstadoPartida estado = new EstadoPartida();
        estado.secuencia = lector.largo();
        estado.fase = elemento(FasePartida.values(), lector.texto());
        estado.nivel = elemento(Nivel.values(), lector.entero());
        estado.puntajeAcumulado = lector.entero();
        estado.tiempoRestante = lector.decimal();
        estado.pedidosCompletados = lector.entero();
        estado.pedidosFallidos = lector.entero();
        estado.puntaje = lector.entero();
        estado.calderaEncendida = lector.bandera();
        estado.aguaCaliente = lector.bandera();
        estado.proporcionCaldera = lector.decimal();
        estado.gano = lector.bandera();
        estado.segundosParaReconexion = lector.entero();

        for (DatosJugador jugador : estado.jugadores) {
            jugador.conectado = lector.bandera();
            jugador.listo = lector.bandera();
            jugador.x = lector.decimal();
            jugador.y = lector.decimal();
            jugador.direccion = elemento(Direccion.values(), lector.entero());
            jugador.enMovimiento = lector.bandera();
            jugador.objeto = elemento(ObjetoEnMano.values(), lector.entero());
        }

        int cantidadTinas = lector.entero();
        if (cantidadTinas < 0 || cantidadTinas > MAXIMO_TINAS) {
            throw new IllegalArgumentException("Cantidad de tinas inválida");
        }
        for (int i = 0; i < cantidadTinas; i++) {
            DatosTina tina = new DatosTina();
            tina.estado = elemento(EstadoTina.values(), lector.entero());
            tina.tipo = elemento(TipoEspiritu.values(), lector.entero());
            tina.faltaSal = lector.bandera();
            tina.faltaAgua = lector.bandera();
            tina.faltaHierbas = lector.bandera();
            tina.proporcion = lector.decimal();
            estado.tinas.add(tina);
        }
        if (!lector.termino()) {
            throw new IllegalArgumentException("El estado tiene campos de más");
        }
        return estado;
    }

    private static <T> T elemento(T[] valores, int indice) {
        if (indice < 0 || indice >= valores.length) {
            throw new IllegalArgumentException("Valor fuera de rango");
        }
        return valores[indice];
    }

    private static <T extends Enum<T>> T elemento(T[] valores, String texto) {
        for (T valor : valores) {
            if (valor.name().equals(texto)) {
                return valor;
            }
        }
        throw new IllegalArgumentException("Valor desconocido: " + texto);
    }

    private static String bandera(boolean valor) {
        return valor ? "1" : "0";
    }

    private static String decimal(float valor) {
        return String.valueOf(Math.round(valor * 100f) / 100f);
    }

    public long getSecuencia() {
        return secuencia;
    }

    public void setSecuencia(long secuencia) {
        this.secuencia = secuencia;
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

    public int getPuntajeAcumulado() {
        return puntajeAcumulado;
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

    public void setPartida(float tiempo, int completados, int fallidos, int puntos, boolean gano) {
        tiempoRestante = tiempo;
        pedidosCompletados = completados;
        pedidosFallidos = fallidos;
        puntaje = puntos;
        this.gano = gano;
    }

    public int getSegundosParaReconexion() {
        return segundosParaReconexion;
    }

    public void setSegundosParaReconexion(int segundos) {
        segundosParaReconexion = segundos;
    }

    public void setCaldera(boolean encendida, boolean caliente, float proporcion) {
        calderaEncendida = encendida;
        aguaCaliente = caliente;
        proporcionCaldera = proporcion;
    }

    public boolean estaConectado(int numero) {
        return jugadores[numero - 1].conectado;
    }

    public boolean estaListo(int numero) {
        return jugadores[numero - 1].listo;
    }

    public void setJugador(int numero, boolean conectado, boolean listo) {
        jugadores[numero - 1].conectado = conectado;
        jugadores[numero - 1].listo = listo;
    }

    public void setCuerpo(int numero, float x, float y, Direccion direccion, boolean movimiento, ObjetoEnMano objeto) {
        DatosJugador jugador = jugadores[numero - 1];
        jugador.x = x;
        jugador.y = y;
        jugador.direccion = direccion;
        jugador.enMovimiento = movimiento;
        jugador.objeto = objeto;
    }

    public DatosJugador getJugador(int numero) {
        return jugadores[numero - 1];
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

    private static class Lector {
        private final String[] campos;
        private int indice;

        private Lector(String[] campos) {
            this.campos = campos;
        }

        private String texto() {
            if (indice >= campos.length) {
                throw new IllegalArgumentException("Faltan campos en el estado");
            }
            return campos[indice++];
        }

        private int entero() {
            return Integer.parseInt(texto());
        }

        private long largo() {
            return Long.parseLong(texto());
        }

        private float decimal() {
            return Float.parseFloat(texto());
        }

        private boolean bandera() {
            String valor = texto();
            if ("1".equals(valor)) {
                return true;
            }
            if ("0".equals(valor)) {
                return false;
            }
            throw new IllegalArgumentException("Bandera inválida");
        }

        private boolean termino() {
            return indice == campos.length;
        }
    }
}
