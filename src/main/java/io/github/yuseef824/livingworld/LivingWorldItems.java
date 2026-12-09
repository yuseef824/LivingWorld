package io.github.yuseef824.livingworld;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class LivingWorldItems {
    public static final Identifier BOT_SPAWN_ITEM_ID = Identifier.of(LivingWorldMod.MOD_ID, "bot_spawn_item");
    public static final RegistryKey<Item> BOT_SPAWN_ITEM_KEY =
            RegistryKey.of(RegistryKeys.ITEM, BOT_SPAWN_ITEM_ID);

    public static final Item BOT_SPAWN_ITEM = Registry.register(
            Registries.ITEM,
            BOT_SPAWN_ITEM_ID,
            new LivingWorldSpawnItem(new Item.Settings()
                    .registryKey(BOT_SPAWN_ITEM_KEY)
                    .maxCount(16))
    );

    private LivingWorldItems() {
    }

    public static void initialize() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.SPAWN_EGGS)
                .register(entries -> entries.add(BOT_SPAWN_ITEM));
    }
}