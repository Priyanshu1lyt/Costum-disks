package com.abilitydiscs;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Boomerang-style thrown disc: flies out in a straight line, pierces living entities, ricochets off blocks,
 * turns back after its range is used up (or the ricochets are spent) and flies back to the owner, who catches it
 * into the slot it was thrown from. All logic runs on the server; the client only renders it.
 *
 * Ability trigger: Thunder / Cage / Wind fire on the first impact (Cage needs a player hit); Effect / Healing
 * fire when the owner catches the disc.
 */
public class ThrownDiscEntity extends ProjectileEntity {
    private static final TrackedData<Integer> DISC_TYPE =
            DataTracker.registerData(ThrownDiscEntity.class, TrackedDataHandlerRegistry.INTEGER);

    /** Server-side list of discs in flight, used to hand items back on disconnect / shutdown. */
    private static final List<ThrownDiscEntity> LIVE = new ArrayList<>();

    private enum Phase { FLYING, RETURNING }

    private ItemStack discStack = ItemStack.EMPTY;
    private int homeSlot = -1;
    private boolean creativeCopy;
    private Phase phase = Phase.FLYING;
    private Vec3d dir = new Vec3d(0, 0, 1);
    private double speed;
    private double distanceLeft;
    private int ricochetsLeft;
    private boolean abilityFired;
    private int returnTicks;
    private boolean finished;
    private final Set<Integer> outboundHits = new HashSet<>();
    private final Set<Integer> returnHits = new HashSet<>();

    /** Client + server tick counter, drives the spin animation. */
    public int spinTicks;

    public ThrownDiscEntity(EntityType<? extends ThrownDiscEntity> type, World world) {
        super(type, world);
        this.setNoGravity(true);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        builder.add(DISC_TYPE, 0);
    }

    public DiscType getDiscType() {
        DiscType[] v = DiscType.values();
        int i = this.dataTracker.get(DISC_TYPE);
        return v[Math.max(0, Math.min(v.length - 1, i))];
    }

    public float spinSign() { return (this.getId() & 1) == 0 ? 1.0f : -1.0f; }

    @Override
    public boolean shouldSave() { return false; }

    // ---- setup -------------------------------------------------------------------------------------

    public void setup(ServerPlayerEntity owner, DiscType type, ItemStack stack, int homeSlot, boolean creative, Vec3d look) {
        DiscConfig c = DiscConfig.INSTANCE;
        this.dataTracker.set(DISC_TYPE, type.ordinal());
        this.discStack = stack;
        this.homeSlot = homeSlot;
        this.creativeCopy = creative;
        this.setOwner(owner);
        this.dir = look.normalize();
        this.speed = c.throwSpeed;
        this.distanceLeft = c.throwRange;
        this.ricochetsLeft = c.maxRicochets;
        Vec3d eye = owner.getEyePos();
        this.setPosition(eye.x + dir.x * 0.5, eye.y - 0.25 + dir.y * 0.5, eye.z + dir.z * 0.5);
        this.setVelocity(dir.multiply(speed));
        LIVE.add(this);
    }

    // ---- static helpers used by the mod entrypoint -------------------------------------------------

    /** Hands every disc in flight back to its owner (server shutdown). */
    public static void returnAll() {
        for (ThrownDiscEntity d : new ArrayList<>(LIVE)) d.emergencyReturn();
        LIVE.clear();
    }

    /** Hands this player's discs back right now (called before the player leaves). */
    public static void returnFor(ServerPlayerEntity p) {
        for (ThrownDiscEntity d : new ArrayList<>(LIVE)) {
            if (d.getOwner() == p) d.emergencyReturn();
        }
    }

    public static void prune() { LIVE.removeIf(Entity::isRemoved); }

    private void emergencyReturn() {
        if (finished) return;
        finished = true;
        if (!creativeCopy) {
            if (this.getOwner() instanceof ServerPlayerEntity p) giveBack(p);
            else if (this.getEntityWorld() instanceof ServerWorld w) dropItem(w);
        }
        LIVE.remove(this);
        this.discard();
    }

    // ---- tick --------------------------------------------------------------------------------------

    @Override
    public void tick() {
        super.tick();
        spinTicks++;
        if (this.getEntityWorld().isClient() || finished) return;

        ServerWorld w = (ServerWorld) this.getEntityWorld();
        MinecraftServer server = w.getServer();
        if (!(this.getOwner() instanceof ServerPlayerEntity owner) || owner.isRemoved() || !owner.isAlive()) {
            finished = true;
            if (!creativeCopy) dropItem(w);
            LIVE.remove(this);
            this.discard();
            return;
        }
        if (phase == Phase.FLYING) tickFlying(w, owner, server);
        else tickReturning(w, owner, server);
    }

    private Vec3d pos() { return new Vec3d(this.getX(), this.getY(), this.getZ()); }

    private void tickFlying(ServerWorld w, ServerPlayerEntity owner, MinecraftServer s) {
        Vec3d start = pos();
        double step = Math.min(speed, distanceLeft);
        Vec3d end = start.add(dir.multiply(step));

        BlockHitResult bhr = w.raycast(new RaycastContext(start, end,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, this));
        boolean blockHit = bhr.getType() != HitResult.Type.MISS;
        Vec3d clipEnd = blockHit ? bhr.getPos() : end;

        hitEntities(w, owner, s, start, clipEnd, outboundHits, true);
        trail(w);

        if (blockHit) {
            distanceLeft -= start.distanceTo(clipEnd);
            Direction side = bhr.getSide();
            Vec3d n = new Vec3d(side.getOffsetX(), side.getOffsetY(), side.getOffsetZ());
            this.setPosition(clipEnd.x + n.x * 0.08, clipEnd.y + n.y * 0.08, clipEnd.z + n.z * 0.08);
            w.spawnParticles(ParticleTypes.END_ROD, clipEnd.x, clipEnd.y, clipEnd.z, 8, 0.1, 0.1, 0.1, 0.12);
            play(w, clipEnd, SoundEvents.BLOCK_ANVIL_LAND, 0.35f, 1.9f);
            fireImpact(owner, w, s, null, clipEnd);
            if (ricochetsLeft > 0 && distanceLeft > 0.5) {
                ricochetsLeft--;
                dir = dir.subtract(n.multiply(2.0 * dir.dotProduct(n))).normalize();
                this.setVelocity(dir.multiply(speed));
            } else {
                startReturn(w, owner, s);
            }
            return;
        }

        this.setPosition(end.x, end.y, end.z);
        distanceLeft -= step;
        if (distanceLeft <= 0.01) startReturn(w, owner, s);
    }

    private void tickReturning(ServerWorld w, ServerPlayerEntity owner, MinecraftServer s) {
        DiscConfig c = DiscConfig.INSTANCE;
        returnTicks++;
        if (owner.getEntityWorld() != w || returnTicks > 240) { catchBy(w, owner); return; }

        Vec3d start = pos();
        Vec3d target = new Vec3d(owner.getX(), owner.getY() + owner.getHeight() * 0.6, owner.getZ());
        Vec3d to = target.subtract(start);
        double dist = to.length();
        speed = Math.min(c.returnSpeed, speed + c.returnAcceleration);
        if (dist <= Math.max(speed, 1.3)) { catchBy(w, owner); return; }

        dir = to.normalize();
        Vec3d end = start.add(dir.multiply(speed));
        hitEntities(w, owner, s, start, end, returnHits, false);
        trail(w);
        this.setPosition(end.x, end.y, end.z);
        this.setVelocity(dir.multiply(speed));
    }

    private void startReturn(ServerWorld w, ServerPlayerEntity owner, MinecraftServer s) {
        if (phase == Phase.RETURNING) return;
        // nothing was hit on the way out: Thunder / Wind still go off where the disc turns around
        DiscType t = getDiscType();
        if (!abilityFired && !t.triggersOnCatch && t != DiscType.CAGE) {
            fireImpact(owner, w, s, null, pos());
        }
        phase = Phase.RETURNING;
        speed = Math.max(0.3, speed * 0.3);
        returnTicks = 0;
        returnHits.clear();
        play(w, pos(), SoundEvents.ENTITY_ENDER_DRAGON_FLAP, 0.5f, 1.8f);
    }

    // ---- hits --------------------------------------------------------------------------------------

    private static boolean canHit(Entity e, ServerPlayerEntity owner, Set<Integer> hits) {
        if (!(e instanceof LivingEntity) || e == owner || !e.isAlive() || e.isSpectator()) return false;
        if (hits.contains(e.getId())) return false;
        return !(e instanceof PlayerEntity) || DiscConfig.INSTANCE.affectOtherPlayers;
    }

    private void hitEntities(ServerWorld w, ServerPlayerEntity owner, MinecraftServer s,
                             Vec3d from, Vec3d to, Set<Integer> hits, boolean outbound) {
        Box sweep = this.getBoundingBox().stretch(to.subtract(from)).expand(0.6);
        List<Entity> list = new ArrayList<>(w.getOtherEntities(this, sweep, e -> canHit(e, owner, hits)));
        if (list.isEmpty()) return;
        list.sort(Comparator.comparingDouble(e -> e.squaredDistanceTo(from.x, from.y, from.z)));

        for (Entity e : list) {
            Box bb = e.getBoundingBox().expand(0.35);
            Optional<Vec3d> hit = bb.raycast(from, to);
            if (hit.isEmpty() && !bb.contains(from)) continue;
            Vec3d hp = hit.orElse(from);
            hits.add(e.getId());
            onEntityHit(w, owner, s, e, hp, outbound);
        }
    }

    private void onEntityHit(ServerWorld w, ServerPlayerEntity owner, MinecraftServer s, Entity e, Vec3d hp, boolean outbound) {
        float dmg = DiscConfig.INSTANCE.throwDamage;
        if (dmg > 0f && e instanceof LivingEntity le) {
            le.damage(w, w.getDamageSources().thrown(this, owner), dmg);
        }
        play(w, hp, SoundEvents.BLOCK_ANVIL_LAND, 0.5f, 1.4f);
        w.spawnParticles(ParticleTypes.END_ROD, hp.x, hp.y, hp.z, 6, 0.15, 0.15, 0.15, 0.1);
        if (outbound) {
            fireImpact(owner, w, s, e instanceof ServerPlayerEntity sp ? sp : null, hp);
        }
    }

    private void fireImpact(ServerPlayerEntity owner, ServerWorld w, MinecraftServer s, ServerPlayerEntity hitPlayer, Vec3d point) {
        DiscType t = getDiscType();
        if (abilityFired || t.triggersOnCatch) return;
        if (t == DiscType.CAGE && hitPlayer == null) return;
        abilityFired = Abilities.impact(t, owner, w, s, hitPlayer, point);
    }

    // ---- catch / drop ------------------------------------------------------------------------------

    private void catchBy(ServerWorld w, ServerPlayerEntity owner) {
        if (finished) return;
        finished = true;
        DiscType t = getDiscType();
        if (!creativeCopy) giveBack(owner);

        if (!abilityFired) {
            if (t.triggersOnCatch) {
                abilityFired = Abilities.caught(t, owner, (ServerWorld) owner.getEntityWorld());
            } else if (t == DiscType.CAGE) {
                // the disc never hit a player: refund the cooldown
                CooldownManager.reset(owner.getUuid(), t);
                owner.getItemCooldownManager().set(discStack, 0);
                owner.sendMessage(Text.literal("Cage Disc missed - no cooldown.").formatted(Formatting.GRAY), true);
            }
        }
        play(w, pos(), SoundEvents.BLOCK_BEACON_POWER_SELECT, 0.5f, 2.0f);
        LIVE.remove(this);
        this.discard();
    }

    private void giveBack(ServerPlayerEntity p) {
        ItemStack st = discStack.copy();
        PlayerInventory inv = p.getInventory();
        if (homeSlot >= 0 && homeSlot < inv.size() && inv.getStack(homeSlot).isEmpty()) {
            inv.setStack(homeSlot, st);
        } else if (!inv.insertStack(st)) {
            p.dropItem(st, false);
        }
    }

    private void dropItem(ServerWorld w) {
        w.spawnEntity(new ItemEntity(w, this.getX(), this.getY(), this.getZ(), discStack.copy()));
    }

    // ---- fx ----------------------------------------------------------------------------------------

    private void trail(ServerWorld w) {
        ParticleEffect p = switch (getDiscType()) {
            case THUNDER -> ParticleTypes.ELECTRIC_SPARK;
            case EFFECT -> ParticleTypes.WITCH;
            case CAGE -> ParticleTypes.REVERSE_PORTAL;
            case HEALING -> ParticleTypes.HAPPY_VILLAGER;
            case WIND -> ParticleTypes.CLOUD;
        };
        w.spawnParticles(p, this.getX(), this.getY() + 0.05, this.getZ(), 1, 0.05, 0.05, 0.05, 0.01);
    }

    public static void play(ServerWorld w, Vec3d p, SoundEvent e, float vol, float pitch) {
        w.playSound(null, p.x, p.y, p.z, e, SoundCategory.PLAYERS, vol, pitch);
    }
}
