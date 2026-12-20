package com.brocreeper;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * /brocreeper on|off|toggle|status
 * /brocreeper player <jugador> on|off
 * /brocreeper word list|set <a,b,c>|add <palabra>|remove <palabra>
 * Requiere ser OP (nivel 2). Desde la consola del servidor tambien funciona.
 */
public final class BroCommand {
    private static final Pattern VALID_WORD = Pattern.compile("[a-z']{1,30}");

    private BroCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("brocreeper")
                .requires(src -> src.hasPermission(2))
                .executes(BroCommand::status);

        root.then(Commands.literal("on").executes(c -> setGlobal(c, true)));
        root.then(Commands.literal("off").executes(c -> setGlobal(c, false)));
        root.then(Commands.literal("toggle").executes(c -> setGlobal(c, !Config.isEnabled())));
        root.then(Commands.literal("status").executes(BroCommand::status));

        root.then(Commands.literal("player")
                .then(Commands.argument("jugador", EntityArgument.player())
                        .then(Commands.literal("on").executes(c -> setPlayer(c, true)))
                        .then(Commands.literal("off").executes(c -> setPlayer(c, false)))));

        root.then(Commands.literal("word")
                .then(Commands.literal("list").executes(BroCommand::wordList))
                .then(Commands.literal("set")
                        .then(Commands.argument("palabras", StringArgumentType.greedyString())
                                .executes(BroCommand::wordSet)))
                .then(Commands.literal("add")
                        .then(Commands.argument("palabra", StringArgumentType.word())
                                .executes(BroCommand::wordAdd)))
                .then(Commands.literal("remove")
                        .then(Commands.argument("palabra", StringArgumentType.word())
                                .executes(BroCommand::wordRemove))));

        d.register(root);
    }

    // ---------------- global ----------------
    private static int setGlobal(CommandContext<CommandSourceStack> c, boolean value) {
        Config.setEnabled(value);
        ok(c, value ? "§aActivado. Cuidado con decir la palabra." : "§cDesactivado.");
        return 1;
    }

    private static int status(CommandContext<CommandSourceStack> c) {
        boolean on = Config.isEnabled();
        ok(c, "§eEstado: " + (on ? "§aACTIVADO" : "§cDESACTIVADO")
                + "§e | Palabras: §f" + String.join(", ", Config.getTriggerWords()));
        return on ? 1 : 0;
    }

    // ---------------- por jugador ----------------
    private static int setPlayer(CommandContext<CommandSourceStack> c, boolean value) throws CommandSyntaxException {
        ServerPlayer p = EntityArgument.getPlayer(c, "jugador");
        Config.setPlayerEnabled(p.getUUID(), value);
        ok(c, "§e" + p.getGameProfile().getName() + ": "
                + (value ? "§aafectado por el mod" : "§cexcluido del mod"));
        return 1;
    }

    // ---------------- palabras ----------------
    private static int wordList(CommandContext<CommandSourceStack> c) {
        ok(c, "§ePalabras: §f" + String.join(", ", Config.getTriggerWords()));
        return 1;
    }

    private static int wordSet(CommandContext<CommandSourceStack> c) {
        Set<String> words = new LinkedHashSet<>();
        for (String w : StringArgumentType.getString(c, "palabras").split("[,\\s]+")) {
            String t = w.trim().toLowerCase();
            if (t.isEmpty()) continue;
            if (!VALID_WORD.matcher(t).matches()) {
                fail(c, "Palabra no valida: '" + t + "' (solo letras, sin acentos ni numeros).");
                return 0;
            }
            words.add(t);
        }
        if (words.isEmpty()) {
            fail(c, "Tienes que poner al menos una palabra.");
            return 0;
        }
        applyWords(c, words);
        return 1;
    }

    private static int wordAdd(CommandContext<CommandSourceStack> c) {
        String w = StringArgumentType.getString(c, "palabra").toLowerCase();
        if (!VALID_WORD.matcher(w).matches()) {
            fail(c, "Palabra no valida: '" + w + "' (solo letras, sin acentos ni numeros).");
            return 0;
        }
        Set<String> words = new LinkedHashSet<>(Config.getTriggerWords());
        words.add(w);
        applyWords(c, words);
        return 1;
    }

    private static int wordRemove(CommandContext<CommandSourceStack> c) {
        String w = StringArgumentType.getString(c, "palabra").toLowerCase();
        Set<String> words = new LinkedHashSet<>(Config.getTriggerWords());
        if (!words.remove(w)) {
            fail(c, "'" + w + "' no esta en la lista.");
            return 0;
        }
        if (words.isEmpty()) {
            fail(c, "No puedes dejar la lista vacia. Usa /brocreeper off para apagarlo.");
            return 0;
        }
        applyWords(c, words);
        return 1;
    }

    private static void applyWords(CommandContext<CommandSourceStack> c, Set<String> words) {
        Config.setTriggerWords(words);
        BroVoicechatPlugin.resetSessions(); // para que los reconocedores usen las palabras nuevas
        ok(c, "§aPalabras actualizadas: §f" + String.join(", ", words)
                + "\n§7(Tienen que existir en el vocabulario del modelo Vosk; si no, se ignoran.)");
    }

    // ---------------- helpers ----------------
    private static void ok(CommandContext<CommandSourceStack> c, String msg) {
        c.getSource().sendSuccess(() -> Component.literal("§6[BroCreeper] " + msg), true);
    }

    private static void fail(CommandContext<CommandSourceStack> c, String msg) {
        c.getSource().sendFailure(Component.literal("[BroCreeper] " + msg));
    }
}
