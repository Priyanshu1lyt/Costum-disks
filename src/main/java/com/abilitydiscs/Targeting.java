package com.abilitydiscs;

import net.minecraft.entity.Entity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

/** Server-side look-direction targeting. The client sends nothing but the use packet. */
public final class Targeting {
    public record Hit(ServerPlayerEntity player, Vec3d point) {}

    private Targeting() {}

    public static Vec3d pos(Entity e) { return new Vec3d(e.getX(), e.getY(), e.getZ()); }

    public static Hit raycast(ServerPlayerEntity p, double range) {
        ServerWorld w = (ServerWorld) p.getEntityWorld();
        Vec3d eye = p.getEyePos();
        Vec3d dir = p.getRotationVec(1.0F);
        Vec3d end = eye.add(dir.multiply(range));

        BlockHitResult bhr = w.raycast(new RaycastContext(eye, end,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p));
        boolean blockHit = bhr.getType() != HitResult.Type.MISS;
        Vec3d clipEnd = blockHit ? bhr.getPos() : end;

        Box box = p.getBoundingBox().stretch(dir.multiply(range)).expand(1.0);
        EntityHitResult ehr = ProjectileUtil.raycast(p, eye, clipEnd, box,
                e -> e instanceof ServerPlayerEntity sp && sp != p && !sp.isSpectator() && sp.isAlive(),
                clipEnd.squaredDistanceTo(eye));

        if (ehr != null && ehr.getEntity() instanceof ServerPlayerEntity target) {
            return new Hit(target, ehr.getPos());
        }
        return new Hit(null, blockHit ? bhr.getPos() : null);
    }
}
