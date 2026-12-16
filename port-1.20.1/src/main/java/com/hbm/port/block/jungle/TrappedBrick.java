package com.hbm.port.block.jungle;

import com.hbm.port.block.deco.DecoRegistration;
import com.hbm.port.entity.mob.EntityRubble;
import com.hbm.port.entity.mob.MobRegistration;
import com.hbm.port.sound.HbmSounds;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

final class TrappedBrick extends VariantBrick implements EntityBlock {
    enum Trap {
        FALLING_ROCKS(true), FIRE(false), ARROW(true), SPIKES(false), MINE(false), WEB(false),
        FLAMING_ARROW(true), PILLAR(true), RAD_CONVERSION(false), MAGIC_CONVERSTION(false),
        SLOWNESS(false), WEAKNESS(false), POISON_DART(true), ZOMBIE(true), SPIDERS(true);

        final boolean detector;
        Trap(boolean detector) { this.detector = detector; }
    }

    static final IntegerProperty META = IntegerProperty.create("meta", 0, Trap.values().length - 1);

    TrappedBrick() { super(JungleRegistration.stone(15, 360)); }

    @Override IntegerProperty variant() { return META; }

    static Trap trap(BlockState state) { return Trap.values()[state.getValue(META)]; }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return trap(state).detector ? new TrapDetector(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || type != JungleRegistration.DETECTOR.get()) return null;
        return (world, pos, current, detector) -> ((TrapDetector) detector).check(world, pos, trap(current));
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        if (level.isClientSide || !(entity instanceof Player player) || trap(state).detector) return;
        BlockPos above = pos.above();
        Vec3 center = above.getCenter();
        switch (trap(state)) {
            case FIRE -> place(level, above, Blocks.FIRE);
            case WEB -> place(level, above, Blocks.COBWEB);
            case SPIKES -> {
                var spikes = ForgeRegistries.BLOCKS.getValue(JungleRegistration.id("spikes"));
                if (spikes != null && spikes != Blocks.AIR) place(level, above, spikes);
                for (Entity target : level.getEntities((Entity) null, new AABB(above))) target.hurt(SpikesDamageType.of(level), 10);
                HbmSounds.play(level, center.x, center.y, center.z, "entity.slicer", 1, 1);
            }
            case MINE -> level.explode(null, center.x, center.y, center.z, 1, Level.ExplosionInteraction.NONE);
            case RAD_CONVERSION, MAGIC_CONVERSTION -> {
                Block result = trap(state) == Trap.RAD_CONVERSION ? JungleRegistration.OOZE.get() : JungleRegistration.MYSTIC.get();
                for (int x = -3; x <= 3; x++) for (int y = -3; y <= 3; y++) for (int z = -3; z <= 3; z++) {
                    if (level.random.nextBoolean()) continue;
                    BlockPos target = pos.offset(x, y, z);
                    BlockState brick = level.getBlockState(target);
                    if (brick.is(DecoRegistration.BRICK_JUNGLE.get()) || brick.is(DecoRegistration.BRICK_JUNGLE_CRACKED.get())
                            || brick.is(DecoRegistration.BRICK_JUNGLE_LAVA.get())) level.setBlockAndUpdate(target, result.defaultBlockState());
                }
            }
            case SLOWNESS -> player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 2));
            case WEAKNESS -> player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 2));
            default -> { return; }
        }
        reset(level, pos);
    }

    private static void place(Level level, BlockPos pos, Block block) {
        if (level.getBlockState(pos).canBeReplaced()) level.setBlockAndUpdate(pos, block.defaultBlockState());
    }

    static void reset(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.get(), SoundSource.BLOCKS, 0.3F, 0.6F);
        level.setBlockAndUpdate(pos, DecoRegistration.BRICK_JUNGLE.get().defaultBlockState());
    }
}

final class TrapDetector extends BlockEntity {
    private AABB bounds;
    private Vec3 direction = Vec3.ZERO;
    private TrappedBrick.Trap active;

    TrapDetector(BlockPos pos, BlockState state) { super(JungleRegistration.DETECTOR.get(), pos, state); }

    void check(Level level, BlockPos pos, TrappedBrick.Trap trap) {
        if (!trap.detector) return;
        if (active != trap) {
            active = trap;
            bounds = switch (trap) {
                case FALLING_ROCKS, SPIDERS -> new AABB(-1, -3, -1, 2, 0, 2);
                case PILLAR -> new AABB(0.2, -3, 0.2, 0.8, 0, 0.8);
                case ZOMBIE -> new AABB(-1, 1, -1, 2, 2, 2);
                default -> directional(level, pos);
            };
            bounds = bounds.move(pos);
        }
        if (level.getEntitiesOfClass(Player.class, bounds, player -> true).isEmpty()) return;
        trigger(level, pos, trap);
    }

    /** {@code TileEntityTrappedBrick.trigger}: fire the trap payload and reset to jungle brick. */
    void trigger(Level level, BlockPos pos, TrappedBrick.Trap trap) {
        Vec3 center = pos.getCenter();
        switch (trap) {
            case FALLING_ROCKS -> {
                var reinforced = ForgeRegistries.BLOCKS.getValue(JungleRegistration.id("reinforced_stone"));
                if (reinforced != null) {
                    for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) {
                        EntityRubble rubble = new EntityRubble(MobRegistration.RUBBLE.get(), level,
                                pos.getX() - 0.5 + x, pos.getY() - 0.5, pos.getZ() - 0.5 + z);
                        rubble.setBlock(reinforced, 0);
                        level.addFreshEntity(rubble);
                    }
                }
            }
            case ARROW, FLAMING_ARROW -> {
                Arrow arrow = new Arrow(EntityType.ARROW, level);
                arrow.setPos(center.add(direction));
                arrow.setDeltaMovement(direction);
                if (trap == TrappedBrick.Trap.FLAMING_ARROW) arrow.setSecondsOnFire(60);
                level.addFreshEntity(arrow);
            }
            case PILLAR -> {
                for (int i = 1; i <= 3; i++) level.setBlockAndUpdate(pos.below(i), DecoRegistration.CONCRETE_PILLAR.get().defaultBlockState());
            }
            case ZOMBIE -> {
                Zombie zombie = new Zombie(level);
                zombie.setPos(center.x, pos.getY() + 1, center.z);
                String name = List.of("chernobylsign", "cobalt_sword", "cmb_hoe").get(level.random.nextInt(3));
                var item = ForgeRegistries.ITEMS.getValue(JungleRegistration.id(name));
                if (item != null) zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(item));
                zombie.setDropChance(EquipmentSlot.MAINHAND, 1);
                level.addFreshEntity(zombie);
            }
            case SPIDERS -> {
                for (int i = 0; i < 3; i++) {
                    var spider = EntityType.CAVE_SPIDER.create(level);
                    spider.setPos(center.x, pos.getY() - 1, center.z);
                    level.addFreshEntity(spider);
                }
            }
            // POISON_DART was empty upstream (marked TBI there).
            default -> { }
        }
        TrappedBrick.reset(level, pos);
    }

    private AABB directional(Level level, BlockPos pos) {
        var directions = new ArrayList<>(List.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST));
        Collections.shuffle(directions);
        for (Direction face : directions) {
            if (level.getBlockState(pos.relative(face)).is(Blocks.AIR)) {
                direction = Vec3.atLowerCornerOf(face.getNormal());
                return new AABB(0.4, 0.4, 0.4, 0.6, 0.6, 0.6).expandTowards(direction.scale(3));
            }
        }
        direction = Vec3.ZERO;
        return new AABB(BlockPos.ZERO);
    }
}
