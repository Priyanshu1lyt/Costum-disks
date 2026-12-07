package com.abilitydiscs.client;

import com.abilitydiscs.DiscType;

import java.util.ArrayList;
import java.util.List;

/** Cooldown values last received from the server (falls back to defaults until the first sync). */
public final class ClientState {
    public static List<Integer> cooldowns = defaults();

    private ClientState() {}

    public static List<Integer> defaults() {
        List<Integer> l = new ArrayList<>();
        for (DiscType t : DiscType.values()) l.add(t.defaultCooldownSeconds);
        return l;
    }

    public static int cooldown(DiscType t) {
        return t.ordinal() < cooldowns.size() ? cooldowns.get(t.ordinal()) : t.defaultCooldownSeconds;
    }
}
