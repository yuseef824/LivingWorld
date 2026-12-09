package io.github.yuseef824.livingworld;

import net.minecraft.block.Blocks;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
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

    public LivingWorldBotEntity(EntityType<? extends LivingWorldBotEntity> entityType, World world) {
        super(entityType, world);
        this.profession = LivingWorldProfession.random(world.random);
        this.supplies.setStack(0, new ItemStack(profession.getFirstItem(), profession.getFirstCount()));
        this.supplies.setStack(1, new ItemStack(profession.getSecondItem(), profession.getSecondCount()));
        this.supplies.setStack(2, new ItemStack(profession.getThirdItem(), profession.getThirdCount()));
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

        // First real profession action: farmers plant seeds in nearby hydrated or dry farmland.
        if (profession == LivingWorldProfession.FARMER) {
            plantNearbyCrop();
            actionCooldown = 40;
        }
    }

    private void plantNearbyCrop() {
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

        BlockPos center = this.getBlockPos();
        for (BlockPos pos : BlockPos.iterateOutwards(center, 4, 1, 4)) {
            if (this.squaredDistanceTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5) > 25.0) {
                continue;
            }

            if (this.getWorld().getBlockState(pos).isOf(Blocks.FARMLAND)
                    && this.getWorld().getBlockState(pos.up()).isAir()) {
                this.getWorld().setBlockState(pos.up(), Blocks.WHEAT.getDefaultState());
                seeds.decrement(1);
                this.playSound(SoundEvents.ITEM_CROP_PLANT, 0.8F, 1.0F);
                return;
            }
        }
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(2, new WanderAroundFarGoal(this, 1.0));
        this.goalSelector.add(3, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.add(4, new LookAroundGoal(this));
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
