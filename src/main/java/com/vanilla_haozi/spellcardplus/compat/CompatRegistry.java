package com.vanilla_haozi.spellcardplus.compat;

import java.util.Objects;

import com.vanilla_haozi.spellcardplus.SpellCardPlus;
import com.vanilla_haozi.spellcardplus.client.SpellCardClientEvents;
import com.vanilla_haozi.spellcardplus.client.SpellCardKeyBindings;
import com.vanilla_haozi.spellcardplus.client.SpellCardKeyHandler;
import com.vanilla_haozi.spellcardplus.compat.skillcasting.SkillcastingSpellBackend;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

public final class CompatRegistry {
    private static SpellCardBackend backend;

    private CompatRegistry() {
    }

    public static void registerClient(IEventBus modBus) {
        CompatManager.SpellApi api = CompatManager.spellApi();
        backend = switch (api) {
            case LEGACY -> createLegacyBackend();
            case SKILLCASTING -> new SkillcastingSpellBackend();
            case NONE -> null;
        };
        if (backend == null) {
            SpellCardPlus.LOGGER.warn("No compatible Iron's Spells client API found. Spell cards are disabled.");
            return;
        }

        SpellCardPlus.LOGGER.info("Using the {} Iron's Spells client API for spell cards", api);
        modBus.addListener(SpellCardClientEvents::registerOverlays);
        modBus.addListener(SpellCardClientEvents::registerReloadListeners);
        modBus.addListener(SpellCardKeyBindings::registerKeyMappings);
        NeoForge.EVENT_BUS.addListener(SpellCardKeyHandler::onKey);
        NeoForge.EVENT_BUS.addListener(SpellCardKeyHandler::onMouseButton);
        NeoForge.EVENT_BUS.addListener(SpellCardKeyHandler::onLogout);
    }

    private static SpellCardBackend createLegacyBackend() {
        // The legacy adapter is compiled against ISS 3.x in its own source set.
        try {
            return Class.forName("com.vanilla_haozi.spellcardplus.compat.legacy.LegacySpellBackend")
                    .asSubclass(SpellCardBackend.class).getConstructor().newInstance();
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Could not initialize Iron's Spells 3.x compatibility", exception);
        }
    }

    public static void invalidateSkillcastingDeck(Object manager) {
        if (backend instanceof SkillcastingSpellBackend skillcasting) {
            skillcasting.invalidate(manager);
        }
    }

    public static SpellCardBackend backend() {
        return Objects.requireNonNull(backend, "Spell card client compatibility is not registered");
    }
}
