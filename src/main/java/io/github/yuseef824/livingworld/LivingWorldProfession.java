package io.github.yuseef824.livingworld;

import net.minecraft.item.Item;
import net.minecraft.item.Items;

public enum LivingWorldProfession {
    FARMER("Farmer", Items.WHEAT_SEEDS, 32, Items.WATER_BUCKET, 1, Items.OAK_PLANKS, 32),
    BUILDER("Builder", Items.OAK_PLANKS, 64, Items.COBBLESTONE, 64, Items.GLASS, 32),
    ENGINEER("Engineer", Items.COBBLESTONE, 64, Items.IRON_INGOT, 24, Items.GLASS, 32),
    MINER("Miner", Items.IRON_PICKAXE, 1, Items.TORCH, 32, Items.COOKED_BEEF, 16),
    ADVENTURER("Adventurer", Items.IRON_SWORD, 1, Items.IRON_PICKAXE, 1, Items.COOKED_BEEF, 32),
    TRADER("Trader", Items.EMERALD, 16, Items.BREAD, 16, Items.BARREL, 8);

    private final String displayName;
    private final Item firstItem;
    private final int firstCount;
    private final Item secondItem;
    private final int secondCount;
    private final Item thirdItem;
    private final int thirdCount;

    LivingWorldProfession(String displayName, Item firstItem, int firstCount,
                          Item secondItem, int secondCount, Item thirdItem, int thirdCount) {
        this.displayName = displayName;
        this.firstItem = firstItem;
        this.firstCount = firstCount;
        this.secondItem = secondItem;
        this.secondCount = secondCount;
        this.thirdItem = thirdItem;
        this.thirdCount = thirdCount;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Item getFirstItem() { return firstItem; }
    public int getFirstCount() { return firstCount; }
    public Item getSecondItem() { return secondItem; }
    public int getSecondCount() { return secondCount; }
    public Item getThirdItem() { return thirdItem; }
    public int getThirdCount() { return thirdCount; }

    public static LivingWorldProfession random(net.minecraft.util.math.random.Random random) {
        LivingWorldProfession[] values = values();
        return values[random.nextInt(values.length)];
    }
}
