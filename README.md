# El viaje de Chihiro: Caos en la Casa de Baños

Videojuego cooperativo en red para dos jugadores, desarrollado con Java y LibGDX como trabajo final de Laboratorio y Programación.

## Cómo se juega

Dos jugadores atienden a los espíritus de la casa de baños: preparan agua caliente, reúnen ingredientes, cumplen pedidos y limpian las tinas. El servidor controla las reglas y la simulación; los clientes muestran el mundo y envían los controles.

## Red: implementación simple

Hay tres aplicaciones: un servidor y dos clientes. La comunicación es UDP con las clases estándar de Java.

- El servidor escucha en el puerto 7777.
- Cada cliente abre un puerto UDP automático.
- El cliente se conecta escribiendo la IP del servidor. No hay broadcast ni búsqueda automática.
- Los mensajes son texto UTF-8 separado por punto y coma.
- Cada aplicación tiene un hilo receptor. El hilo solamente recibe paquetes y los coloca en una cola; el hilo principal procesa la cola.
- El servidor calcula movimiento, colisiones, pedidos, tinas, caldera, tiempo y puntaje.
- El cliente envía los ejes de movimiento y contadores de acciones cada 50 ms.
- El servidor envía el estado de la partida 20 veces por segundo.
- La conexión se identifica por la IP y el puerto de origen del cliente. No se utilizan tokens, ACK ni secuencias de entrada.
- Si el servidor deja de recibir paquetes durante 5 segundos, considera desconectado al jugador y reserva su lugar durante 15 segundos. Para volver, el cliente debe reconectarse desde el mismo socket.

UDP no garantiza la entrega de paquetes. El estado se actualiza continuamente, pero los eventos son mensajes de una sola transmisión: un aviso aislado puede perderse.

## Clases principales de red

| Clase | Responsabilidad |
|---|---|
| `SesionCliente` | Socket del cliente, hilo receptor, conexión y entradas |
| `DireccionServidor` | Interpreta la IP y el puerto ingresados |
| `EstadoConexion` | Estados de conexión del cliente |
| `ServidorUdp` | Socket del servidor, hilo receptor y cola |
| `GestorSesiones` | Administra las dos plazas de jugador |
| `SesionJugador` | Guarda dirección, controles y actividad de un jugador |
| `EstadoPartida` | Modelo compartido que serializa el estado del juego |

La simulación no pertenece a la red: está en `servidor/.../logica` y `servidor/.../fisica`. La pantalla y el HUD leen `EstadoPartida`.

## Mensajes UDP

| Mensaje | Dirección | Contenido |
|---|---|---|
| `CONECTAR` | Cliente → servidor | Nombre del jugador |
| `OK` | Servidor → cliente | Número de jugador |
| `RECHAZO` | Servidor → cliente | Motivo |
| `ENTRADA` | Cliente → servidor | Ejes, contador de interacciones, pausas y listo |
| `ESTADO` | Servidor → clientes | Estado completo de la partida |
| `EVENTO` | Servidor → clientes | Tipo y datos de un aviso |
| `DESCONECTAR` | Ambos sentidos | Motivo opcional |

Ejemplo:

    CONECTAR;Jugador
    OK;1
    ENTRADA;1.0;0.0;4;1;0
    DESCONECTAR

## Controles

- Movimiento: W, A, S, D o flechas.
- Interactuar: E o SHIFT derecho.
- Pausa: P o ESC.
- Confirmar, listo y votar: ENTER.
- Audio: M para silenciar; + y - para volumen.
- Depuración: F1.

## Compilar

Requisitos: JDK 17 o superior. El proyecto incluye Gradle Wrapper.

Windows:

    gradlew.bat jars

Linux o macOS:

    ./gradlew jars

Los ejecutables se copian en `entrega/`.

## Ejecutar

En una computadora, iniciar el servidor:

    java -jar ElViajeDeChihiro-Servidor.jar

Para usar otro puerto:

    java -jar ElViajeDeChihiro-Servidor.jar 7778

En las otras dos computadoras, iniciar el cliente:

    java -jar ElViajeDeChihiro-Cliente.jar

En el menú, elegir **Jugar en red** e ingresar la IP que muestra el servidor. Si se usa un puerto alternativo, escribir `IP:puerto`.

Para probar en una sola computadora, usar `127.0.0.1` en los dos clientes. El firewall debe permitir Java en redes privadas.

## Tecnologías

- Java 17
- LibGDX
- Box2D en el servidor
- DatagramSocket y DatagramPacket de Java
- Gradle Wrapper
- Tiled Map Editor

## Documentación

La carpeta `docs/wiki` explica la arquitectura, el protocolo, los hilos, el manejo de desconexiones y los pasos para ejecutar el juego.
