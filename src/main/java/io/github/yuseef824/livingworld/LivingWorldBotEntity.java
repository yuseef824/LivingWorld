package io.github.yuseef824.livingworld;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ai.goal.ActiveTargetGoal;
import net.minecraft.entity.ai.goal.LookAroundGoal;
import net.minecraft.entity.ai.goal.LookAtEntityGoal;
import net.minecraft.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.entity.ai.goal.RevengeGoal;
import net.minecraft.entity.ai.goal.SwimGoal;
import net.minecraft.entity.ai.goal.WanderAroundFarGoal;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class LivingWorldBotEntity extends PathAwareEntity {
    private final LivingWorldProfession profession;
    private final SimpleInventory supplies = new SimpleInventory(9);
    private int actionCooldown = 0;
    private BlockPos farmCenter = null;
    private int farmStep = 0;

    public LivingWorldBotEntity(EntityType<? extends LivingWorldBotEntity> entityType, World world) {
        super(entityType, world);
        this.profession = LivingWorldProfession.random(world.random);
        this.supplies.setStack(0, new ItemStack(profession.getFirstItem(), profession.getFirstCount()));
        this.supplies.setStack(1, new ItemStack(profession.getSecondItem(), profession.getSecondCount()));
        this.supplies.setStack(2, new ItemStack(profession.getThirdItem(), profession.getThirdCount()));
        this.setCanPickUpLoot(true);
    }

    public LivingWorldProfession getProfession() { return profession; }
    public SimpleInventory getSupplies() { return supplies; }

    public boolean requestCreativeItem(String itemId, int count) {
        if (this.getWorld().isClient || itemId == null || count <= 0) return false;
        Identifier id = Identifier.tryParse(itemId);
        if (id == null) return false;
        net.minecraft.item.Item item = Registries.ITEM.get(id);
        if (item == Items.AIR) return false;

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
            if (stack.isOf(item)) count += stack.getCount();
        }
        return count;
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient || this.isRemoved()) return;
        if (actionCooldown > 0) {
            actionCooldown--;
            return;
        }

        if (profession == LivingWorldProfession.FARMER) {
            if (countSupply(Items.WHEAT_SEEDS) < 4) {
                requestCreativeItem("minecraft:wheat_seeds", 16);
            }
            if (farmCenter == null) {
                farmCenter = findFarmCenter();
                if (farmCenter == null) {
                    this.getNavigation().startMovingTo(this.getX() + 4.0, this.getY(), this.getZ() + 3.0, 1.25);
                    actionCooldown = 60;
                    return;
                }
            }

            // Walk to the chosen field before doing farm work; no instant remote construction.
            if (this.squaredDistanceTo(farmCenter.getX() + 0.5, farmCenter.getY() + 1.0, farmCenter.getZ() + 0.5) > 6.25) {
                this.getNavigation().startMovingTo(farmCenter.getX() + 0.5, farmCenter.getY() + 1.0, farmCenter.getZ() + 0.5, 1.25);
                actionCooldown = 12;
                return;
            }

            workOneFarmTile();
            actionCooldown = 18;
        }
    }

    // The water and the four circular crop plots all occupy the same Y level.
    // Pattern viewed from above: .F. / FWF / .F.
    private BlockPos findFarmCenter() {
        BlockPos origin = this.getBlockPos().down();
        for (int radius = 2; radius <= 7; radius++) {
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                    BlockPos center = origin.add(dx, 0, dz);
                    if (!isSoil(this.getWorld().getBlockState(center))) continue;
                    if (!this.getWorld().getBlockState(center.up()).isAir()) continue;
                    if (isSoil(this.getWorld().getBlockState(center.north()))
                            && isSoil(this.getWorld().getBlockState(center.south()))
                            && isSoil(this.getWorld().getBlockState(center.east()))
                            && isSoil(this.getWorld().getBlockState(center.west()))
                            && this.getWorld().getBlockState(center.north().up()).isAir()
                            && this.getWorld().getBlockState(center.south().up()).isAir()
                            && this.getWorld().getBlockState(center.east().up()).isAir()
                            && this.getWorld().getBlockState(center.west().up()).isAir()) {
                        return center;
                    }
                }
            }
        }
        return null;
    }

    private boolean isSoil(BlockState state) {
        return state.isOf(Blocks.DIRT) || state.isOf(Blocks.GRASS_BLOCK) || state.isOf(Blocks.FARMLAND);
    }

    private BlockPos plotAt(int index) {
        return switch (index) {
            case 0 -> farmCenter.north();
            case 1 -> farmCenter.east();
            case 2 -> farmCenter.south();
            default -> farmCenter.west();
        };
    }

    private void workOneFarmTile() {
        World world = this.getWorld();
        BlockState centerState = world.getBlockState(farmCenter);
        if (!centerState.isOf(Blocks.WATER)) {
            if (!isSoil(centerState)) {
                farmCenter = null;
                farmStep = 0;
                return;
            }
            world.setBlockState(farmCenter, Blocks.WATER.getDefaultState());
            this.playSound(SoundEvents.ITEM_BUCKET_EMPTY, 0.8F, 1.0F);
            return;
        }

        // Prepare one plot at a time instead of generating the entire farm at spawn.
        for (int i = 0; i < 4; i++) {
            BlockPos plot = plotAt((farmStep + i) % 4);
            if (isSoil(world.getBlockState(plot)) && !world.getBlockState(plot).isOf(Blocks.FARMLAND)) {
                world.setBlockState(plot, Blocks.FARMLAND.getDefaultState());
                farmStep = (farmStep + i + 1) % 4;
                return;
            }
        }

        // Harvest mature wheat one plant per work cycle, then replant that exact tile.
        for (int i = 0; i < 4; i++) {
            BlockPos plot = plotAt((farmStep + i) % 4);
            BlockPos cropPos = plot.up();
            BlockState crop = world.getBlockState(cropPos);
            if (crop.getBlock() instanceof CropBlock && crop.contains(CropBlock.AGE)
                    && crop.get(CropBlock.AGE) >= 7) {
                world.breakBlock(cropPos, true, this);
                farmStep = (farmStep + i) % 4;
                return;
            }
        }

        ItemStack seeds = findSeeds();
        if (seeds.isEmpty()) {
            requestCreativeItem("minecraft:wheat_seeds", 16);
            return;
        }

        for (int i = 0; i < 4; i++) {
            BlockPos plot = plotAt((farmStep + i) % 4);
            BlockPos cropPos = plot.up();
            if (world.getBlockState(plot).isOf(Blocks.FARMLAND) && world.getBlockState(cropPos).isAir()) {
                world.setBlockState(cropPos, Blocks.WHEAT.getDefaultState());
                seeds.decrement(1);
                this.playSound(SoundEvents.ITEM_CROP_PLANT, 0.7F, 1.0F);
                farmStep = (farmStep + i + 1) % 4;
                return;
            }
        }
    }

    private ItemStack findSeeds() {
        for (int slot = 0; slot < supplies.size(); slot++) {
            ItemStack stack = supplies.getStack(slot);
            if (stack.isOf(Items.WHEAT_SEEDS) && !stack.isEmpty()) return stack;
        }
        return ItemStack.EMPTY;
    }

    @Override
    protected void initGoals() {
        this.goalSelector.add(0, new SwimGoal(this));
        this.goalSelector.add(1, new MeleeAttackGoal(this, 1.35, true));
        this.goalSelector.add(2, new WanderAroundFarGoal(this, 1.25));
        this.goalSelector.add(3, new LookAtEntityGoal(this, PlayerEntity.class, 8.0F));
        this.goalSelector.add(4, new LookAroundGoal(this));
        this.targetSelector.add(1, new RevengeGoal(this));
        this.targetSelector.add(2, new ActiveTargetGoal<>(this, HostileEntity.class, true));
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