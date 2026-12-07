package com.abilitydiscs;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/** Runs the 4-second storm. One task per caster; cancelled on disconnect or server stop. */
public final class ThunderManager {
    private static final int STRIKE_INTERVAL = 4;
    private static final double MIN_DIST_FROM_CASTER = 5.0;

    private static final class Task {
        UUID caster;
        UUID target; // nullable
        RegistryKey<World> dim;
        Vec3d fixed;
        int endTick;
        int strikes;
    }

    private static final List<Task> TASKS = new ArrayList<>();

    private ThunderManager() {}

    public static void start(ServerPlayerEntity caster, ServerPlayerEntity target, Vec3d center, ServerWorld world, int now) {
        cancel(caster.getUuid());
        Task t = new Task();
        t.caster = caster.getUuid();
        t.target = target == null ? null : target.getUuid();
        t.dim = world.getRegistryKey();
        t.fixed = center;
        t.endTick = now + DiscConfig.INSTANCE.thunderDurationSeconds * 20;
        TASKS.add(t);
    }

    public static void tick(MinecraftServer server) {
        if (TASKS.isEmpty()) return;
        DiscConfig c = DiscConfig.INSTANCE;
        int now = server.getTicks();
        Iterator<Task> it = TASKS.iterator();
        while (it.hasNext()) {
            Task t = it.next();
            ServerPlayerEntity caster = server.getPlayerManager().getPlayer(t.caster);
            if (caster == null || now >= t.endTick) { it.remove(); continue; }

            ServerWorld world;
            Vec3d center;
            if (t.target != null) {
                ServerPlayerEntity tp = server.getPlayerManager().getPlayer(t.target);
                if (tp == null || !tp.isAlive()) { it.remove(); continue; }
                world = (ServerWorld) tp.getEntityWorld();
                center = Targeting.pos(tp);
            } else {
                world = server.getWorld(t.dim);
                center = t.fixed;
                if (world == null) { it.remove(); continue; }
            }

            // electric aura every tick (cheap, single packet)
            world.spawnParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y + 1.0, center.z,
                    10, c.thunderRadius * 0.25, 1.2, c.thunderRadius * 0.25, 0.25);

            int elapsed = t.endTick - now;
            if (elapsed % STRIKE_INTERVAL == 0 && t.strikes < c.thunderMaxStrikes) {
                if (strike(world, caster, center, c)) t.strikes++;
            }
        }
    }

    private static boolean strike(ServerWorld world, ServerPlayerEntity caster, Vec3d center, DiscConfig c) {
        for (int attempt = 0; attempt < 6; attempt++) {
            double ang = world.getRandom().nextDouble() * Math.PI * 2.0;
            double dist = world.getRandom().nextDouble() * c.thunderRadius;
            double x = center.x + Math.cos(ang) * dist;
            double z = center.z + Math.sin(ang) * dist;

            // never strike near the user
            if (caster.getEntityWorld() == world) {
                double dx = x - caster.getX(), dz = z - caster.getZ();
                if (dx * dx + dz * dz < MIN_DIST_FROM_CASTER * MIN_DIST_FROM_CASTER) continue;
            }
            BlockPos top = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, BlockPos.ofFloored(x, 0, z));
            if (c.respectProtectedRegions && !caster.canModifyAt(world, top)) continue;

            LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(world, SpawnReason.TRIGGERED);
            if (bolt == null) return false;
            bolt.refreshPositionAfterTeleport(Vec3d.ofBottomCenter(top));
            bolt.setChanneler(caster);
            world.spawnEntity(bolt);
            return true;
        }
        return false;
    }

    public static void cancel(UUID caster) { TASKS.removeIf(t -> t.caster.equals(caster)); }

    public static void clear() { TASKS.clear(); }
}
