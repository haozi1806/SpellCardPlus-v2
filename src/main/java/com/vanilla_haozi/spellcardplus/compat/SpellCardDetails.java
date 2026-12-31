package com.vanilla_haozi.spellcardplus.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public record SpellCardDetails(Component name, List<Component> stats, int cooldownRow, int baseCooldown) {
    private static final String KEY = "gui.spellcardplus.spell_stack.";

    public static SpellCardDetails locked(Component name, Component message) {
        return new SpellCardDetails(name, List.of(message), -1, 0);
    }

    public static SpellCardDetails unlocked(Component name, int level, int maximumLevel, Component rarity,
            Component mana, int baseCooldown, int castTime, float spellPower, int recastCount,
            List<? extends Component> uniqueInfo) {
        List<Component> stats = new ArrayList<>(5 + uniqueInfo.size());
        stats.add(Component.translatable(KEY + "level_rarity", level, maximumLevel, rarity));
        stats.add(mana);
        int cooldownRow = stats.size();
        stats.add(Component.translatable(KEY + "cast_time", seconds(castTime)));
        stats.add(Component.translatable(KEY + "spell_power", String.format(Locale.ROOT, "%.2f", spellPower)));
        if (recastCount > 0) {
            stats.add(Component.translatable(KEY + "recast", recastCount));
        }
        stats.addAll(uniqueInfo);
        return new SpellCardDetails(name, List.copyOf(stats), cooldownRow, baseCooldown);
    }

    public static MutableComponent mana(int amount) {
        return Component.translatable(KEY + "mana", amount);
    }

    public static Component cooldown(int remaining, int total) {
        return Component.translatable(KEY + "cooldown", seconds(remaining), seconds(total));
    }

    private static String seconds(int ticks) {
        return String.format(Locale.ROOT, "%.2f", Math.max(0, ticks) / 20.0f);
    }
}
