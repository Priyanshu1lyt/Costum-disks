package com.abilitydiscs;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.List;

/**
 * All ability logic. Runs only on the logical server.
 * impact(): called when a thrown disc hits something. Every ability is applied to the VICTIM (the player that was
 * hit), never to the thrower. Cage / Effect / Healing need a player hit; Thunder / Wind also fire on a block hit.
 * caught(): legacy hook, no ability fires on catch any more.
 * Each method returns true if the ability fired.
 */
public final class Abilities {
    private Abilities() {}

    public static boolean impact(DiscType t, ServerPlayerEntity p, ServerWorld w, MinecraftServer s,
                                 ServerPlayerEntity hitPlayer, Vec3d point) {
        return switch (t) {
            case THUNDER -> thunder(p, w, s, hitPlayer, point);
            case EFFECT -> hitPlayer != null && hitPlayer != p && effect(p, hitPlayer);
            case CAGE -> cage(p, s, hitPlayer);
            case HEALING -> hitPlayer != null && hitPlayer != p && healing(p, hitPlayer);
            case WIND -> wind(p, w, s, point);
        };
    }

    public static boolean caught(DiscType t, ServerPlayerEntity p, ServerWorld w) {
        return false;
    }

    private static void fail(ServerPlayerEntity p, String msg) {
        p.sendMessage(Text.literal(msg).formatted(Formatting.RED), true);
    }

    private static void ok(ServerPlayerEntity p, String msg, Formatting f) {
        p.sendMessage(Text.literal(msg).formatted(f), true);
    }

    private static boolean blocked(ServerPlayerEntity p, ServerWorld w, BlockPos pos) {
        return DiscConfig.INSTANCE.respectProtectedRegions && !p.canModifyAt(w, pos);
    }

    private static void sound(ServerWorld w, double x, double y, double z, net.minecraft.sound.SoundEvent e, float vol, float pitch) {
        w.playSound(null, x, y, z, e, SoundCategory.PLAYERS, vol, pitch);
    }

    private static void particles(ServerWorld w, ParticleEffect type, double x, double y, double z, int n, double dx, double dy, double dz, double speed) {
        w.spawnParticles(type, x, y, z, n, dx, dy, dz, speed);
    }

    // ---- 1. THUNDER (on impact) --------------------------------------------------------------------
    private static boolean thunder(ServerPlayerEntity p, ServerWorld w, MinecraftServer s, ServerPlayerEntity tp, Vec3d point) {
        Vec3d center = tp != null ? Targeting.pos(tp) : point;
        ServerWorld tw = tp != null ? (ServerWorld) tp.getEntityWorld() : w;
        if (blocked(p, tw, BlockPos.ofFloored(center))) { fail(p, "That area is protected."); return false; }

        ThunderManager.start(p, tp, center, tw, s.getTicks());
        sound(tw, center.x, center.y, center.z, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 2.0f, 0.9f);
        particles(tw, ParticleTypes.ELECTRIC_SPARK, center.x, center.y + 1.0, center.z, 40, 0.5, 0.8, 0.5, 0.3);
        ok(p, "Thunder Storm!", Formatting.YELLOW);
        return true;
    }

    // ---- 2. EFFECT (on player hit, applied to the victim) ------------------------------------------
    private static boolean effect(ServerPlayerEntity owner, ServerPlayerEntity t) {
        if (!DiscConfig.INSTANCE.affectOtherPlayers) return false;
        ServerWorld tw = (ServerWorld) t.getEntityWorld();
        int ticks = DiscConfig.INSTANCE.effectDurationSeconds * 20;
        // all three are applied in the same tick
        apply(t, StatusEffects.SPEED, ticks, 1);
        apply(t, StatusEffects.JUMP_BOOST, ticks, 1);
        apply(t, StatusEffects.INVISIBILITY, ticks, 0);
        sound(tw, t.getX(), t.getY(), t.getZ(), SoundEvents.ENTITY_EVOKER_CAST_SPELL, 1.0f, 1.1f);
        particles(tw, ParticleTypes.WITCH, t.getX(), t.getY() + 1.0, t.getZ(), 30, 0.5, 0.8, 0.5, 0.05);
        particles(tw, ParticleTypes.END_ROD, t.getX(), t.getY() + 1.0, t.getZ(), 20, 0.4, 0.8, 0.4, 0.08);
        ok(owner, "Ultimate Effects on " + t.getName().getString() + " (" + DiscConfig.INSTANCE.effectDurationSeconds + "s)", Formatting.LIGHT_PURPLE);
        t.sendMessage(Text.literal("Ultimate Effects! (" + DiscConfig.INSTANCE.effectDurationSeconds + "s)").formatted(Formatting.LIGHT_PURPLE), true);
        return true;
    }

    /** Remove first so a stronger leftover effect can't hide the new one, then add: refresh == replace. */
    private static void apply(ServerPlayerEntity p, RegistryEntry<StatusEffect> e, int ticks, int amp) {
        p.removeStatusEffect(e);
        p.addStatusEffect(new StatusEffectInstance(e, ticks, amp, false, true, true));
    }

    // ---- 3. CAGE (on player hit) -------------------------------------------------------------------
    private static boolean cage(ServerPlayerEntity p, MinecraftServer s, ServerPlayerEntity tp) {
        DiscConfig c = DiscConfig.INSTANCE;
        if (tp == null || !c.affectOtherPlayers) return false;

        ServerWorld tw = (ServerWorld) tp.getEntityWorld();
        String err = CageManager.create(p, tp, tw, s);
        if (err != null) { fail(p, err); return false; }

        sound(tw, tp.getX(), tp.getY(), tp.getZ(), SoundEvents.BLOCK_BEACON_ACTIVATE, 1.0f, 0.7f);
        sound(tw, tp.getX(), tp.getY(), tp.getZ(), SoundEvents.BLOCK_ANVIL_LAND, 0.8f, 0.6f);
        particles(tw, ParticleTypes.REVERSE_PORTAL, tp.getX(), tp.getY() + 1.0, tp.getZ(), 60, 0.6, 1.0, 0.6, 0.1);
        ok(p, "Obsidian Prison on " + tp.getName().getString() + " (" + c.cageDurationSeconds + "s)", Formatting.DARK_PURPLE);
        tp.sendMessage(Text.literal("You have been imprisoned!").formatted(Formatting.DARK_PURPLE), true);
        return true;
    }

    // ---- 4. HEALING (on player hit, applied to the victim) -----------------------------------------
    private static boolean healing(ServerPlayerEntity owner, ServerPlayerEntity t) {
        if (!DiscConfig.INSTANCE.affectOtherPlayers) return false;
        ServerWorld tw = (ServerWorld) t.getEntityWorld();
        t.heal(DiscConfig.INSTANCE.healingAmount);
        t.removeStatusEffect(StatusEffects.REGENERATION);
        t.removeStatusEffect(StatusEffects.ABSORPTION);
        t.addStatusEffect(new StatusEffectInstance(StatusEffects.REGENERATION, 5 * 20, 1));
        t.addStatusEffect(new StatusEffectInstance(StatusEffects.ABSORPTION, 10 * 20, 0));
        sound(tw, t.getX(), t.getY(), t.getZ(), SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.0f, 1.4f);
        sound(tw, t.getX(), t.getY(), t.getZ(), SoundEvents.ENTITY_PLAYER_LEVELUP, 0.8f, 1.2f);
        particles(tw, ParticleTypes.TOTEM_OF_UNDYING, t.getX(), t.getY() + 1.0, t.getZ(), 40, 0.5, 0.9, 0.5, 0.3);
        particles(tw, ParticleTypes.HAPPY_VILLAGER, t.getX(), t.getY() + 1.0, t.getZ(), 20, 0.6, 0.9, 0.6, 0.0);
        ok(owner, "Divine Recovery on " + t.getName().getString(), Formatting.GOLD);
        t.sendMessage(Text.literal("Divine Recovery!").formatted(Formatting.GOLD), true);
        return true;
    }

    // ---- 5. WIND (on impact, centred on the disc) --------------------------------------------------
    private static boolean wind(ServerPlayerEntity p, ServerWorld w, MinecraftServer s, Vec3d point) {
        DiscConfig c = DiscConfig.INSTANCE;
        double range = c.windRange;
        final double cx = point.x, cy = point.y, cz = point.z;

        Box box = new Box(cx - range, cy - range, cz - range, cx + range, cy + range, cz + range);
        List<LivingEntity> list = w.getEntitiesByClass(LivingEntity.class, box, e ->
                e != p && e.isAlive() && !e.isSpectator()
                        && e.squaredDistanceTo(cx, cy, cz) <= range * range
                        && (!(e instanceof PlayerEntity) || c.affectOtherPlayers));

        for (LivingEntity e : list) {
            if (blocked(p, w, e.getBlockPos())) continue;
            double dx = e.getX() - cx, dz = e.getZ() - cz;
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len < 0.01) { dx = p.getRotationVec(1.0F).x; dz = p.getRotationVec(1.0F).z; len = Math.max(0.01, Math.sqrt(dx * dx + dz * dz)); }
            double falloff = 1.0 - 0.5 * (Math.sqrt(e.squaredDistanceTo(cx, cy, cz)) / range);
            e.setVelocity(dx / len * c.windStrength * falloff, c.windLift * (0.6 + 0.4 * falloff), dz / len * c.windStrength * falloff);
            e.addVelocity(0.0, 0.0, 0.0); // marks the velocity as changed so it syncs to clients
            if (e instanceof ServerPlayerEntity sp) sp.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(sp));
        }

        sound(w, cx, cy, cz, SoundEvents.ENTITY_PHANTOM_SWOOP, 1.6f, 0.6f);
        sound(w, cx, cy, cz, SoundEvents.ENTITY_ENDER_DRAGON_FLAP, 1.0f, 1.5f);
        particles(w, ParticleTypes.POOF, cx, cy + 0.5, cz, 25, 0.4, 0.4, 0.4, 0.15);

        // expanding shockwave ring over 8 ticks (capped packet count)
        int now = s.getTicks();
        final int steps = 8;
        for (int i = 0; i < steps; i++) {
            final double r = range * (i + 1) / steps;
            Scheduler.schedule(now + i, () -> {
                int points = Math.min(24, Math.max(8, (int) (r * 6)));
                for (int k = 0; k < points; k++) {
                    double a = (Math.PI * 2.0) * k / points;
                    w.spawnParticles(ParticleTypes.CLOUD, cx + Math.cos(a) * r, cy + 0.2, cz + Math.sin(a) * r, 1, 0, 0.05, 0, 0.02);
                }
            });
        }
        ok(p, "Wind Blast!", Formatting.AQUA);
        return true;
    }
}
