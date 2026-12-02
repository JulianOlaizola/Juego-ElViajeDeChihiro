# Hilos y sincronización

## Recepción de paquetes

`DatagramSocket.receive()` espera hasta recibir un paquete. Por eso no se ejecuta en el hilo de dibujo ni en el hilo de simulación.

Cada lado tiene un hilo receptor:

- `SesionCliente` del lado cliente.
- `ServidorUdp` del lado servidor.

Ese hilo recibe el paquete, convierte sus bytes a texto y lo agrega a una cola segura.

## Procesamiento

El hilo principal vacía la cola sin esperar:

    while ((paquete = cola.poll()) != null) {
        procesar(paquete);
    }

La cola del cliente se sincroniza porque el hilo receptor agrega paquetes mientras la pantalla los retira. En el servidor se utiliza `ConcurrentLinkedQueue`.

El hilo receptor no modifica jugadores, Box2D ni las reglas. Toda la simulación se mantiene en un único hilo.

## Cierre

Al salir se cambia la variable de actividad y se cierra el socket. El cierre interrumpe el `receive()` bloqueado y permite finalizar el hilo.
