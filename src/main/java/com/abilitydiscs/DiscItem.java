package com.abilitydiscs;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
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
     * Right-click throws the disc. Called only when no block consumed the click first, so chests/doors/etc.
     * keep working. The item leaves the hand in the same server call that starts the cooldown, so rapid
     * clicking or packet spam cannot throw it twice.
     */
    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient()) return ActionResult.SUCCESS;
        if (!(user instanceof ServerPlayerEntity sp) || !(world instanceof ServerWorld sw)) return ActionResult.PASS;

        MinecraftServer server = sw.getServer();
        int now = server.getTicks();

        int remaining = CooldownManager.remaining(sp.getUuid(), type, now);
        if (remaining > 0) {
            sp.sendMessage(Text.literal(String.format("%s on cooldown: %.1fs", type.displayName().getString(), remaining / 20.0))
                    .formatted(Formatting.RED), true);
            return ActionResult.FAIL;
        }

        ItemStack held = sp.getStackInHand(hand);
        int ticks = type.cooldownSeconds(DiscConfig.INSTANCE) * 20;
        CooldownManager.start(sp.getUuid(), type, now, ticks);
        if (ticks > 0) sp.getItemCooldownManager().set(held, ticks); // vanilla overlay (set before the stack is emptied)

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
