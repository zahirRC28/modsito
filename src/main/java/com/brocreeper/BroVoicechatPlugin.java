package com.brocreeper;

import de.maxhenkel.voicechat.api.ForgeVoicechatPlugin;
import de.maxhenkel.voicechat.api.VoicechatApi;
import de.maxhenkel.voicechat.api.VoicechatConnection;
import de.maxhenkel.voicechat.api.VoicechatPlugin;
import de.maxhenkel.voicechat.api.events.EventRegistration;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.PlayerDisconnectedEvent;
import de.maxhenkel.voicechat.api.events.VoicechatServerStoppedEvent;
import net.minecraft.server.level.ServerPlayer;
import org.vosk.Model;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Plugin de Simple Voice Chat. Voicechat lo detecta por la anotacion. */
@ForgeVoicechatPlugin
public class BroVoicechatPlugin implements VoicechatPlugin {
    private static final Map<UUID, PlayerSession> sessions = new ConcurrentHashMap<>();

    /** Cierra todas las sesiones; se recrean solas al siguiente audio (con las palabras nuevas). */
    public static void resetSessions() {
        sessions.values().forEach(PlayerSession::close);
        sessions.clear();
    }

    @Override
    public String getPluginId() {
        return BroCreeperMod.MOD_ID;
    }

    @Override
    public void initialize(VoicechatApi api) {
        SpeechEngine.preloadAsync();
    }

    @Override
    public void registerEvents(EventRegistration reg) {
        reg.registerEvent(MicrophonePacketEvent.class, this::onMic);
        reg.registerEvent(PlayerDisconnectedEvent.class, e -> {
            PlayerSession s = sessions.remove(e.getPlayerUuid());
            if (s != null) s.close();
        });
        reg.registerEvent(VoicechatServerStoppedEvent.class, e -> {
            sessions.values().forEach(PlayerSession::close);
            sessions.clear();
            SpeechEngine.shutdown();
        });
    }

    private void onMic(MicrophonePacketEvent event) {
        if (!Config.isEnabled()) return; // mod apagado: ni decodificamos el audio
        Model model = SpeechEngine.getModel();
        if (model == null) return; // aun cargando, o no hay modelo

        VoicechatConnection con = event.getSenderConnection();
        if (con == null) return;
        if (!(con.getPlayer().getPlayer() instanceof ServerPlayer player)) return;

        if (!Config.isPlayerEnabled(player.getUUID())) return; // jugador excluido

        PlayerSession session = sessions.get(player.getUUID());
        if (session == null) {
            try {
                session = new PlayerSession(player, event.getVoicechat().createDecoder(), model);
            } catch (Exception ex) {
                BroCreeperMod.LOGGER.error("[BroCreeper] No pude crear sesion para {}", player.getName().getString(), ex);
                return;
            }
            sessions.put(player.getUUID(), session);
        }

        try {
            byte[] opus = event.getPacket().getOpusEncodedData();
            if (opus == null || opus.length == 0) {
                session.onEnd();
            } else {
                session.onAudio(opus);
            }
        } catch (Exception ex) {
            // Puede pasar justo al reiniciar sesiones con un comando; se recrea sola.
            sessions.remove(player.getUUID(), session);
        }
    }
}
