# Arquitectura cliente-servidor

## Responsabilidades

| Parte | Responsabilidad |
|---|---|
| Cliente | Captura los controles, envía entradas y dibuja el estado recibido |
| Servidor | Recibe entradas, ejecuta las reglas, actualiza Box2D y envía el estado |
| Modelo compartido | `EstadoPartida` representa el estado que el servidor envía y el cliente dibuja |

## Flujo de movimiento

1. El jugador presiona una tecla.
2. `SesionCliente` manda `ENTRADA` con los ejes y contadores.
3. El hilo receptor de `ServidorUdp` recibe el texto y lo deja en una cola.
4. `ServidorJuego` procesa el paquete en el hilo principal.
5. `Partida` actualiza los jugadores y el mundo Box2D.
6. Cada tres ticks se crea un `EstadoPartida` y se envía a los clientes.
7. El cliente lee el estado más nuevo e interpola la posición al dibujar.

## Archivos centrales

- `core/.../red/SesionCliente.java`: socket, hilo receptor, reintentos y entradas.
- `core/.../red/DireccionServidor.java`: interpretación de IP y puerto.
- `core/.../mundo/EstadoPartida.java`: estado serializable.
- `servidor/.../ServidorUdp.java`: socket, hilo receptor y cola.
- `servidor/.../sesiones/GestorSesiones.java`: las dos plazas.
- `servidor/.../sesiones/SesionJugador.java`: datos de cada jugador.
- `servidor/.../ServidorJuego.java`: protocolo, fases y actualización de la partida.

## Fases

    SALA -> JUGANDO <-> PAUSA
                 |
                 v
             TERMINADA

Si alguien se desconecta durante una partida, el servidor pasa a `ESPERANDO_JUGADOR`. Si vuelve a tiempo desde la misma dirección IP y puerto, la partida queda en pausa.
