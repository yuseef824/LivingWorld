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
            return;
        }

        // Put the small farm a short distance away so the bot does not replace its own floor.
        BlockPos waterPos = this.getBlockPos().add(2, 0, 2);
        BlockPos soilBelow = waterPos.down();
        if (!this.getWorld().getBlockState(waterPos).isAir()) {
            return;
        }

        if (!isFarmableSoil(this.getWorld().getBlockState(soilBelow))) {
            return;
        }

        this.getWorld().setBlockState(waterPos, Blocks.WATER.getDefaultState());
        waterBucket.decrement(1);
        supplies.addStack(new ItemStack(Items.BUCKET));
        farmCenter = waterPos;
        farmBuilt = true;
        this.playSound(SoundEvents.ITEM_BUCKET_EMPTY, 0.8F, 1.0F);

        // Prepare a 3x3 crop plot around the water source.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) {
                    continue;
                }
                BlockPos soil = waterPos.down().add(dx, 0, dz);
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
