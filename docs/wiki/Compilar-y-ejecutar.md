# Compilar y ejecutar

## Requisitos

- JDK 17 o superior.
- Gradle Wrapper incluido en el repositorio.

## Compilar

Windows:

    gradlew.bat jars

Linux o macOS:

    ./gradlew jars

Los JAR se copian en la carpeta `entrega`.

## Servidor

En una computadora:

    java -jar ElViajeDeChihiro-Servidor.jar

Puerto predeterminado: 7777. Para usar otro:

    java -jar ElViajeDeChihiro-Servidor.jar 7778

La consola muestra las direcciones IPv4 disponibles.

## Clientes

En las otras dos computadoras:

    java -jar ElViajeDeChihiro-Cliente.jar

Seleccionar **Jugar en red** e ingresar la IP del servidor. Para un puerto alternativo, escribir `IP:puerto`.

Para probar en una computadora, iniciar el servidor y dos clientes, e ingresar `127.0.0.1` en ambos.

Permitir Java en redes privadas en el firewall.
