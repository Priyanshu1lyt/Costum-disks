package com.abilitydiscs;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class ModEntities {
    public static EntityType<ThrownDiscEntity> THROWN_DISC;

    private ModEntities() {}

    public static void register() {
        Identifier id = Identifier.of(AbilityDiscsMod.MOD_ID, "thrown_disc");
        RegistryKey<EntityType<?>> key = RegistryKey.of(RegistryKeys.ENTITY_TYPE, id);
        THROWN_DISC = Registry.register(Registries.ENTITY_TYPE, key,
                EntityType.Builder.<ThrownDiscEntity>create(ThrownDiscEntity::new, SpawnGroup.MISC)
                        .dimensions(0.6f, 0.2f)
                        .maxTrackingRange(16)
                        .trackingTickInterval(1)
                        .build(key));
    }
}
