package com.vanilla_haozi.spellcardplus.client;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

public final class SpellCardClientEvents {
    private SpellCardClientEvents() {
    }

    public static void registerOverlays(RegisterGuiLayersEvent event) {
        if (!ModList.get().isLoaded("irons_spellbooks")) {
            return;
        }
        event.registerAbove(VanillaGuiLayers.HOTBAR,
                ResourceLocation.fromNamespaceAndPath("spellcardplus", "iron_spell_book_stack"),
                SpellCardStackOverlay.OVERLAY);
    }
}
