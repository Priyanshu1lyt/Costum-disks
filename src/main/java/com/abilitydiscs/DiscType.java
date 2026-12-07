package com.abilitydiscs;

import net.minecraft.text.Text;

public enum DiscType {
    // cooldown 0 everywhere: the Netherite Throwing Disc has no player cooldown
    THUNDER("thunder_disc", 0xFFE14A, 0, false),
    EFFECT("effect_disc", 0xB45CFF, 0, false),
    CAGE("cage_disc", 0xA05CFF, 0, false),
    HEALING("healing_disc", 0xFFD34A, 0, false),
    WIND("wind_disc", 0xBFE9FF, 0, false);

    public final String id;
    public final int color;
    public final int defaultCooldownSeconds;
    /** Legacy: true would fire the ability when the owner catches the returning disc. All discs now fire on hit. */
    public final boolean triggersOnCatch;

    DiscType(String id, int color, int defaultCooldownSeconds, boolean triggersOnCatch) {
        this.id = id;
        this.color = color;
        this.defaultCooldownSeconds = defaultCooldownSeconds;
        this.triggersOnCatch = triggersOnCatch;
    }

    /** Cage, Effect and Healing only fire when the disc actually hits another player (the victim gets the ability). */
    public boolean requiresPlayerHit() {
        return this == CAGE || this == EFFECT || this == HEALING;
    }

    public String itemKey() { return "item." + AbilityDiscsMod.MOD_ID + "." + id; }
    public String abilityKey() { return "abilitydiscs.ability." + id; }
    public String descKey() { return "abilitydiscs.desc." + id; }
    public Text displayName() { return Text.translatable(itemKey()); }

    public int cooldownSeconds(DiscConfig c) {
        return switch (this) {
            case THUNDER -> c.thunderCooldownSeconds;
            case EFFECT -> c.effectCooldownSeconds;
            case CAGE -> c.cageCooldownSeconds;
            case HEALING -> c.healingCooldownSeconds;
            case WIND -> c.windCooldownSeconds;
        };
    }

    /** Accepts "thunder" or "thunder_disc". Returns null if unknown. */
    public static DiscType parse(String s) {
        String n = s.toLowerCase();
        for (DiscType t : values()) {
            if (t.id.equals(n) || t.id.equals(n + "_disc")) return t;
        }
        return null;
    }
}
