# Bro Creeper (NeoForge 1.21.1 + Simple Voice Chat)

Cada vez que alguien dice "bro" por el chat de voz, aparece un creeper cerca de esa persona.

## Como funciona
1. Un plugin del Simple Voice Chat recibe el audio de cada jugador (MicrophonePacketEvent).
2. Se decodifica el Opus a PCM y se baja de 48 kHz a 16 kHz.
3. Vosk (reconocimiento de voz offline, sin internet ni APIs) escucha con una gramatica
   restringida a las palabras clave.
4. Al detectar la palabra, se spawnea un creeper al lado del jugador.

Todo se procesa en el SERVIDOR. Los clientes solo necesitan Simple Voice Chat.

## Compilar
    gradle wrapper --gradle-version 8.10.2   (una vez, si no tienes el wrapper)
    ./gradlew build
El jar queda en build/libs/brocreeper-1.0.0.jar

## Instalar
1. En la carpeta mods del servidor: Simple Voice Chat (NeoForge 1.21.1) + brocreeper-1.0.0.jar
2. Descarga un modelo de https://alphacephei.com/vosk/models
   Recomendado: vosk-model-small-en-us-0.15 (~40 MB). "bro" es una palabra inglesa.
3. Descomprimelo en <servidor>/config/brocreeper/model
   (dentro deben estar directamente las carpetas am, conf, graph, ivector...)
4. Arranca el servidor. En el log veras "Modelo Vosk cargado".

## Config (config/brocreeper-common.toml)
- enabled: true/false (tambien se cambia con el comando, ver abajo)
- triggerWords: palabras separadas por coma, p.ej. "bro,bruh"
- cooldownMs: pausa entre creepers por jugador
- creepersPerTrigger: cuantos aparecen
- modelPath: ruta del modelo
- debug: true para ver en el log lo que escucha

## Si algo falla
- No pasa nada al hablar: pon debug=true y mira si aparecen lineas "-> 'bro'".
- Error de libvosk / UnsatisfiedLinkError: la libreria nativa no se pudo cargar desde el
  jar-in-jar. Alternativa: pon el jar de vosk (com.alphacephei:vosk:0.3.45) en la carpeta mods.

## Comandos (requieren OP, o la consola del servidor)
- `/brocreeper on` / `off` / `toggle` / `status`: activa o desactiva el mod entero.
- `/brocreeper player <jugador> on|off`: excluye (off) o vuelve a incluir (on) a un jugador.
- `/brocreeper word list`: muestra las palabras activas.
- `/brocreeper word set bro,bruh`: reemplaza la lista de palabras.
- `/brocreeper word add <palabra>` / `word remove <palabra>`.

Todo se guarda en el config, asi que se mantiene al reiniciar el servidor.
Las palabras tienen que existir en el vocabulario del modelo Vosk (en ingles con el modelo recomendado).
