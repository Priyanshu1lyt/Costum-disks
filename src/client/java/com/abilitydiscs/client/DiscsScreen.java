package com.abilitydiscs.client;

import com.abilitydiscs.DiscType;
import com.abilitydiscs.ModItems;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.Locale;

/** Read-only info menu: every disc with icon, ability, description and the server's throw damage. */
public class DiscsScreen extends Screen {
    private static final int ROW_H = 36;

    public DiscsScreen() { super(Text.translatable("abilitydiscs.gui.title")); }

    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.translatable("gui.done"), b -> close())
                .dimensions(width / 2 - 50, height - 26, 100, 20).build());
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta); // background + widgets

        int panelW = Math.min(width - 16, 320);
        int x0 = (width - panelW) / 2;
        int top = 30;
        DiscType[] types = DiscType.values();
        String dmg = String.format(Locale.ROOT, "%.1f", ClientState.damage);

        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 12, 0xFFFFFFFF);
        ctx.fill(x0 - 4, top - 4, x0 + panelW + 4, top + types.length * ROW_H + 2, 0xB0101018);

        for (int i = 0; i < types.length; i++) {
            DiscType t = types[i];
            int y = top + i * ROW_H;
            ctx.fill(x0, y, x0 + panelW, y + ROW_H - 3, 0x80303040);
            ctx.fill(x0, y, x0 + 2, y + ROW_H - 3, 0xFF000000 | t.color);

            ctx.drawItem(new ItemStack(ModItems.get(t)), x0 + 8, y + 9);

            Text name = Text.translatable(t.itemKey()).append(Text.literal("  -  "))
                    .append(Text.translatable(t.abilityKey()));
            ctx.drawTextWithShadow(textRenderer, name, x0 + 32, y + 3, 0xFF000000 | t.color);
            ctx.drawTextWithShadow(textRenderer, Text.translatable(t.descKey()), x0 + 32, y + 14, 0xFFBBBBBB);
            ctx.drawTextWithShadow(textRenderer,
                    Text.translatable("abilitydiscs.gui.damage", dmg), x0 + 32, y + 24, 0xFF55FFFF);
        }
    }
}
