package com.vanilla_haozi.spellcardplus.client;

import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

public final class SpellCardKeyBindings {
    public static final String CATEGORY = "key.categories.spellcardplus";

    public static final KeyMapping TOGGLE_HUD = new KeyMapping("key.spellcardplus.toggle", -1, CATEGORY);
    public static final KeyMapping PREVIOUS_SPELL = new KeyMapping("key.spellcardplus.previous", -1, CATEGORY);
    public static final KeyMapping NEXT_SPELL = new KeyMapping("key.spellcardplus.next", -1, CATEGORY);

    private SpellCardKeyBindings() {
    }

    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(TOGGLE_HUD);
        event.register(PREVIOUS_SPELL);
        event.register(NEXT_SPELL);
    }
}
