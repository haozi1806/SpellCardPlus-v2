package com.vanilla_haozi.spellcardplus;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.vanilla_haozi.spellcardplus.compat.CompatRegistry;
import com.vanilla_haozi.spellcardplus.config.SpellCardPlusConfig;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(SpellCardPlus.MODID)
public class SpellCardPlus {
    public static final String MODID = "spellcardplus";
    public static final Logger LOGGER = LogUtils.getLogger();

    public SpellCardPlus(IEventBus modEventBus, ModContainer modContainer) {
        SpellCardPlusConfig.register(modContainer);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            CompatRegistry.registerClient(modEventBus);
        }
    }
}
