# Desconexiones y errores

## No se encuentra el servidor

El cliente envía `CONECTAR` cada segundo. Si no recibe respuesta dentro de 15 intentos, muestra un error y permite volver al menú. Comprobar la IP, el puerto, que el servidor esté iniciado y que el firewall permita Java.

## Se desconecta un jugador

1. El servidor deja de recibir entradas durante 5 segundos.
2. La sesión pasa a desconectada y el juego espera al jugador.
3. Su lugar queda reservado durante 15 segundos.
4. El cliente vuelve a intentar `CONECTAR` desde el mismo socket.
5. Si vuelve desde la misma IP y puerto, conserva su lugar y la partida queda en pausa.
6. Si no vuelve, el servidor libera su plaza y cancela la partida.

La reconexión depende de la misma dirección IP y puerto UDP. Si el cliente reinicia la aplicación o cambia el puerto, no puede recuperar la sesión reservada.

## Se desconecta el servidor

El cliente deja de recibir paquetes durante 5 segundos y reintenta la conexión durante 15 segundos. Si no obtiene respuesta, vuelve al menú.

## Sala llena

El servidor responde `RECHAZO;SALA_LLENA` cuando ya hay dos jugadores.

## Eventos

Los eventos se envían una sola vez. Al usar UDP no existe garantía de entrega, por lo que un aviso puede perderse aunque el estado de la partida siga llegando.
