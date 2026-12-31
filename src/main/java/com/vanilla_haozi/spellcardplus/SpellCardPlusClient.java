package com.vanilla_haozi.spellcardplus;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = SpellCardPlus.MODID, dist = Dist.CLIENT)
public class SpellCardPlusClient {
    public SpellCardPlusClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (modContainer, modListScreen) -> new ConfigurationScreen(modContainer, modListScreen));
    }
}
