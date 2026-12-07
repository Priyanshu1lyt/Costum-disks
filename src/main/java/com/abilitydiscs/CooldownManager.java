package com.abilitydiscs;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/** Server-authoritative cooldowns, keyed by player UUID, measured in server ticks. Server thread only. */
public final class CooldownManager {
    private static final Map<UUID, long[]> EXPIRY = new HashMap<>();

    private CooldownManager() {}

    public static int remaining(UUID id, DiscType t, int now) {
        long[] a = EXPIRY.get(id);
        if (a == null) return 0;
        return (int) Math.max(0, a[t.ordinal()] - now);
    }

    public static void start(UUID id, DiscType t, int now, int ticks) {
        if (ticks <= 0) return;
        EXPIRY.computeIfAbsent(id, k -> new long[DiscType.values().length])[t.ordinal()] = (long) now + ticks;
    }

    /** t == null resets every disc. */
    public static void reset(UUID id, DiscType t) {
        long[] a = EXPIRY.get(id);
        if (a == null) return;
        if (t == null) EXPIRY.remove(id); else a[t.ordinal()] = 0;
    }

    public static void onDisconnect(UUID id, int now) {
        long[] a = EXPIRY.get(id);
        if (a == null) return;
        for (long v : a) if (v > now) return; // keep active cooldowns so rejoining is not an exploit
        EXPIRY.remove(id);
    }

    /** Drops fully expired entries so the map cannot grow forever. */
    public static void prune(int now) {
        Iterator<long[]> it = EXPIRY.values().iterator();
        outer:
        while (it.hasNext()) {
            for (long v : it.next()) if (v > now) continue outer;
            it.remove();
        }
    }

    public static void clear() { EXPIRY.clear(); }
}
