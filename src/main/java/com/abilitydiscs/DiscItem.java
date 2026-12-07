package com.abilitydiscs;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class DiscItem extends Item {
    private final DiscType type;

    public DiscItem(Settings settings, DiscType type) {
        super(settings);
        this.type = type;
    }

    public DiscType type() { return type; }

    /**
     * Right-click throws the disc (no cooldown). Called only when no block consumed the click first, so
     * chests/doors/etc. keep working. In survival the item leaves the hand in the same server call, so it
     * cannot be thrown twice; it comes back when the owner catches it.
     */
    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient()) return ActionResult.SUCCESS;
        if (!(user instanceof ServerPlayerEntity sp) || !(world instanceof ServerWorld sw)) return ActionResult.PASS;

        ItemStack held = sp.getStackInHand(hand);
        boolean creative = sp.isCreative();
        ItemStack thrown = held.copyWithCount(1);
        int homeSlot = hand == Hand.MAIN_HAND ? sp.getInventory().getSelectedSlot() : 40;
        if (!creative) held.decrement(1);

        Vec3d look = sp.getRotationVec(1.0F);
        ThrownDiscEntity disc = new ThrownDiscEntity(ModEntities.THROWN_DISC, sw);
        disc.setup(sp, type, thrown, homeSlot, creative, look);
        sw.spawnEntity(disc);

        ThrownDiscEntity.play(sw, new Vec3d(sp.getX(), sp.getEyeY(), sp.getZ()), SoundEvents.ENTITY_PHANTOM_SWOOP, 0.6f, 1.8f);
        return ActionResult.SUCCESS;
    }
}
