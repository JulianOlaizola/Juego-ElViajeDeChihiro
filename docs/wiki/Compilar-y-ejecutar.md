# Compilar, ejecutar y probar en 3 computadoras

## Requisitos

- JDK 17 o superior en la computadora que compila.
- Java 17 o superior en las computadoras que juegan (alcanza con el JRE).
- No hace falta instalar Gradle: el repositorio trae el *wrapper*.

## Generar los dos ejecutables

Desde la carpeta del proyecto:

```
gradlew.bat jars
```

En Linux o macOS: `./gradlew jars`

Queda todo en la carpeta `entrega/`:

```
entrega/
├── ElViajeDeChihiro-Cliente.jar
├── ElViajeDeChihiro-Servidor.jar
├── cliente.bat     cliente.sh
└── servidor.bat    servidor.sh
```

Los dos `.jar` incluyen las librerías y los recursos: se pueden copiar solos a otra computadora con un pendrive.

## Ejecutar

**Servidor** (puerto 7777):

```
java -jar ElViajeDeChihiro-Servidor.jar
```

Al arrancar muestra las IP de la computadora. Se cierra con Ctrl+C.

**Cliente**:

```
java -jar ElViajeDeChihiro-Cliente.jar
java -jar ElViajeDeChihiro-Cliente.jar 192.168.0.10
```

El argumento es opcional: solo completa de antemano la pantalla "Conectar por IP".

En Windows también se puede hacer doble clic en `servidor.bat` y `cliente.bat`.

## Durante el desarrollo

```
gradlew.bat servidor:run
gradlew.bat lwjgl3:run
```

## Prueba en 3 computadoras

| PC | Qué corre |
|---|---|
| PC 1 | `ElViajeDeChihiro-Servidor.jar` |
| PC 2 | `ElViajeDeChihiro-Cliente.jar` (jugador 1) |
| PC 3 | `ElViajeDeChihiro-Cliente.jar` (jugador 2) |

1. Conectar las tres a la **misma red** (mismo router o mismo switch).
2. PC 1: abrir el servidor. Si Windows pregunta por el firewall, **permitir en redes privadas**. Anotar la IP que muestra la consola.
3. PC 2 y PC 3: abrir el cliente → **Buscar partida en la red**. Se conecta solo al servidor. Si no lo encuentra en 15 segundos, usar **Conectar por IP** con la IP anotada.
4. En la sala de espera, los dos aprietan ENTER. Empieza la partida.
5. Verificar:
   - los dos ven los mismos personajes en el mismo lugar;
   - pasarse un objeto entre jugadores mirándose y apretando E;
   - pausar con P en una PC y que se pause en la otra;
   - cerrar el cliente de la PC 3: la PC 2 vuelve a la sala de espera;
   - dejar que se acabe el tiempo y votar la revancha en las dos PC;
   - escribir `salir` en el servidor: los dos clientes vuelven al menú con el aviso.
6. Revisar `servidor.log` en la PC 1.

## Problemas frecuentes

| Síntoma | Causa probable | Solución |
|---|---|---|
| `java` no se reconoce como comando | No está Java instalado o no está en el PATH | Instalar Temurin 17 o 21 y abrir una consola nueva |
| "El puerto 7777 ya está en uso" | Quedó otro servidor abierto | Cerrarlo y volver a abrir el servidor |
| La búsqueda no encuentra el servidor | Firewall, red pública o broadcast bloqueado | Usar "Conectar por IP" con la IP que muestra el servidor |
| "El servidor no respondió" con la IP correcta | Firewall en la PC del servidor | Permitir Java en redes privadas en el Firewall de Windows |
| El juego anda pero "salta" | WiFi con mucha interferencia | Probar con cable |
