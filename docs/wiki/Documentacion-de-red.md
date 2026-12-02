# Documentación de red

Esta documentación corresponde al diseño UDP simple que se encuentra en el código.

## Contenido

1. [Arquitectura cliente-servidor](Arquitectura-cliente-servidor.md)
2. [Protocolo UDP](Protocolo-UDP.md)
3. [Hilos y sincronización](Hilos-y-sincronizacion.md)
4. [Desconexiones y errores](Desconexiones-y-errores.md)
5. [Compilar y ejecutar](Compilar-y-ejecutar.md)

## Resumen

- Un servidor y dos clientes.
- Servidor en el puerto UDP 7777; clientes en puertos automáticos.
- IP ingresada por el usuario, sin broadcast.
- Mensajes String separados por punto y coma.
- Un hilo receptor y una cola por aplicación.
- El servidor es el único que actualiza la simulación.
- Sin tokens, ACK ni retransmisión de eventos.

## Valores

| Parámetro | Valor |
|---|---|
| Puerto predeterminado | 7777 |
| Jugadores | 2 |
| Actualizaciones del servidor | 60 por segundo |
| Estados enviados | 20 por segundo |
| Entradas del cliente | Cada 50 ms |
| Paquete máximo | 1024 bytes |
| Detección de desconexión | 5 segundos |
| Reserva de plaza | 15 segundos |
| Reintento de conexión | Cada 1 segundo |
