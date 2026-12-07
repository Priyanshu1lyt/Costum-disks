package com.abilitydiscs;

import net.minecraft.text.Text;

public enum DiscType {
    THUNDER("thunder_disc", 0xFFE14A, false),
    EFFECT("effect_disc", 0xB45CFF, true),
    CAGE("cage_disc", 0xA05CFF, false),
    HEALING("healing_disc", 0xFFD34A, true),
    WIND("wind_disc", 0xBFE9FF, false);

    public final String id;
    public final int color;
    /** true: ability fires when the owner catches the returning disc; false: when the disc hits something. */
    public final boolean triggersOnCatch;

    DiscType(String id, int color, boolean triggersOnCatch) {
        this.id = id;
        this.color = color;
        this.triggersOnCatch = triggersOnCatch;
    }

    public String itemKey() { return "item." + AbilityDiscsMod.MOD_ID + "." + id; }
    public String abilityKey() { return "abilitydiscs.ability." + id; }
    public String descKey() { return "abilitydiscs.desc." + id; }
    public Text displayName() { return Text.translatable(itemKey()); }

    /** Accepts "thunder" or "thunder_disc". Returns null if unknown. */
    public static DiscType parse(String s) {
        String n = s.toLowerCase();
        for (DiscType t : values()) {
            if (t.id.equals(n) || t.id.equals(n + "_disc")) return t;
        }
        return null;
    }
}
