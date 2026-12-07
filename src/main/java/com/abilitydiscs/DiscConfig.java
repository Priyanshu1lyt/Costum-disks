package com.abilitydiscs;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;

/** JSON config at config/abilitydiscs.json. Reload with /discs reload. */
public class DiscConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static DiscConfig INSTANCE = new DiscConfig();

    // cooldowns (seconds)
    public int thunderCooldownSeconds = 30;
    public int effectCooldownSeconds = 45;
    public int cageCooldownSeconds = 60;
    public int healingCooldownSeconds = 45;
    public int windCooldownSeconds = 35;

    // throwing (all discs are thrown boomerang-style)
    /** Blocks per tick while flying out (20 ticks = 1 second). */
    public double throwSpeed = 1.1;
    /** Total flight distance in blocks before the disc turns back. */
    public double throwRange = 28.0;
    /** How many times the disc bounces off blocks before returning. */
    public int maxRicochets = 3;
    /** Max speed of the returning disc (blocks per tick). */
    public double returnSpeed = 1.4;
    public double returnAcceleration = 0.12;
    /** Damage dealt to every living entity the disc passes through (0 = no damage). */
    public float throwDamage = 4.0f;

    // thunder
    public int thunderDurationSeconds = 4;
    public double thunderRadius = 7.0;
    public int thunderMaxStrikes = 12;

    // effect
    public int effectDurationSeconds = 20;

    // cage
    public int cageDurationSeconds = 10;
    /** Outer cube edge length (odd, 3-9). 5 = 3x3x3 interior. */
    public int cageSize = 5;

    // healing
    public float healingAmount = 8.0f;

    // wind
    public double windRange = 8.0;
    public double windStrength = 1.6;
    public double windLift = 0.9;

    // global
    public boolean affectOtherPlayers = true;
    /** Uses vanilla canModifyAt (spawn protection etc.). Third-party region mods are not queried. */
    public boolean respectProtectedRegions = true;

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("abilitydiscs.json");
    }

    public static void load() {
        Path p = path();
        try {
            if (Files.exists(p)) {
                try (Reader r = Files.newBufferedReader(p)) {
                    DiscConfig c = GSON.fromJson(r, DiscConfig.class);
                    if (c != null) INSTANCE = c;
                }
            }
            INSTANCE.sanitize();
            Files.writeString(p, GSON.toJson(INSTANCE));
        } catch (Exception e) {
            AbilityDiscsMod.LOGGER.error("Could not read {}; keeping previous/default values", p, e);
            INSTANCE.sanitize();
        }
    }

    private void sanitize() {
        thunderCooldownSeconds = clamp(thunderCooldownSeconds, 0, 86400);
        effectCooldownSeconds = clamp(effectCooldownSeconds, 0, 86400);
        cageCooldownSeconds = clamp(cageCooldownSeconds, 0, 86400);
        healingCooldownSeconds = clamp(healingCooldownSeconds, 0, 86400);
        windCooldownSeconds = clamp(windCooldownSeconds, 0, 86400);
        throwSpeed = Math.max(0.3, Math.min(3.0, throwSpeed));
        throwRange = Math.max(4.0, Math.min(96.0, throwRange));
        maxRicochets = clamp(maxRicochets, 0, 8);
        returnSpeed = Math.max(0.3, Math.min(3.0, returnSpeed));
        returnAcceleration = Math.max(0.01, Math.min(1.0, returnAcceleration));
        throwDamage = Math.max(0f, Math.min(40f, throwDamage));
        thunderDurationSeconds = clamp(thunderDurationSeconds, 1, 30);
        thunderRadius = Math.max(2.0, Math.min(24.0, thunderRadius));
        thunderMaxStrikes = clamp(thunderMaxStrikes, 1, 40);
        effectDurationSeconds = clamp(effectDurationSeconds, 1, 600);
        cageDurationSeconds = clamp(cageDurationSeconds, 1, 300);
        cageSize = clamp(cageSize, 3, 9);
        if (cageSize % 2 == 0) cageSize++;
        healingAmount = Math.max(0f, Math.min(40f, healingAmount));
        windRange = Math.max(2.0, Math.min(24.0, windRange));
        windStrength = Math.max(0.0, Math.min(6.0, windStrength));
        windLift = Math.max(0.0, Math.min(3.0, windLift));
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
}
