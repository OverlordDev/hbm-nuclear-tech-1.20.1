package com.hbm.port.block.bomb;

import com.hbm.port.material.tool.special.ISpecialToolable;
import com.hbm.port.material.tool.special.SpecialToolType;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of {@code com.hbm.blocks.bomb.BlockTNTBase} and its four subclasses: {@code tnt_ntm} (10),
 * {@code dynamite} (8), {@code c4} (15) and {@code semtex} (12), all with the original
 * {@code createExplosion(..., true)} fire flag.
 *
 * <p>Behaviour kept from the original: material TNT with fire encouragement 15 and flammability
 * 100; redstone on placement or on a neighbour primes the entity (80 tick fuse); a neighbouring
 * fire ignites it; a burning arrow primes it; flint and steel primes it and wears one point; the
 * "ignite on break" metadata bit is ported as the {@link #ARMED} blockstate and toggled with the
 * ported screwdriver. Being caught in another explosion spawns a primed entity with the original
 * short fuse {@code rand(20) + 10} and suppresses its own drop.</p>
 *
 * <p>The defuser dismantles the block and drops itself, as in the original {@code onScrew}: the
 * block is destroyed without drops and one block item is popped. The screwdriver toggles the
 * ignite-on-break bit.</p>
 */
public class ExplosiveTntBlock extends Block implements BombBlock, ExplosiveBlock, ISpecialToolable {
    public static final BooleanProperty ARMED = BooleanProperty.create("armed");
    /** {@code BlockTNTBase} constructor: {@code super(Material.tnt, 15, 100, 20, false, false)}. */
    public static final int FIRE_ENCOURAGEMENT = 15;
    public static final int FLAMMABILITY = 100;
    public static final int POP_FUSE = 20;

    private final float blastRadius;
    private final boolean causesFire;

    public ExplosiveTntBlock(Properties properties, float blastRadius, boolean causesFire) {
        super(properties);
        this.blastRadius = blastRadius;
        this.causesFire = causesFire;
        this.registerDefaultState(this.stateDefinition.any().setValue(ARMED, false));
    }

    public float blastRadius() { return this.blastRadius; }
    public boolean causesFire() { return this.causesFire; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ARMED);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (level.isClientSide) return;
        if (level.hasNeighborSignal(pos)) {
            prime(level, pos, null, PrimedExplosiveEntity.DEFAULT_FUSE);
            level.removeBlock(pos, false);
        } else {
            checkAndIgnite(level, pos);
        }
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
            BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide) return;
        if (level.hasNeighborSignal(pos)) {
            prime(level, pos, null, PrimedExplosiveEntity.DEFAULT_FUSE);
            level.removeBlock(pos, false);
        } else {
            checkAndIgnite(level, pos);
        }
    }

    /** {@code BlockTNTBase.checkAndIgnite}: a fire in any of the six neighbouring cells. */
    private void checkAndIgnite(Level level, BlockPos pos) {
        for (Direction direction : Direction.values()) {
            BlockState neighbour = level.getBlockState(pos.relative(direction));
            if (neighbour.is(BlockTags.FIRE) || neighbour.getBlock() instanceof BaseFireBlock) {
                prime(level, pos, null, PrimedExplosiveEntity.DEFAULT_FUSE);
                level.removeBlock(pos, false);
                return;
            }
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.FLINT_AND_STEEL)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            prime(level, pos, player, PrimedExplosiveEntity.DEFAULT_FUSE);
            level.removeBlock(pos, false);
            stack.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(hand));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        if (level.isClientSide || !projectile.isOnFire()) return;
        LivingEntity owner = projectile.getOwner() instanceof LivingEntity living ? living : null;
        prime(level, hit.getBlockPos(), owner, PrimedExplosiveEntity.DEFAULT_FUSE);
        level.removeBlock(hit.getBlockPos(), false);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && state.getValue(ARMED)) {
            prime(level, pos, player, PrimedExplosiveEntity.DEFAULT_FUSE);
            level.removeBlock(pos, false);
        }
    }

    @Override
    public void wasExploded(Level level, BlockPos pos, Explosion explosion) {
        if (level.isClientSide) return;
        int fuse = this.randomPopFuse(level);
        LivingEntity owner = explosion != null && explosion.getIndirectSourceEntity() != null
                ? explosion.getIndirectSourceEntity() : null;
        prime(level, pos, owner, fuse);
    }

    @Override
    public void onBlownUp(Level level, BlockPos pos, BlockState state) {
        if (!level.isClientSide) prime(level, pos, null, this.randomPopFuse(level));
    }

    private int randomPopFuse(Level level) {
        return POP_FUSE <= 0 ? 0 : level.random.nextInt(POP_FUSE) + POP_FUSE / 2;
    }

    /** {@code BlockTNTBase.prime}: a new primed entity at the block centre. */
    public PrimedExplosiveEntity prime(Level level, BlockPos pos, @Nullable LivingEntity placedBy, int fuse) {
        PrimedExplosiveEntity entity = new PrimedExplosiveEntity(level, pos.getX() + 0.5D,
                pos.getY() + 0.5D, pos.getZ() + 0.5D, placedBy, this);
        entity.fuse = fuse;
        level.addFreshEntity(entity);
        level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1F, 1F);
        return entity;
    }

    @Override
    public BombReturnCode explode(Level level, BlockPos pos) {
        if (level.isClientSide) return BombReturnCode.UNDEFINED;
        this.prime(level, pos, null, PrimedExplosiveEntity.DEFAULT_FUSE);
        level.removeBlock(pos, false);
        return BombReturnCode.DETONATED;
    }

    @Override
    public void explodeEntity(Level level, double x, double y, double z, PrimedExplosiveEntity entity) {
        level.explode(entity, x, y, z, this.blastRadius, this.causesFire, Level.ExplosionInteraction.TNT);
    }

    @Override
    public boolean dropFromExplosion(Explosion explosion) { return false; }

    /** 1.7.10 {@code BlockTNTBase} did not implement {@code IBomb}; redstone/fire/flint only. */
    @Override
    public boolean detonatorTriggerable() { return false; }

    @Override
    public boolean onToolUse(Level level, Player player, BlockPos pos, Direction side, float hitX,
            float hitY, float hitZ, SpecialToolType tool) {
        if (tool == SpecialToolType.DEFUSER) {
            if (level.isClientSide) return true;
            level.destroyBlock(pos, false);
            Block.popResource(level, pos, new ItemStack(this));
            return true;
        }
        if (tool != SpecialToolType.SCREWDRIVER || level.isClientSide) return false;
        BlockState state = level.getBlockState(pos);
        boolean armed = !state.getValue(ARMED);
        level.setBlockAndUpdate(pos, state.setValue(ARMED, armed));
        player.displayClientMessage(Component.literal(armed
                ? "[ Ignite On Break: Enabled ]" : "[ Ignite On Break: Disabled ]")
                .withStyle(armed ? ChatFormatting.RED : ChatFormatting.GOLD), false);
        return true;
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return FLAMMABILITY;
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return FIRE_ENCOURAGEMENT;
    }

    @Override
    public boolean isFlammable(BlockState state, BlockGetter level, BlockPos pos, Direction face) {
        return true;
    }
}
