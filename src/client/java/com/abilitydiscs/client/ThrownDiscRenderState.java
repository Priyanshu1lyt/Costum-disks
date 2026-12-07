package com.abilitydiscs.client;

import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.item.ItemRenderState;

public class ThrownDiscRenderState extends EntityRenderState {
    public final ItemRenderState item = new ItemRenderState();
    public float spin;
}
