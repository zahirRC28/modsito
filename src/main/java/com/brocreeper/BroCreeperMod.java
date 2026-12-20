package com.brocreeper;

import com.mojang.logging.LogUtils;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.slf4j.Logger;

@Mod(BroCreeperMod.MOD_ID)
public class BroCreeperMod {
    public static final String MOD_ID = "brocreeper";
    public static final Logger LOGGER = LogUtils.getLogger();

    public BroCreeperMod(ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> BroCommand.register(e.getDispatcher()));
    }
}
