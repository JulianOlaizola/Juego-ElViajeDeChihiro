# Protocolo UDP

## Formato

Los mensajes son cadenas UTF-8 con campos separados por punto y coma:

    TIPO;campo1;campo2;campo3

El primer campo identifica el mensaje.

## Mensajes

| Tipo | Sentido | Datos |
|---|---|---|
| `CONECTAR` | Cliente → servidor | Nombre |
| `OK` | Servidor → cliente | Número asignado |
| `RECHAZO` | Servidor → cliente | Motivo |
| `ENTRADA` | Cliente → servidor | Eje X, eje Y, contador de interacción, contador de pausa, listo |
| `ESTADO` | Servidor → cliente | Número de actualización y estado completo |
| `EVENTO` | Servidor → cliente | Tipo y datos |
| `DESCONECTAR` | Ambos sentidos | Motivo opcional |

## Ejemplos

    CONECTAR;Jugador
    OK;1
    ENTRADA;1.0;0.0;4;1;0
    EVENTO;AVISO;Llegó un espíritu;NINGUNO
    DESCONECTAR

## Estado

El mensaje `ESTADO` contiene fase, nivel, tiempo, puntaje, pedidos, caldera, ambos jugadores y las tinas. También contiene un número de actualización. El cliente descarta un estado si su número no es más nuevo que el último aplicado.

## UDP y sus limitaciones

UDP puede perder paquetes y entregarlos fuera de orden.

- Los estados se envían varias veces por segundo; un estado posterior reemplaza al anterior.
- Los contadores acumulados de interacción y pausa hacen que una entrada posterior pueda recuperar un contador cuyo paquete se perdió.
- Los avisos se envían una sola vez. No tienen confirmación ni reenvío, por lo que un aviso puede perderse.
- La sesión se reconoce por la dirección IP y el puerto de origen del socket. No hay token de usuario.
