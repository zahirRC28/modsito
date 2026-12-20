package com.brocreeper;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.maxhenkel.voicechat.api.opus.OpusDecoder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.vosk.Model;
import org.vosk.Recognizer;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/** Un decoder Opus + un reconocedor Vosk por jugador. */
final class PlayerSession {
    private final UUID uuid;
    private final String name;
    private final MinecraftServer server;
    private final OpusDecoder decoder;
    private final Recognizer recognizer;
    private final Set<String> triggers = new HashSet<>();
    private final Object lock = new Object();
    private final ThreadPoolExecutor exec;
    private boolean closed;
    private long lastTrigger;

    PlayerSession(ServerPlayer player, OpusDecoder decoder, Model model) throws IOException {
        this.uuid = player.getUUID();
        this.name = player.getGameProfile().getName();
        this.server = player.getServer();
        this.decoder = decoder;

        triggers.addAll(Config.getTriggerWords());
        // Gramatica restringida: solo las palabras clave + "[unk]" para todo lo demas.
        // Es mucho mas rapida y precisa que el reconocimiento libre.
        JsonArray grammar = new JsonArray();
        triggers.forEach(grammar::add);
        grammar.add("[unk]");
        this.recognizer = new Recognizer(model, 16000f, grammar.toString());

        this.exec = new ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(200),
                r -> {
                    Thread t = new Thread(r, "BroCreeper-STT-" + name);
                    t.setDaemon(true);
                    return t;
                },
                new ThreadPoolExecutor.DiscardPolicy()); // si vamos atrasados, descartamos audio
    }

    /** Llamado desde el hilo de voicechat con un paquete Opus (20 ms de audio). */
    void onAudio(byte[] opus) {
        short[] pcm48 = decoder.decode(opus); // 48 kHz mono, 960 muestras
        short[] pcm16 = downsample(pcm48);
        exec.execute(() -> process(pcm16));
    }

    /** El jugador solto el push-to-talk / dejo de hablar. */
    void onEnd() {
        decoder.resetState();
        exec.execute(this::flush);
    }

    private static short[] downsample(short[] in) {
        short[] out = new short[in.length / 3];
        for (int i = 0; i < out.length; i++) {
            int j = i * 3;
            out[i] = (short) ((in[j] + in[j + 1] + in[j + 2]) / 3);
        }
        return out;
    }

    private void process(short[] pcm) {
        synchronized (lock) {
            if (closed) return;
            String text;
            if (recognizer.acceptWaveForm(pcm, pcm.length)) {
                text = extract(recognizer.getResult(), "text");
            } else {
                text = extract(recognizer.getPartialResult(), "partial");
            }
            check(text);
        }
    }

    private void flush() {
        synchronized (lock) {
            if (closed) return;
            check(extract(recognizer.getFinalResult(), "text"));
            recognizer.reset();
        }
    }

    private void check(String text) {
        if (text.isEmpty()) return;
        if (Config.DEBUG.get()) BroCreeperMod.LOGGER.info("[BroCreeper] {} -> '{}'", name, text);
        for (String tok : text.split("\\s+")) {
            if (triggers.contains(tok)) {
                recognizer.reset(); // evita que la misma palabra se cuente dos veces
                trigger();
                return;
            }
        }
    }

    private void trigger() {
        if (!Config.isEnabled()) return;
        long now = System.currentTimeMillis();
        if (now - lastTrigger < Config.COOLDOWN_MS.get()) return;
        lastTrigger = now;
        int count = Config.CREEPERS_PER_TRIGGER.get();
        // Hay que volver al hilo principal del servidor para tocar el mundo.
        server.execute(() -> {
            ServerPlayer p = server.getPlayerList().getPlayer(uuid);
            if (p != null) CreeperSpawner.spawnAround(p, count);
        });
    }

    private static String extract(String json, String key) {
        try {
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            return o.has(key) ? o.get(key).getAsString().trim().toLowerCase() : "";
        } catch (Exception e) {
            return "";
        }
    }

    void close() {
        exec.shutdownNow();
        synchronized (lock) {
            if (closed) return;
            closed = true;
            recognizer.close();
        }
        decoder.close();
    }
}
