package com.vanilla_haozi.spellcardplus.compat;

/** Reused by the HUD each frame for the selected spell. */
public final class SpellCardState {
    private boolean casting;
    private int remainingCooldown;
    private int totalCooldown;
    private float cooldownPercent;

    public void set(boolean casting, int remainingCooldown, int totalCooldown, float cooldownPercent) {
        this.casting = casting;
        this.remainingCooldown = remainingCooldown;
        this.totalCooldown = totalCooldown;
        this.cooldownPercent = cooldownPercent;
    }

    public boolean casting() {
        return casting;
    }

    public int remainingCooldown() {
        return remainingCooldown;
    }

    public int totalCooldown() {
        return totalCooldown;
    }

    public float cooldownPercent() {
        return cooldownPercent;
    }
}
