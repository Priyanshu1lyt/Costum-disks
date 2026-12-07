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
    // The Netherite Throwing Disc has NO player cooldown (only durability), so every ability disc defaults to 0
    // to match it. Raise these in config/abilitydiscs.json if you want a cooldown.
    public int thunderCooldownSeconds = 0;
    public int effectCooldownSeconds = 0;
    public int cageCooldownSeconds = 0;
    public int healingCooldownSeconds = 0;
    public int windCooldownSeconds = 0;

    // throwing (all discs are thrown boomerang-style)
    // Defaults below are the Netherite Throwing Disc values read from the Throwing Discs mod (26.1) class files.
    /** Blocks per tick while flying out (20 ticks = 1 second). Netherite: 1.1 */
    public double throwSpeed = 1.1;
    /** Total flight distance in blocks before the disc turns back. Netherite tier range: 12 */
    public double throwRange = 12.0;
    /** How many times the disc bounces off blocks before returning. Netherite tier: 6 */
    public int maxRicochets = 6;
    /** Extra flight distance (blocks) granted by every ricochet. Netherite config: 4.0 */
    public double ricochetDistanceBonus = 4.0;
    /** Max speed of the returning disc (blocks per tick). Netherite config: 1.5 */
    public double returnSpeed = 1.5;
    /** Netherite config: 0.16 */
    public double returnAcceleration = 0.16;
    /** Damage dealt to every living entity the disc passes through (0 = no damage). Netherite tier: 8 */
    public float throwDamage = 8.0f;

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
        ricochetDistanceBonus = Math.max(0.0, Math.min(32.0, ricochetDistanceBonus));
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
