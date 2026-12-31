package com.vanilla_haozi.spellcardplus.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mojang.blaze3d.vertex.PoseStack;

import io.redspace.ironsspellbooks.spells.AbstractSpell;
import io.redspace.ironsspellbooks.util.TooltipsUtils;
import io.redspace.skillcasting.cast.CastContext;
import io.redspace.skillcasting.cast.CasterRef;
import io.redspace.skillcasting.cast.SkillcastingManager;
import io.redspace.skillcasting.cooldown.CooldownInstance;
import io.redspace.skillcasting.recast.RecastConfig;
import io.redspace.skillcasting.registry.SkillcastingComponentTypes;
import io.redspace.skillcasting.selection.SkillSelectionManager.SelectionOption;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

final class SpellCardInfo {
    private static final String KEY = "gui.spellcardplus.spell_stack.";
    private static final long REFRESH_INTERVAL_MILLIS = 500L;

    private static SelectionOption cachedOption;
    private static long refreshedAt;
    private static Component title;
    private static final List<Component> stats = new ArrayList<>();
    private static int cooldownRow;
    private static int baseCooldown;
    private static Component cooldownText;
    private static int lastCooldownBucket = -1;
    private static int lastCooldownTotal = -1;

    private SpellCardInfo() {
    }

    static void render(GuiGraphics graphics, float x, float y, LocalPlayer player, SelectionOption option,
            int index, int count, CooldownInstance activeCooldown, long now) {
        if (!option.equals(cachedOption) || now - refreshedAt >= REFRESH_INTERVAL_MILLIS) {
            rebuild(player, option, index, count, now);
        }
        if (cooldownRow >= 0) {
            int total = activeCooldown == null ? baseCooldown : activeCooldown.totalTicks();
            int remaining = activeCooldown == null ? 0 : Math.max(0, activeCooldown.remainingTicks());
            int bucket = (remaining + 3) / 4;
            if (total != lastCooldownTotal || bucket != lastCooldownBucket) {
                cooldownText = total > 0 ? Component.translatable(KEY + "cooldown", seconds(remaining), seconds(total)) : null;
                lastCooldownTotal = total;
                lastCooldownBucket = bucket;
            }
        }

        Font font = Minecraft.getInstance().font;
        PoseStack pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate(x, y, 55.0f);
            pose.scale(0.72f, 0.72f, 1.0f);
            graphics.drawString(font, title, 0, 0, 0xFFF4F4F4, true);
            int lineY = 10;
            for (int i = 0; i < stats.size(); i++) {
                if (i == cooldownRow && cooldownText != null) {
                    graphics.drawString(font, cooldownText, 0, lineY, 0xFFC8C8C8, true);
                    lineY += 10;
                }
                graphics.drawString(font, stats.get(i), 0, lineY, 0xFFC8C8C8, true);
                lineY += 10;
            }
        } finally {
            pose.popPose();
        }
    }

    private static void rebuild(LocalPlayer player, SelectionOption option, int index, int count, long now) {
        cachedOption = option;
        refreshedAt = now;
        stats.clear();
        AbstractSpell spell = (AbstractSpell) option.getSkill();
        title = Component.empty().append(spell.getDisplayName(player)).append("  " + (index + 1) + "/" + count);
        if (spell.obfuscateStats(player)) {
            stats.add(spell.getLockedMessage());
            cooldownRow = -1;
            return;
        }

        CastContext context = SkillcastingManager.buildCastContext(
                CasterRef.entity(player), option.skillData().getHolder(), option.getLevel(), option.castSource());
        int level = context.getSkillLevel();
        int castTime = context.getOrDefault(SkillcastingComponentTypes.CAST_TIME, 0);
        baseCooldown = context.getOrDefault(SkillcastingComponentTypes.COOLDOWN_TICKS, 0);
        stats.add(Component.translatable(KEY + "level_rarity",
                level, spell.getMaxLevel(), spell.getRarity(level).getDisplayName()));
        stats.add(spell.getManaCost(context) == 0
                ? Component.translatable(KEY + "mana", 0)
                : TooltipsUtils.getManaCostComponent(context)
                        .orElseGet(() -> Component.translatable(KEY + "mana", 0)));
        cooldownRow = stats.size();
        stats.add(Component.translatable(KEY + "cast_time", seconds(castTime)));
        stats.add(Component.translatable(KEY + "spell_power",
                String.format(Locale.ROOT, "%.2f", spell.getSpellPower(context))));
        RecastConfig recast = context.getOrNull(SkillcastingComponentTypes.RECAST_CONFIG);
        if (recast != null && recast.totalCasts() > 1) {
            stats.add(Component.translatable(KEY + "recast", recast.totalCasts() - 1));
        }
        stats.addAll(spell.getUniqueInfo(context));
    }

    static void reset() {
        cachedOption = null;
        title = null;
        stats.clear();
        cooldownText = null;
        lastCooldownBucket = -1;
        lastCooldownTotal = -1;
    }

    private static String seconds(int ticks) {
        return String.format(Locale.ROOT, "%.2f", Math.max(0, ticks) / 20.0f);
    }
}
