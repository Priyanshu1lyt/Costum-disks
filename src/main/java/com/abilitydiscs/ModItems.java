package com.abilitydiscs;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.LoreComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class ModItems {
    private static final Map<DiscType, Item> ITEMS = new EnumMap<>(DiscType.class);

    private ModItems() {}

    public static Item get(DiscType t) { return ITEMS.get(t); }

    public static void register() {
        for (DiscType t : DiscType.values()) {
            Identifier id = Identifier.of(AbilityDiscsMod.MOD_ID, t.id);
            RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, id);
            Item.Settings settings = new Item.Settings()
                    .registryKey(key)
                    .maxCount(1)
                    .rarity(Rarity.EPIC)
                    .component(DataComponentTypes.ENCHANTMENT_GLINT_OVERRIDE, true)
                    .component(DataComponentTypes.LORE, lore(t));
            ITEMS.put(t, Registry.register(Registries.ITEM, key, new DiscItem(settings, t)));
        }
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> ITEMS.values().forEach(entries::add));
    }

    private static LoreComponent lore(DiscType t) {
        return new LoreComponent(List.of(
                Text.translatable(t.abilityKey()).styled(s -> s.withColor(t.color).withItalic(false).withBold(true)),
                Text.translatable(t.descKey()).formatted(Formatting.GRAY).styled(s -> s.withItalic(false)),
                Text.translatable("abilitydiscs.lore.use").formatted(Formatting.DARK_GRAY).styled(s -> s.withItalic(false))
        ));
    }
}
