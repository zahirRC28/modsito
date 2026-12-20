package com.brocreeper;

import net.neoforged.fml.loading.FMLPaths;
import org.vosk.LibVosk;
import org.vosk.LogLevel;
import org.vosk.Model;

import java.nio.file.Files;
import java.nio.file.Path;

/** Carga el modelo Vosk una sola vez, en segundo plano. */
public final class SpeechEngine {
    private static volatile Model model;
    private static volatile boolean started;

    private SpeechEngine() {}

    public static Model getModel() {
        return model; // null mientras carga o si fallo
    }

    public static synchronized void preloadAsync() {
        if (started) return;
        started = true;
        Thread t = new Thread(SpeechEngine::load, "BroCreeper-ModelLoader");
        t.setDaemon(true);
        t.start();
    }

    private static void load() {
        Path dir = FMLPaths.GAMEDIR.get().resolve(Config.MODEL_PATH.get());
        if (!Files.isDirectory(dir)) {
            BroCreeperMod.LOGGER.error("[BroCreeper] No encuentro el modelo Vosk en {}. "
                    + "Descargalo de https://alphacephei.com/vosk/models y descomprimelo ahi.", dir);
            return;
        }
        Thread cur = Thread.currentThread();
        ClassLoader prev = cur.getContextClassLoader();
        try {
            // JNA busca la libreria nativa de Vosk con el context classloader;
            // al estar Vosk dentro de un jar-in-jar hay que apuntarlo al loader de Vosk.
            cur.setContextClassLoader(Model.class.getClassLoader());
            LibVosk.setLogLevel(LogLevel.WARNINGS);
            model = new Model(dir.toString());
            BroCreeperMod.LOGGER.info("[BroCreeper] Modelo Vosk cargado desde {}", dir);
        } catch (Throwable e) {
            BroCreeperMod.LOGGER.error("[BroCreeper] Error cargando Vosk", e);
        } finally {
            cur.setContextClassLoader(prev);
        }
    }

    public static synchronized void shutdown() {
        Model m = model;
        model = null;
        started = false;
        if (m != null) m.close();
    }
}
