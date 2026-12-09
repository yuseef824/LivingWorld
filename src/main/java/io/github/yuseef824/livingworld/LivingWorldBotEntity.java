package io.github.yuseef824.livingworld;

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
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.world.World;

public class LivingWorldBotEntity extends PathAwareEntity {
    private final LivingWorldProfession profession;
    private final SimpleInventory supplies = new SimpleInventory(9);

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
