package com.abilitydiscs.client;

import com.abilitydiscs.ModItems;
import com.abilitydiscs.ThrownDiscEntity;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.RotationAxis;

/** Draws the thrown disc lying flat and spinning, like a frisbee. */
public class ThrownDiscRenderer extends EntityRenderer<ThrownDiscEntity, ThrownDiscRenderState> {
    private final ItemModelManager itemModelManager;

    public ThrownDiscRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
        this.itemModelManager = ctx.getItemModelManager();
    }

    @Override
    public ThrownDiscRenderState createRenderState() { return new ThrownDiscRenderState(); }

    @Override
    public void updateRenderState(ThrownDiscEntity entity, ThrownDiscRenderState state, float tickProgress) {
        super.updateRenderState(entity, state, tickProgress);
        ItemStack stack = new ItemStack(ModItems.get(entity.getDiscType()));
        this.itemModelManager.updateForNonLivingEntity(state.item, stack, ItemDisplayContext.NONE, entity);
        state.spin = (entity.spinTicks + tickProgress) * 55.0f * entity.spinSign();
    }

    @Override
    public void render(ThrownDiscRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState camera) {
        matrices.push();
        matrices.translate(0.0, 0.1, 0.0);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(state.spin)); // spin around the vertical axis
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(90.0f));      // lay the sprite flat
        matrices.scale(0.75f, 0.75f, 0.75f);
        state.item.render(matrices, queue, state.light, OverlayTexture.DEFAULT_UV, state.outlineColor);
        matrices.pop();
        super.render(state, matrices, queue, camera);
    }
}
