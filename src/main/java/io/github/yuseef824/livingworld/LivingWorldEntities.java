package io.github.yuseef824.livingworld;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class LivingWorldEntities {
    public static final Identifier BOT_ID = Identifier.of(LivingWorldMod.MOD_ID, "bot");
    public static final RegistryKey<EntityType<?>> BOT_KEY = RegistryKey.of(RegistryKeys.ENTITY_TYPE, BOT_ID);

    public static final EntityType<LivingWorldBotEntity> BOT = Registry.register(
            Registries.ENTITY_TYPE,
            BOT_ID,
            EntityType.Builder.create(LivingWorldBotEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.6F, 1.8F)
                    .maxTrackingRange(10)
                    .build(BOT_KEY)
    );

    private LivingWorldEntities() {
    }

    public static void initialize() {
        DefaultAttributeContainer.Builder attributes = MobEntity.createMobAttributes()
                .add(EntityAttributes.MOVEMENT_SPEED, 0.26)
                .add(EntityAttributes.ATTACK_DAMAGE, 4.0)
                .add(EntityAttributes.FOLLOW_RANGE, 32.0);
        FabricDefaultAttributeRegistry.register(BOT, attributes);
    }
}
