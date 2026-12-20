package com.brocreeper;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder B = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ENABLED = B
            .comment("Activa o desactiva el mod. Tambien se cambia con /brocreeper on|off.")
            .define("enabled", true);

    public static final ModConfigSpec.ConfigValue<String> TRIGGER_WORDS = B
            .comment("Palabras que disparan al creeper, separadas por comas (en minusculas).",
                     "Tienen que existir en el vocabulario del modelo Vosk que uses.")
            .define("triggerWords", "bro");

    public static final ModConfigSpec.ConfigValue<String> DISABLED_PLAYERS = B
            .comment("UUIDs de jugadores a los que NO les afecta el mod, separados por comas.",
                     "Se gestiona con /brocreeper player <jugador> on|off.")
            .define("disabledPlayers", "");

    public static final ModConfigSpec.IntValue COOLDOWN_MS = B
            .comment("Tiempo minimo entre creepers por jugador (ms). Evita dobles detecciones.")
            .defineInRange("cooldownMs", 1500, 0, 60000);

    public static final ModConfigSpec.IntValue CREEPERS_PER_TRIGGER = B
            .comment("Cuantos creepers aparecen cada vez que se dice la palabra.")
            .defineInRange("creepersPerTrigger", 1, 1, 10);

    public static final ModConfigSpec.ConfigValue<String> MODEL_PATH = B
            .comment("Carpeta del modelo Vosk (relativa a la carpeta del servidor/juego).")
            .define("modelPath", "config/brocreeper/model");

    public static final ModConfigSpec.BooleanValue DEBUG = B
            .comment("Loguea lo que el reconocedor va escuchando (solo para pruebas).")
            .define("debug", false);

    public static final ModConfigSpec SPEC = B.build();

    public static boolean isEnabled() {
        try {
            return ENABLED.get();
        } catch (IllegalStateException e) {
            return true; // config aun no cargado
        }
    }

    /** Cambia el estado y lo guarda en el archivo de config para que sobreviva al reinicio. */
    public static void setEnabled(boolean value) {
        ENABLED.set(value);
        save();
    }

    // ---------- palabras ----------
    public static Set<String> getTriggerWords() {
        Set<String> out = new LinkedHashSet<>();
        for (String w : TRIGGER_WORDS.get().split(",")) {
            String t = w.trim().toLowerCase();
            if (!t.isEmpty()) out.add(t);
        }
        return out;
    }

    public static void setTriggerWords(Collection<String> words) {
        TRIGGER_WORDS.set(String.join(",", words));
        save();
    }

    // ---------- jugadores ----------
    public static boolean isPlayerEnabled(UUID id) {
        try {
            return !disabledSet().contains(id.toString());
        } catch (IllegalStateException e) {
            return true;
        }
    }

    public static void setPlayerEnabled(UUID id, boolean enabled) {
        Set<String> set = disabledSet();
        if (enabled) set.remove(id.toString());
        else set.add(id.toString());
        DISABLED_PLAYERS.set(String.join(",", set));
        save();
    }

    private static Set<String> disabledSet() {
        Set<String> out = new LinkedHashSet<>();
        for (String w : DISABLED_PLAYERS.get().split(",")) {
            String t = w.trim();
            if (!t.isEmpty()) out.add(t);
        }
        return out;
    }

    private static void save() {
        try {
            SPEC.save();
        } catch (Exception e) {
            BroCreeperMod.LOGGER.warn("[BroCreeper] No pude guardar el config", e);
        }
    }
}
