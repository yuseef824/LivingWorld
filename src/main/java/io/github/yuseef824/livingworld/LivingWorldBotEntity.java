package io.github.yuseef824.livingworld;

import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class LivingWorldBotEntity extends PathAwareEntity {
    private final LivingWorldProfession profession;
    private final SimpleInventory supplies = new SimpleInventory(9);
    private int actionCooldown = 0;
    private boolean farmBuilt = false;
    private BlockPos farmCenter = null;

    public LivingWorldBotEntity(EntityType<? extends LivingWorldBotEntity> entityType, World world) {
        super(entityType, world);
        this.profession = LivingWorldProfession.random(world.random);
        this.supplies.setStack(0, new ItemStack(profession.getFirstItem(), profession.getFirstCount()));
        this.supplies.setStack(1, new ItemStack(profession.getSecondItem(), profession.getSecondCount()));
        this.supplies.setStack(2, new ItemStack(profession.getThirdItem(), profession.getThirdCount()));
        this.setCanPickUpLoot(true);
    }

    public LivingWorldProfession getProfession() {
        return profession;
    }

    public SimpleInventory getSupplies() {
        return supplies;
    }

    /**
     * Gives this Survival bot items from the mod's virtual Creative supply.
     * This only changes the bot's inventory; it never changes the bot's game mode.
     * Any registered item can be requested by its namespaced ID.
     */
    public boolean requestCreativeItem(String itemId, int count) {
        if (this.getWorld().isClient || itemId == null || count <= 0) {
            return false;
        }

        Identifier id = Identifier.tryParse(itemId);
        if (id == null) {
            return false;
        }

        net.minecraft.item.Item item = Registries.ITEM.get(id);
        if (item == Items.AIR) {
            return false;
        }

        int remaining = count;
        for (int slot = 0; slot < supplies.size() && remaining > 0; slot++) {
            ItemStack current = supplies.getStack(slot);
            if (current.isEmpty()) {
                int amount = Math.min(remaining, item.getMaxCount());
                supplies.setStack(slot, new ItemStack(item, amount));
                remaining -= amount;
            } else if (current.isOf(item) && current.getCount() < current.getMaxCount()) {
                int amount = Math.min(remaining, current.getMaxCount() - current.getCount());
                current.increment(amount);
                remaining -= amount;
            }
        }
        return remaining == 0;
    }

    private int countSupply(net.minecraft.item.Item item) {
        int count = 0;
        for (int slot = 0; slot < supplies.size(); slot++) {
            ItemStack stack = supplies.getStack(slot);
            if (stack.isOf(item)) {
                count += stack.getCount();
            }
        }
        return count;
    }

    @Override
    public void tick() {
        super.tick();

        if (this.getWorld().isClient || this.isRemoved()) {
            return;
        }

        if (actionCooldown > 0) {
            actionCooldown--;
            return;
        }

        if (profession == LivingWorldProfession.FARMER) {
            // The farmer remains a Survival mob, but can request supplies from the
            // virtual Creative stock when its own inventory runs low.
            if (countSupply(Items.WHEAT_SEEDS) < 8) {
                requestCreativeItem("minecraft:wheat_seeds", 32);
            }
            if (!farmBuilt && countSupply(Items.WATER_BUCKET) == 0) {
                requestCreativeItem("minecraft:water_bucket", 1);
            }
            if (!farmBuilt) {
                buildFarm();
            }
            plantNearbyCrop();
            actionCooldown = 80;
        }
    }

    private void buildFarm() {
        ItemStack waterBucket = ItemStack.EMPTY;
        for (int slot = 0; slot < supplies.size(); slot++) {
            ItemStack stack = supplies.getStack(slot);
            if (stack.isOf(Items.WATER_BUCKET) && !stack.isEmpty()) {
                waterBucket = stack;
                break;
            }
        }

        if (waterBucket.isEmpty()) {
            requestCreativeItem("minecraft:water_bucket", 1);
            return;
        }

        // Search nearby for a clear 3x3 patch instead of assuming the spawn
        // location has suitable ground. Never replace solid blocks above soil.
        BlockPos bestWaterPos = null;
        int bestSoilCount = 0;
        BlockPos origin = this.getBlockPos();

        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                if (Math.abs(dx) < 2 && Math.abs(dz) < 2) {
                    continue;
                }

                BlockPos candidate = origin.add(dx, 0, dz);
                if (!this.getWorld().getBlockState(candidate).isAir()
                        || !isFarmableSoil(this.getWorld().getBlockState(candidate.down()))) {
                    continue;
                }

                int suitableSoilCount = 0;
                for (int farmX = -1; farmX <= 1; farmX++) {
                    for (int farmZ = -1; farmZ <= 1; farmZ++) {
                        if (farmX == 0 && farmZ == 0) {
                            continue;
                        }

                        BlockPos soil = candidate.down().add(farmX, 0, farmZ);
                        if (isFarmableSoil(this.getWorld().getBlockState(soil))
                                && this.getWorld().getBlockState(soil.up()).isAir()) {
                            suitableSoilCount++;
                        }
                    }
                }

                if (suitableSoilCount > bestSoilCount) {
                    bestSoilCount = suitableSoilCount;
                    bestWaterPos = candidate;
                }
            }
        }

        // At least four crop spaces are needed to make a useful small farm.
        if (bestWaterPos == null || bestSoilCount < 4) {
            return;
        }

        this.getWorld().setBlockState(bestWaterPos, Blocks.WATER.getDefaultState());
        waterBucket.decrement(1);
        if (waterBucket.isEmpty()) {
            supplies.addStack(new ItemStack(Items.BUCKET));
        }
        farmCenter = bestWaterPos;
        farmBuilt = true;
        this.playSound(SoundEvents.ITEM_BUCKET_EMPTY, 0.8F, 1.0F);

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }

                BlockPos soil = bestWaterPos.down().add(dx, 0, dz);
                if (isFarmableSoil(this.getWorld().getBlockState(soil))
                        && this.getWorld().getBlockState(soil.up()).isAir()) {
                    this.getWorld().setBlockState(soil, Blocks.FARMLAND.getDefaultState());
                }
            }
        }
    }

    private boolean isFarmableSoil(net.minecraft.block.BlockState state) {
        return state.isOf(Blocks.DIRT)
                || state.isOf(Blocks.GRASS_BLOCK)
                || state.isOf(Blocks.FARMLAND);
    }

    private void plantNearbyCrop() {
        if (!farmBuilt || farmCenter == null) {
            return;
        }

        ItemStack seeds = ItemStack.EMPTY;
        for (int slot = 0; slot < supplies.size(); slot++) {
            ItemStack stack = supplies.getStack(slot);
            if (stack.isOf(Items.WHEAT_SEEDS) && !stack.isEmpty()) {
                seeds = stack;
                break;
            }
        }

        if (seeds.isEmpty()) {
            return;
        }

        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }

                BlockPos soil = farmCenter.down().add(dx, 0, dz);
                if (this.getWorld().getBlockState(soil).isOf(Blocks.FARMLAND)
                        && this.getWorld().getBlockState(soil.up()).isAir()) {
                    this.getWorld().setBlockState(soil.up(), Blocks.WHEAT.getDefaultState());
                    seeds.decrement(1);
                    this.playSound(SoundEvents.ITEM_CROP_PLANT, 0.8F, 1.0F);
                    if (seeds.isEmpty()) {
                        return;
                    }
                }
            }
        }
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new MeleeAttackGoal(this, 1.2, true));
        this.goalSelector.add(2, new WanderAroundFarGoal(this, 1.2));
        this.goalSelector.add(3, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.add(4, new LookAroundGoal(this));
        this.targetSelector.add(1, new RevengeGoal(this));
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENTITY_PLAYER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.ENTITY_PLAYER_DEATH;
    }
}
