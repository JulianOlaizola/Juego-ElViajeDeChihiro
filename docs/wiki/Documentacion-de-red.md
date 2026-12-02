# Documentación de red

## Idea general

- Todo viaja por **UDP** (`DatagramSocket` / `DatagramPacket`). No usamos TCP.
- El **servidor** (puerto fijo 7777) maneja la partida. Los **clientes** mandan lo que hace el jugador y dibujan lo que reciben.
- Los mensajes son **texto** con `:` como separador. Se leen con `.trim()` y `split(":")`.
- Cada lado tiene un **hilo** (`HiloUdp`, un `Thread` con `run()`) que solo hace `receive()` y deja el paquete en una cola. El juego saca los paquetes de la cola en su propio bucle, así nunca se congela.
- El cliente usa un puerto automático (`new DatagramSocket(0)`).

## Clases

| Clase | Qué hace |
|---|---|
| `Protocolo` | Puerto, nombres de mensajes y tiempos |
| `Paquete` | Texto, IP y puerto de quien lo mandó |
| `HiloUdp` | Socket + hilo receptor + `enviar()` |
| `EstadoJuego` | Todo lo que el cliente dibuja; `aTexto()` lo escribe y `desdeTexto()` lo lee |
| `Aviso` | Mensaje corto con sonido ("pausó la partida", "Pedido completo") |
| `ClienteRed` | Conectarse, mandar teclas, recibir estado, detectar caídas |
| `ServidorJuego` | Recibir mensajes, manejar sala/juego/pausa/fin y mandar el estado |
| `JugadorConectado` | IP, puerto, "listo" y teclas de cada jugador |

## Mensajes

| Quién | Mensaje | Para qué |
|---|---|---|
| Cliente → Servidor | `CONECTAR` | Pedir lugar (se repite cada 1 s, hasta 15 veces) |
| Cliente → Servidor | `MOVER:x:y` | Dirección (-1, 0, 1). Se manda 30 veces por segundo y sirve de "sigo acá" |
| Cliente → Servidor | `INTERACTUAR` | Apretó E |
| Cliente → Servidor | `LISTO` | Alterna "listo" (sala) o voto (fin de nivel) |
| Cliente → Servidor | `PAUSA` | Pausar o reanudar |
| Cliente → Servidor | `SALIR` | Se va |
| Servidor → Cliente | `OK:n` | Conectado como jugador n |
| Servidor → Cliente | `LLENO` | Ya hay dos jugadores |
| Servidor → Cliente | `ESTADO:...` | Estado completo, 20 veces por segundo |
| Servidor → Cliente | `AVISO:efecto:texto` | Mensaje en pantalla y sonido |

## Flujo

1. El cliente manda `CONECTAR` al broadcast (`255.255.255.255`) o a la IP escrita.
2. El servidor responde `OK:n` desde su IP: el cliente la guarda y desde ahí le habla directo.
3. En la sala, cada jugador manda `LISTO`. Cuando los dos están listos el servidor crea la `Partida` y la fase pasa a `JUGANDO`.
4. Durante el juego el servidor aplica `MOVER` e `INTERACTUAR`, simula con Box2D y manda `ESTADO`.
5. Al terminar el nivel la fase es `TERMINADA`: los dos votan con `LISTO` para repetir o pasar de nivel.

## Fallos

- **Servidor apagado:** el cliente reintenta 15 segundos y vuelve al menú con un aviso.
- **Puerto ocupado:** el servidor lo avisa y se cierra.
- **Cliente sin mensajes durante 5 s:** el servidor lo da de baja; si había partida, vuelve a la sala.
- **Servidor sin mensajes durante 5 s:** el cliente muestra "Se cortó la conexión".
- **Mensaje inválido:** se ignora (`NumberFormatException` / `IndexOutOfBoundsException`).

## Qué no hacemos (y por qué)

UDP no asegura la entrega. No usamos ACK ni números de secuencia porque el estado se reenvía 20 veces por segundo: si un paquete se pierde, el siguiente lo corrige.
