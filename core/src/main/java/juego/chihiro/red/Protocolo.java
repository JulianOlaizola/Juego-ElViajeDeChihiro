package juego.chihiro.red;

public final class Protocolo {

    public static final int PUERTO_SERVIDOR = 7777;
    public static final int TAMANIO_BUFFER = 1024;
    public static final String SEPARADOR = ":";
    public static final String BROADCAST = "255.255.255.255";

    public static final String CONECTAR = "CONECTAR";
    public static final String OK = "OK";
    public static final String LLENO = "LLENO";
    public static final String MOVER = "MOVER";
    public static final String INTERACTUAR = "INTERACTUAR";
    public static final String LISTO = "LISTO";
    public static final String PAUSA = "PAUSA";
    public static final String SALIR = "SALIR";
    public static final String ESTADO = "ESTADO";
    public static final String AVISO = "AVISO";

    public static final long INTERVALO_ENVIO_MILIS = 33;
    public static final long INTERVALO_REINTENTO_MILIS = 1000;
    public static final int INTENTOS_CONEXION = 15;
    public static final long TIEMPO_ESPERA_MILIS = 5000;
    public static final int TICKS_ENTRE_ESTADOS = 3;

    private Protocolo() {
    }
}
